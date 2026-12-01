package cc.fascinated.monitor.support;

import cc.fascinated.monitor.alert.engine.AlertDispatcher;
import cc.fascinated.monitor.alert.engine.AlertSeriesStates;
import cc.fascinated.monitor.alert.engine.AlertRuleCache;
import cc.fascinated.monitor.preference.PreferenceStore;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.stream.Collectors;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTestBase {
    private static final DockerImageName POSTGRES_IMAGE = DockerImageName.parse("postgres:18-alpine");
    private static final DockerImageName VICTORIA_METRICS_IMAGE =
            DockerImageName.parse("victoriametrics/victoria-metrics:latest");

    // Started once per JVM: Spring caches the application context across test classes, so the
    // containers must outlive any single class (per-class @Container lifecycle leaves a stale JDBC URL).
    protected static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(POSTGRES_IMAGE)
            .withDatabaseName("monitor")
            .withUsername("monitor")
            .withPassword("monitor");

    static final GenericContainer<?> VICTORIA_METRICS = new GenericContainer<>(VICTORIA_METRICS_IMAGE)
            .withExposedPorts(8428)
            .withCommand("-storageDataPath=/storage", "-httpListenAddr=:8428");

    static {
        POSTGRES.start();
        VICTORIA_METRICS.start();
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private AlertRuleCache alertRuleCache;

    @Autowired
    private AlertSeriesStates alertSeriesStates;

    @Autowired
    private AlertDispatcher alertDispatcher;

    @Autowired
    private PreferenceStore preferenceStore;

    @BeforeEach
    void resetIntegrationState() {
        truncateAllTables();
        deleteAllMetricSeries();
        this.alertRuleCache.invalidateAll();
        this.alertSeriesStates.clear();
        this.alertDispatcher.reset();
        this.preferenceStore.clear();
    }

    /**
     * Truncates every table the schema currently has except Flyway's history, so a table added by a new migration
     * is reset without anyone remembering to list it here.
     */
    private void truncateAllTables() {
        List<String> tables = this.jdbcTemplate.queryForList("""
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = current_schema()
                  AND table_type = 'BASE TABLE'
                  AND table_name <> 'flyway_schema_history'
                """, String.class);
        if (!tables.isEmpty()) {
            this.jdbcTemplate.execute("TRUNCATE TABLE "
                    + tables.stream().map(table -> "\"" + table + "\"").collect(Collectors.joining(", "))
                    + " RESTART IDENTITY CASCADE");
        }
    }

    /**
     * Server ids restart from 1 after every truncate, so samples a previous test wrote for "server 1" would otherwise
     * show up in this test's queries and previews.
     */
    private static void deleteAllMetricSeries() {
        URI deleteUrl = URI.create("http://%s:%d/api/v1/admin/tsdb/delete_series?match[]=%s".formatted(
                VICTORIA_METRICS.getHost(), VICTORIA_METRICS.getMappedPort(8428), "%7B__name__%3D~%22.%2B%22%7D"));
        try {
            HttpResponse<Void> response = HttpClient.newHttpClient().send(
                    HttpRequest.newBuilder(deleteUrl).POST(HttpRequest.BodyPublishers.noBody()).build(),
                    HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() / 100 != 2) {
                throw new IllegalStateException("VictoriaMetrics delete_series failed: " + response.statusCode());
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add(
                "monitor.victoriametrics.import-url",
                () -> "http://%s:%d/api/v1/import/prometheus".formatted(
                        VICTORIA_METRICS.getHost(),
                        VICTORIA_METRICS.getMappedPort(8428)
                )
        );
    }
}
