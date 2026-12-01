package cc.fascinated.monitor.server.access;

import cc.fascinated.monitor.server.CreatedServerResponse;
import cc.fascinated.monitor.support.IntegrationTestBase;
import cc.fascinated.monitor.support.TestAuthSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Expired, reused, misdirected and revoked invites. */
class ServerInviteEdgeCasesIntegrationTest extends IntegrationTestBase {
	private static final String PASSWORD = "password123";

	@Autowired
	private ObjectMapper objectMapper;
	@Autowired
	private JdbcTemplate jdbcTemplate;

	private TestAuthSupport auth;
	private String ownerToken;
	private String inviteeEmail;
	private String inviteeToken;
	private CreatedServerResponse server;

	@BeforeEach
	void setUp() throws Exception {
		this.auth = new TestAuthSupport(this.mockMvc, this.objectMapper);
		this.ownerToken = this.auth.register(TestAuthSupport.uniqueEmail("owner"), PASSWORD).token();
		this.inviteeEmail = TestAuthSupport.uniqueEmail("invitee");
		this.inviteeToken = this.auth.register(this.inviteeEmail, PASSWORD).token();
		this.server = this.auth.createServer(this.ownerToken, "invite-target");
	}

	private void expire(long inviteId) {
		this.jdbcTemplate.update("UPDATE server_invites SET expires_at = now() - interval '1 minute' WHERE id = ?", inviteId);
	}

	private int acceptById(String bearerToken, long inviteId) throws Exception {
		return this.mockMvc.perform(post("/v1/user/invites/{inviteId}/accept", inviteId)
				.header("Authorization", TestAuthSupport.bearer(bearerToken))).andReturn().getResponse().getStatus();
	}

	private int acceptByToken(String bearerToken, String inviteToken) throws Exception {
		return this.mockMvc.perform(post("/v1/user/invites/accept")
				.header("Authorization", TestAuthSupport.bearer(bearerToken))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"token\":\"%s\"}".formatted(inviteToken))).andReturn().getResponse().getStatus();
	}

	@Test
	void anExpiredInviteCannotBeAcceptedByIdOrToken() throws Exception {
		JsonNode invite = this.auth.invite(this.ownerToken, this.server.serverId(), this.inviteeEmail);
		expire(invite.get("inviteId").asLong());

		assertThat(acceptById(this.inviteeToken, invite.get("inviteId").asLong())).isEqualTo(401);
		assertThat(acceptByToken(this.inviteeToken, invite.get("token").asText())).isEqualTo(401);
	}

	@Test
	void anExpiredInviteCannotBePreviewed() throws Exception {
		JsonNode invite = this.auth.invite(this.ownerToken, this.server.serverId(), this.inviteeEmail);
		expire(invite.get("inviteId").asLong());

		this.mockMvc.perform(get("/v1/user/invites/preview").param("token", invite.get("token").asText())
						.header("Authorization", TestAuthSupport.bearer(this.inviteeToken)))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void anExpiredInviteDoesNotBlockInvitingTheSameAddressAgain() throws Exception {
		JsonNode stale = this.auth.invite(this.ownerToken, this.server.serverId(), this.inviteeEmail);
		expire(stale.get("inviteId").asLong());

		JsonNode fresh = this.auth.invite(this.ownerToken, this.server.serverId(), this.inviteeEmail);

		assertThat(acceptByToken(this.inviteeToken, fresh.get("token").asText())).isEqualTo(200);
	}

	@Test
	void aLiveInviteBlocksASecondInviteToTheSameAddress() throws Exception {
		this.auth.invite(this.ownerToken, this.server.serverId(), this.inviteeEmail);

		this.mockMvc.perform(post("/v1/servers/{serverId}/members/invite", this.server.serverId())
						.header("Authorization", TestAuthSupport.bearer(this.ownerToken))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"%s\"}".formatted(this.inviteeEmail)))
				.andExpect(status().isConflict());
	}

	@Test
	void anInviteIsConsumedByAcceptingIt() throws Exception {
		JsonNode invite = this.auth.invite(this.ownerToken, this.server.serverId(), this.inviteeEmail);

		assertThat(acceptByToken(this.inviteeToken, invite.get("token").asText())).isEqualTo(200);

		assertThat(acceptByToken(this.inviteeToken, invite.get("token").asText())).isEqualTo(401);
		assertThat(acceptById(this.inviteeToken, invite.get("inviteId").asLong())).isEqualTo(404);
	}

	@Test
	void anInviteSentToAnotherEmailIsForbiddenAndStaysUsable() throws Exception {
		JsonNode invite = this.auth.invite(this.ownerToken, this.server.serverId(), this.inviteeEmail);
		String otherToken = this.auth.register(TestAuthSupport.uniqueEmail("other"), PASSWORD).token();

		assertThat(acceptByToken(otherToken, invite.get("token").asText())).isEqualTo(403);
		assertThat(acceptById(otherToken, invite.get("inviteId").asLong())).isEqualTo(403);

		assertThat(acceptByToken(this.inviteeToken, invite.get("token").asText())).isEqualTo(200);
	}

	@Test
	void aGarbageTokenIsUnauthorized() throws Exception {
		assertThat(acceptByToken(this.inviteeToken, "not-a-real-token")).isEqualTo(401);
		assertThat(acceptById(this.inviteeToken, 987654321L)).isEqualTo(404);
	}

	@Test
	void aRevokedInviteCannotBeAccepted() throws Exception {
		JsonNode invite = this.auth.invite(this.ownerToken, this.server.serverId(), this.inviteeEmail);

		this.mockMvc.perform(delete("/v1/servers/{serverId}/invites/{inviteId}",
						this.server.serverId(), invite.get("inviteId").asLong())
						.header("Authorization", TestAuthSupport.bearer(this.ownerToken)))
				.andExpect(status().is2xxSuccessful());

		assertThat(acceptByToken(this.inviteeToken, invite.get("token").asText())).isEqualTo(401);
	}
}
