package cc.fascinated.monitor.server.access;

import cc.fascinated.monitor.server.CreatedServerResponse;
import cc.fascinated.monitor.server.access.role.ServerRole;
import cc.fascinated.monitor.support.IntegrationTestBase;
import cc.fascinated.monitor.support.TestAuthSupport;
import cc.fascinated.monitor.support.TestFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** What a viewer and a stranger may do to somebody else's server, endpoint by endpoint. */
class ServerAccessControlIntegrationTest extends IntegrationTestBase {
	private static final String PASSWORD = "password123";

	/** An endpoint only a role with the matching permission may call. */
	private enum ManagementEndpoint {
		LIST_MEMBERS(HttpMethod.GET, "/v1/servers/%d/members", null),
		INVITE(HttpMethod.POST, "/v1/servers/%d/members/invite", "{\"email\":\"someone@example.com\"}"),
		REMOVE_MEMBER(HttpMethod.DELETE, "/v1/servers/%d/members/1", null),
		REVOKE_INVITE(HttpMethod.DELETE, "/v1/servers/%d/invites/1", null),
		RENAME(HttpMethod.POST, "/v1/servers/%d/rename", "{\"name\":\"renamed\"}"),
		DELETE(HttpMethod.DELETE, "/v1/servers/%d", null),
		ROTATE_INGEST_TOKEN(HttpMethod.POST, "/v1/servers/%d/ingest-token/rotate", null);

		private final HttpMethod method;
		private final String path;
		private final String body;

		ManagementEndpoint(HttpMethod method, String path, String body) {
			this.method = method;
			this.path = path;
			this.body = body;
		}
	}

	@Autowired
	private ObjectMapper objectMapper;

	private TestAuthSupport auth;
	private String ownerToken;
	private String viewerToken;
	private String strangerToken;
	private CreatedServerResponse server;

	@BeforeEach
	void setUp() throws Exception {
		this.auth = new TestAuthSupport(this.mockMvc, this.objectMapper);
		this.ownerToken = this.auth.register(TestAuthSupport.uniqueEmail("owner"), PASSWORD).token();
		String viewerEmail = TestAuthSupport.uniqueEmail("viewer");
		this.viewerToken = this.auth.register(viewerEmail, PASSWORD).token();
		this.strangerToken = this.auth.register(TestAuthSupport.uniqueEmail("stranger"), PASSWORD).token();
		this.server = this.auth.createServer(this.ownerToken, "shared");
		this.auth.addViewer(this.ownerToken, this.server.serverId(), this.viewerToken, viewerEmail);
	}

	private int statusOf(ManagementEndpoint endpoint, String bearerToken) throws Exception {
		var builder = request(endpoint.method, endpoint.path.formatted(this.server.serverId()))
				.header("Authorization", TestAuthSupport.bearer(bearerToken));
		if (endpoint.body != null) {
			builder.contentType(MediaType.APPLICATION_JSON).content(endpoint.body);
		}
		return this.mockMvc.perform(builder).andReturn().getResponse().getStatus();
	}

	@ParameterizedTest
	@EnumSource(ManagementEndpoint.class)
	void aViewerIsForbiddenFromEveryManagementEndpoint(ManagementEndpoint endpoint) throws Exception {
		assertThat(statusOf(endpoint, this.viewerToken)).isEqualTo(403);
	}

	@ParameterizedTest
	@EnumSource(ManagementEndpoint.class)
	void aStrangerIsForbiddenFromEveryManagementEndpoint(ManagementEndpoint endpoint) throws Exception {
		assertThat(statusOf(endpoint, this.strangerToken)).isEqualTo(403);
	}

