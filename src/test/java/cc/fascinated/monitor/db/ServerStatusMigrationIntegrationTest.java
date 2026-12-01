package cc.fascinated.monitor.db;

import cc.fascinated.monitor.support.IntegrationTestBase;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs V17 against rows written by V16, in a scratch schema so the shared test schema is untouched. */
class ServerStatusMigrationIntegrationTest extends IntegrationTestBase {
	private static final String SCHEMA = "v17_migration_test";

	@AfterEach
	void dropScratchSchema() throws SQLException {
		try (Connection connection = connect(); Statement statement = connection.createStatement()) {
			statement.execute("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
		}
	}

	@Test
	void ordinalsBecomeEnumNamesAndUnknownOrdinalsBecomeNull() throws SQLException {
		flyway("16").migrate();
		Map<String, Integer> ordinalByServerName = new LinkedHashMap<>();
		ordinalByServerName.put("online", 0);
		ordinalByServerName.put("offline", 1);
		ordinalByServerName.put("pending", 2);
		ordinalByServerName.put("unknown-ordinal", 7);
		ordinalByServerName.put("never-reported", null);
		try (Connection connection = connect();
			 PreparedStatement insert = connection.prepareStatement(
					 "INSERT INTO " + SCHEMA + ".servers (server_name, status, created_at) VALUES (?, ?, NOW())")) {
			for (Map.Entry<String, Integer> entry : ordinalByServerName.entrySet()) {
				insert.setString(1, entry.getKey());
				insert.setObject(2, entry.getValue());
				insert.executeUpdate();
			}
		}

		flyway(null).migrate();

		Map<String, String> statusByServerName = new LinkedHashMap<>();
		try (Connection connection = connect(); Statement statement = connection.createStatement();
			 ResultSet rows = statement.executeQuery("SELECT server_name, status FROM " + SCHEMA + ".servers ORDER BY id")) {
			while (rows.next()) {
				statusByServerName.put(rows.getString("server_name"), rows.getString("status"));
			}
		}
		assertThat(statusByServerName)
				.containsEntry("online", "ONLINE")
				.containsEntry("offline", "OFFLINE")
				.containsEntry("pending", "PENDING")
				.containsEntry("unknown-ordinal", null)
				.containsEntry("never-reported", null)
				.hasSize(5);
	}

	@Test
	void theStatusColumnIsText() throws SQLException {
		flyway(null).migrate();

		try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement("""
				SELECT data_type FROM information_schema.columns
				WHERE table_schema = ? AND table_name = 'servers' AND column_name = 'status'
				""")) {
			statement.setString(1, SCHEMA);
			try (ResultSet rows = statement.executeQuery()) {
				assertThat(rows.next()).isTrue();
				assertThat(rows.getString("data_type")).isEqualTo("text");
			}
		}
	}

	private static Flyway flyway(String targetVersion) {
		var configuration = Flyway.configure()
				.dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
				.schemas(SCHEMA)
				.createSchemas(true);
		if (targetVersion != null) {
			configuration.target(targetVersion);
		}
		return configuration.load();
	}

	private static Connection connect() throws SQLException {
		return DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
	}
}
