package cc.fascinated.monitor.common.web;

import cc.fascinated.monitor.server.CreatedServerResponse;
import cc.fascinated.monitor.support.IntegrationTestBase;
import cc.fascinated.monitor.support.TestAuthSupport;
import cc.fascinated.monitor.support.TestFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Every endpoint family must reject the credentials it does not accept, each with the right status: 401 for a
 * missing or wrong credential, 403 for a valid user who lacks the role.
 */
class AuthenticationRequiredIntegrationTest extends IntegrationTestBase {
	private static final String PASSWORD = "password123";

	/** One request template: the HTTP method, a path and an optional JSON body. */
	private record Endpoint(HttpMethod method, String path, String body) {
		@Override
		public String toString() {
			return this.method + " " + this.path;
		}
	}

	@Autowired
	private ObjectMapper objectMapper;

	private TestAuthSupport auth;
	private String sessionToken;
	private CreatedServerResponse server;

	@BeforeEach
	void setUp() throws Exception {
		this.auth = new TestAuthSupport(this.mockMvc, this.objectMapper);
		this.sessionToken = this.auth.register(TestAuthSupport.uniqueEmail(), PASSWORD).token();
		this.server = this.auth.createServer(this.sessionToken, "matrix");
	}

	static Stream<Endpoint> sessionEndpoints() {
		return Stream.of(
				new Endpoint(HttpMethod.GET, "/v1/auth/@me", null),
				new Endpoint(HttpMethod.GET, "/v1/user/servers", null),
				new Endpoint(HttpMethod.GET, "/v1/user/preferences", null),
				new Endpoint(HttpMethod.PUT, "/v1/user/preferences/sidebar_detailed_mode", "{\"value\":true}"),
				new Endpoint(HttpMethod.GET, "/v1/user/server-folders", null),
				new Endpoint(HttpMethod.POST, "/v1/user/server-folders", "{\"name\":\"x\"}"),
				new Endpoint(HttpMethod.GET, "/v1/user/invites", null),
				new Endpoint(HttpMethod.GET, "/v1/user/api-tokens", null),
				new Endpoint(HttpMethod.GET, "/v1/alerts/groups", null),
				new Endpoint(HttpMethod.GET, "/v1/alerts/rules", null),
				new Endpoint(HttpMethod.GET, "/v1/alerts/destinations", null),
				new Endpoint(HttpMethod.GET, "/v1/servers/1", null),
				new Endpoint(HttpMethod.POST, "/v1/servers/create", "{\"name\":\"x\"}"),
				new Endpoint(HttpMethod.POST, "/v1/servers/1/rename", "{\"name\":\"x\"}"),
				new Endpoint(HttpMethod.DELETE, "/v1/servers/1", null));
	}

	static Stream<Endpoint> adminEndpoints() {
		return Stream.of(
				new Endpoint(HttpMethod.GET, "/v1/admin/metrics?from=1&to=2", null),
				new Endpoint(HttpMethod.GET, "/v1/admin/settings", null));
	}

	static Stream<Endpoint> ingestEndpoints() {
		return Stream.of(
				new Endpoint(HttpMethod.POST, "/v1/servers/heartbeat", null),
				new Endpoint(HttpMethod.POST, "/v1/servers/ingest", TestFixtures.minimalIngestPayload()),
				new Endpoint(HttpMethod.POST, "/v1/servers/ingest/batch", TestFixtures.batchPayload(null)));
	}

	private int statusOf(Endpoint endpoint, String authorization) throws Exception {
		MockHttpServletRequestBuilder builder = request(endpoint.method(), endpoint.path());
		if (authorization != null) {
			builder.header("Authorization", authorization);
		}
		if (endpoint.body() != null) {
			builder.contentType(MediaType.APPLICATION_JSON).content(endpoint.body());
		}
		return this.mockMvc.perform(builder).andReturn().getResponse().getStatus();
	}

	@ParameterizedTest
	@ValueSource(strings = {"/v1/auth/@me", "/v1/user/servers", "/v1/user/preferences", "/v1/servers/1"})
	void protectedEndpointsRejectRequestsWithoutAToken(String path) throws Exception {
		assertThat(this.mockMvc.perform(get(path)).andReturn().getResponse().getStatus()).isEqualTo(401);
	}

	@ParameterizedTest
	@MethodSource("sessionEndpoints")
	void sessionEndpointsRejectEveryCredentialThatIsNotALiveSession(Endpoint endpoint) throws Exception {
		Map<String, String> credentials = Map.of(
				"no header", "",
				"garbage bearer", "Bearer not-a-session",
				"wrong scheme", "Basic " + this.sessionToken,
				"empty bearer", "Bearer ",
				"an ingest token", "Bearer " + this.server.ingestToken(),
				"a made-up api token", "Bearer smk_" + UUID.randomUUID());
		for (Map.Entry<String, String> credential : credentials.entrySet()) {
			String header = credential.getValue().isEmpty() ? null : credential.getValue();
			assertThat(statusOf(endpoint, header)).as("%s with %s", endpoint, credential.getKey()).isEqualTo(401);
		}
	}

	@ParameterizedTest
	@MethodSource("adminEndpoints")
	void adminEndpointsAreUnauthorizedAnonymouslyAndForbiddenToOrdinaryUsers(Endpoint endpoint) throws Exception {
		assertThat(statusOf(endpoint, null)).as("%s anonymous", endpoint).isEqualTo(401);

		String ordinaryUser = this.auth.register(TestAuthSupport.uniqueEmail("ordinary"), PASSWORD).token();
		assertThat(statusOf(endpoint, TestAuthSupport.bearer(ordinaryUser))).as("%s as a user", endpoint).isEqualTo(403);
	}

	@Test
	void theFirstRegisteredAccountIsTheAdministrator() throws Exception {
		Endpoint metrics = new Endpoint(HttpMethod.GET,
				"/v1/admin/metrics?from=" + TestFixtures.metricWindow()[0] + "&to=" + TestFixtures.metricWindow()[1], null);

		assertThat(statusOf(metrics, TestAuthSupport.bearer(this.sessionToken))).isEqualTo(200);
	}

	@ParameterizedTest
	@MethodSource("ingestEndpoints")
	void ingestEndpointsOnlyAcceptTheServersOwnIngestToken(Endpoint endpoint) throws Exception {
		List<String> rejected = List.of(
				"Bearer " + this.sessionToken,
				"Bearer " + UUID.randomUUID(),
				"Bearer not-a-uuid",
				"Basic " + this.server.ingestToken());
		for (String authorization : rejected) {
			assertThat(statusOf(endpoint, authorization)).as("%s with %s", endpoint, authorization).isEqualTo(401);
		}
		assertThat(statusOf(endpoint, null)).as("%s anonymous", endpoint).isEqualTo(401);
	}
}