	@Test
	void deniedRequestsLeaveTheServerUntouched() throws Exception {
		for (ManagementEndpoint endpoint : ManagementEndpoint.values()) {
			statusOf(endpoint, this.viewerToken);
			statusOf(endpoint, this.strangerToken);
		}

		this.mockMvc.perform(get("/v1/servers/{id}", this.server.serverId())
						.header("Authorization", TestAuthSupport.bearer(this.ownerToken)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.serverName").value("shared"));
		this.mockMvc.perform(get("/v1/servers/{id}/members", this.server.serverId())
						.header("Authorization", TestAuthSupport.bearer(this.ownerToken)))
				.andExpect(jsonPath("$.members.length()").value(1))
				.andExpect(jsonPath("$.pendingInvites.length()").value(0));
	}

	@Test
	void ownerResponsesListTheOwnersPermissionNames() throws Exception {
		this.mockMvc.perform(get("/v1/servers/{id}", this.server.serverId())
						.header("Authorization", TestAuthSupport.bearer(this.ownerToken)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.role").value(ServerRole.OWNER.name()))
				.andExpect(jsonPath("$.permissions.length()").value(ServerRole.OWNER.permissions().size()))
				.andExpect(jsonPath("$.permissions", org.hamcrest.Matchers.containsInAnyOrder(
						ServerRole.OWNER.permissions().stream().map(Enum::name).toArray())));
	}

	@Test
	void viewerResponsesListOnlyTheViewersPermissionNames() throws Exception {
		this.mockMvc.perform(get("/v1/servers/{id}", this.server.serverId())
						.header("Authorization", TestAuthSupport.bearer(this.viewerToken)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.role").value(ServerRole.VIEWER.name()))
				.andExpect(jsonPath("$.permissions", org.hamcrest.Matchers.containsInAnyOrder(
						"VIEW_SERVER", "VIEW_METRICS", "LEAVE_SERVER", "ASSIGN_FOLDER")));
	}

	@Test
	void aStrangerCannotReadTheServerOrItsMetrics() throws Exception {
		long[] window = TestFixtures.metricWindow();
		for (String path : new String[]{"/v1/servers/%d", "/v1/servers/%d/status",
				"/v1/servers/%d/incidents?page=0&count=10", "/v1/user/servers/%d/metrics?from=" + window[0] + "&to=" + window[1]}) {
			int status = this.mockMvc.perform(get(path.formatted(this.server.serverId()))
							.header("Authorization", TestAuthSupport.bearer(this.strangerToken)))
					.andReturn().getResponse().getStatus();
			assertThat(status).as(path).isIn(403, 404);
		}
		this.mockMvc.perform(get("/v1/user/servers")
						.header("Authorization", TestAuthSupport.bearer(this.strangerToken)))
				.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void theOwnerCannotLeaveTheirOwnServerButAViewerCan() throws Exception {
		assertThat(this.mockMvc.perform(request(HttpMethod.DELETE, "/v1/servers/{id}/leave", this.server.serverId())
						.header("Authorization", TestAuthSupport.bearer(this.ownerToken)))
				.andReturn().getResponse().getStatus()).isEqualTo(403);

		assertThat(this.mockMvc.perform(request(HttpMethod.DELETE, "/v1/servers/{id}/leave", this.server.serverId())
						.header("Authorization", TestAuthSupport.bearer(this.viewerToken)))
				.andReturn().getResponse().getStatus()).isEqualTo(204);
	}

	@Test
	void anOwnerCannotRemoveThemselvesAsAMember() throws Exception {
		long ownerUserId = this.jdbcOwnerId();

		assertThat(this.mockMvc.perform(request(HttpMethod.DELETE, "/v1/servers/{id}/members/{userId}",
						this.server.serverId(), ownerUserId)
						.header("Authorization", TestAuthSupport.bearer(this.ownerToken)))
				.andReturn().getResponse().getStatus()).isEqualTo(409);
	}

	@Autowired
	private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

	private long jdbcOwnerId() {
		return this.jdbcTemplate.queryForObject(
				"SELECT user_id FROM server_members WHERE server_id = ? AND role = 'OWNER'", Long.class,
				this.server.serverId());
	}
}
