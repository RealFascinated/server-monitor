package cc.fascinated.monitor.user.preference;

import cc.fascinated.monitor.support.IntegrationTestBase;
import cc.fascinated.monitor.support.TestAuthSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserPreferencesControllerIntegrationTest extends IntegrationTestBase {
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
    void returnsDefaultsAndPersistsUpdates() throws Exception {
        this.mockMvc.perform(get("/v1/user/preferences")
                        .header("Authorization", TestAuthSupport.bearer(this.bearerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.key == 'metric_default_range')].value").value("7d"))
                .andExpect(jsonPath("$[?(@.key == 'sidebar_detailed_mode')].value").value(false));

        this.mockMvc.perform(put("/v1/user/preferences/sidebar_detailed_mode")
                        .header("Authorization", TestAuthSupport.bearer(this.bearerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.key").value("sidebar_detailed_mode"))
                .andExpect(jsonPath("$.value").value(true));

        this.mockMvc.perform(get("/v1/user/preferences")
                        .header("Authorization", TestAuthSupport.bearer(this.bearerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.key == 'sidebar_detailed_mode')].value").value(true));
    }

    @Test
    void rejectsUnknownPreference() throws Exception {
        this.mockMvc.perform(put("/v1/user/preferences/not_a_real_key")
                        .header("Authorization", TestAuthSupport.bearer(this.bearerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\":true}"))
                .andExpect(status().isNotFound());
    }

    private int putPreference(String bearerToken, String key, String body) throws Exception {
        return this.mockMvc.perform(put("/v1/user/preferences/{key}", key)
                        .header("Authorization", TestAuthSupport.bearer(bearerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn().getResponse().getStatus();
    }

    @Test
    void aPreferenceChangeIsNotVisibleToAnotherUser() throws Exception {
        String otherToken = this.auth.register(TestAuthSupport.uniqueEmail(), PASSWORD).token();

        org.assertj.core.api.Assertions.assertThat(putPreference(this.bearerToken, "sidebar_width", "{\"value\":400}")).isEqualTo(200);
        org.assertj.core.api.Assertions.assertThat(putPreference(this.bearerToken, "temperature_unit", "{\"value\":\"fahrenheit\"}")).isEqualTo(200);

        this.mockMvc.perform(get("/v1/user/preferences")
                        .header("Authorization", TestAuthSupport.bearer(otherToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.key == 'sidebar_width')].value").value(224))
                .andExpect(jsonPath("$[?(@.key == 'temperature_unit')].value").value("celsius"));
        this.mockMvc.perform(get("/v1/user/preferences")
                        .header("Authorization", TestAuthSupport.bearer(this.bearerToken)))
                .andExpect(jsonPath("$[?(@.key == 'sidebar_width')].value").value(400))
                .andExpect(jsonPath("$[?(@.key == 'temperature_unit')].value").value("fahrenheit"));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource(delimiter = '|', textBlock = """
            sidebar_detailed_mode | {"value":"yes"}
            sidebar_detailed_mode | {"value":1}
            sidebar_detailed_mode | {"value":null}
            sidebar_width         | {"value":"wide"}
            sidebar_width         | {"value":true}
            sidebar_width         | {"value":null}
            temperature_unit      | {"value":"kelvin"}
            temperature_unit      | {"value":5}
            metric_default_range  | {"value":"forever"}
            metric_refresh_interval | {"value":false}
            """)
    void aValueOfTheWrongTypeOrNotInTheEnumIsRejectedAndNothingIsStored(String key, String body) throws Exception {
        org.assertj.core.api.Assertions.assertThat(putPreference(this.bearerToken, key, body)).isEqualTo(400);

        this.mockMvc.perform(get("/v1/user/preferences")
                        .header("Authorization", TestAuthSupport.bearer(this.bearerToken)))
                .andExpect(jsonPath("$[?(@.key == '%s')].value".formatted(key)).value(
                        org.hamcrest.Matchers.not(org.hamcrest.Matchers.anyOf(
                                org.hamcrest.Matchers.is("yes"), org.hamcrest.Matchers.is("wide"),
                                org.hamcrest.Matchers.is("kelvin"), org.hamcrest.Matchers.is("forever")))));
    }
}
