package cc.fascinated.monitor.support;

import cc.fascinated.monitor.user.session.AuthTokenResponse;
import cc.fascinated.monitor.server.CreatedServerResponse;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public final class TestAuthSupport {
    public static final String TEST_USER_AGENT =
            "Mozilla/5.0 (X11; Linux x86_64; rv:128.0) Gecko/20100101 Firefox/128.0";

    private final MockMvc mockMvc;
    private final ObjectMapper objectMapper;

    public TestAuthSupport(MockMvc mockMvc, ObjectMapper objectMapper) {
        this.mockMvc = mockMvc;
        this.objectMapper = objectMapper;
    }

    /** The register request, for tests that expect it to fail. */
    public static MockHttpServletRequestBuilder registerRequest(String email, String password) {
        return post("/v1/auth/register")
                .header("User-Agent", TEST_USER_AGENT)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, password));
    }

    /** The login request, for tests that expect it to fail. */
    public static MockHttpServletRequestBuilder loginRequest(String email, String password) {
        return post("/v1/auth/login")
                .header("User-Agent", TEST_USER_AGENT)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, password));
    }

    public AuthTokenResponse register(String email, String password) throws Exception {
        MvcResult result = this.mockMvc.perform(registerRequest(email, password))
                .andExpect(status().isOk())
                .andReturn();
        return this.objectMapper.readValue(result.getResponse().getContentAsString(), AuthTokenResponse.class);
    }

    public AuthTokenResponse login(String email, String password) throws Exception {
        MvcResult result = this.mockMvc.perform(loginRequest(email, password))
                .andExpect(status().isOk())
                .andReturn();
        return this.objectMapper.readValue(result.getResponse().getContentAsString(), AuthTokenResponse.class);
    }

    public CreatedServerResponse createServer(String bearerToken, String name) throws Exception {
        MvcResult result = this.mockMvc.perform(post("/v1/servers/create")
                        .header("Authorization", bearer(bearerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s"}
                                """.formatted(name)))
                .andExpect(status().isOk())
                .andReturn();
        return this.objectMapper.readValue(result.getResponse().getContentAsString(), CreatedServerResponse.class);
    }

    /** Creates an API token through the REST API and returns the parsed response, asserting its status. */
    public JsonNode createApiToken(String bearerToken, Map<String, Object> body, int expectedStatus) throws Exception {
        String response = this.mockMvc.perform(post("/v1/user/api-tokens")
                        .header("Authorization", bearer(bearerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(this.objectMapper.writeValueAsString(body)))
                .andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
        return response.isEmpty() ? null : this.objectMapper.readTree(response);
    }

    public static String bearer(String token) {
        return "Bearer " + token;
    }

    public static String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }

    public static String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID() + "@example.com";
    }
}
