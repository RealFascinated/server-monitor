package cc.fascinated.monitor.common.web;

import cc.fascinated.monitor.support.IntegrationTestBase;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthenticationRequiredIntegrationTest extends IntegrationTestBase {
    @ParameterizedTest
    @ValueSource(strings = {"/v1/auth/@me", "/v1/user/servers", "/v1/user/preferences", "/v1/servers/1"})
    void protectedEndpointsRejectRequestsWithoutAToken(String path) throws Exception {
        this.mockMvc.perform(get(path))
                .andExpect(status().isUnauthorized());
    }
}
