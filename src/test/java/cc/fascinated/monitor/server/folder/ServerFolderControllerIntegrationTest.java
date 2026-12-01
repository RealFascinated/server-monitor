package cc.fascinated.monitor.server.folder;

import cc.fascinated.monitor.support.IntegrationTestBase;
import cc.fascinated.monitor.support.TestAuthSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ServerFolderControllerIntegrationTest extends IntegrationTestBase {
    private static final String PASSWORD = "password123";

    @Autowired
    private ObjectMapper objectMapper;

    private TestAuthSupport auth;
    private String bearerToken;

    @BeforeEach
    void setUp() throws Exception {
        this.auth = new TestAuthSupport(this.mockMvc, this.objectMapper);
        this.bearerToken = this.auth.register(TestAuthSupport.uniqueEmail(), PASSWORD).token();
    }

    @Test
    void managesFoldersAndAssignments() throws Exception {
        var createdFolder = this.mockMvc.perform(post("/v1/user/server-folders")
                        .header("Authorization", TestAuthSupport.bearer(this.bearerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Production\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Production"))
                .andExpect(jsonPath("$.position").value(0))
                .andReturn();

        long folderId = this.objectMapper.readTree(createdFolder.getResponse().getContentAsString())
                .get("id")
                .asLong();

        var server = this.auth.createServer(this.bearerToken, "prod-db");

        this.mockMvc.perform(patch("/v1/servers/{serverId}/folder", server.serverId())
                        .header("Authorization", TestAuthSupport.bearer(this.bearerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderName\":\"Production\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.folderName").value("Production"));

        this.mockMvc.perform(get("/v1/user/server-folders")
                        .header("Authorization", TestAuthSupport.bearer(this.bearerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Production"));

        this.mockMvc.perform(post("/v1/user/server-folders/{folderId}/rename", folderId)
                        .header("Authorization", TestAuthSupport.bearer(this.bearerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Prod\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Prod"));

        this.mockMvc.perform(delete("/v1/user/server-folders/{folderId}", folderId)
                        .header("Authorization", TestAuthSupport.bearer(this.bearerToken)))
                .andExpect(status().isNoContent());

        this.mockMvc.perform(get("/v1/user/server-folders")
                        .header("Authorization", TestAuthSupport.bearer(this.bearerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private long createFolder(String bearerToken, String name) throws Exception {
        var created = this.mockMvc.perform(post("/v1/user/server-folders")
                        .header("Authorization", TestAuthSupport.bearer(bearerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\"}".formatted(name)))
                .andExpect(status().isOk())
                .andReturn();
        return this.objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void anotherUserCannotRenameOrDeleteMyFolder() throws Exception {
        String otherToken = this.auth.register(TestAuthSupport.uniqueEmail(), PASSWORD).token();
        long folderId = createFolder(this.bearerToken, "Private");

        this.mockMvc.perform(post("/v1/user/server-folders/{folderId}/rename", folderId)
                        .header("Authorization", TestAuthSupport.bearer(otherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hijacked\"}"))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(delete("/v1/user/server-folders/{folderId}", folderId)
                        .header("Authorization", TestAuthSupport.bearer(otherToken)))
                .andExpect(status().isNotFound());

        this.mockMvc.perform(get("/v1/user/server-folders")
                        .header("Authorization", TestAuthSupport.bearer(otherToken)))
                .andExpect(jsonPath("$.length()").value(0));
        this.mockMvc.perform(get("/v1/user/server-folders")
                        .header("Authorization", TestAuthSupport.bearer(this.bearerToken)))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Private"));
    }

    @Test
    void folderNamesAreScopedPerUserAndUniqueWithinOne() throws Exception {
        String otherToken = this.auth.register(TestAuthSupport.uniqueEmail(), PASSWORD).token();
        createFolder(this.bearerToken, "Shared name");
        createFolder(otherToken, "Shared name");

        this.mockMvc.perform(post("/v1/user/server-folders")
                        .header("Authorization", TestAuthSupport.bearer(this.bearerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Shared name\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void aStrangerCannotFileSomebodyElsesServerIntoTheirFolder() throws Exception {
        String strangerToken = this.auth.register(TestAuthSupport.uniqueEmail(), PASSWORD).token();
        createFolder(strangerToken, "Mine");
        var server = this.auth.createServer(this.bearerToken, "not-theirs");

        int statusCode = this.mockMvc.perform(patch("/v1/servers/{serverId}/folder", server.serverId())
                        .header("Authorization", TestAuthSupport.bearer(strangerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderName\":\"Mine\"}"))
                .andReturn().getResponse().getStatus();

        org.assertj.core.api.Assertions.assertThat(statusCode).isIn(403, 404);
    }
}
