package com.xishi.helper.migration;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.output.MigrateResult;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class MySqlMigrationVerificationTest {

    private static final int EXPECTED_MIGRATION_COUNT = 19;
    private static final String EXPECTED_CURRENT_VERSION = "20";

    @Test
    void appliesAllMigrationsToEmptyMysqlAndBuildsExpectedSchema() throws SQLException {
        assumeTrue(
                Boolean.parseBoolean(System.getenv("RUN_MYSQL_MIGRATION_TEST")),
                "Set RUN_MYSQL_MIGRATION_TEST=true or run verify-mysql-migrations.ps1");

        String url = requiredEnvironmentVariable("MYSQL_MIGRATION_JDBC_URL");
        String username = requiredEnvironmentVariable("MYSQL_MIGRATION_USERNAME");
        String password = requiredEnvironmentVariable("MYSQL_MIGRATION_PASSWORD");

        Flyway flyway = Flyway.configure()
                .dataSource(url, username, password)
                .locations("classpath:db/migration_mysql")
                .cleanDisabled(true)
                .load();

        MigrateResult result = flyway.migrate();
        MigrationInfo current = flyway.info().current();

        assertTrue(result.success, "Flyway migration should succeed");
        assertEquals(EXPECTED_MIGRATION_COUNT, result.migrationsExecuted);
        assertNotNull(current);
        assertEquals(EXPECTED_CURRENT_VERSION, current.getVersion().getVersion());
        assertEquals(0, flyway.info().pending().length, "No migration should remain pending");

        try (Connection connection = DriverManager.getConnection(url, username, password)) {
            assertEquals(
                    EXPECTED_MIGRATION_COUNT,
                    queryLong(
                            connection,
                            "SELECT COUNT(*) FROM flyway_schema_history WHERE success = 1"));

            assertTableExists(connection, "task");
            assertTableExists(connection, "game");
            assertTableExists(connection, "agent_trace");
            assertTableExists(connection, "family_member");
            assertTableExists(connection, "gift_record");
            assertTableExists(connection, "sms_verification_code");
            assertTableExists(connection, "family_activity");
            assertTableExists(connection, "user_feedback");
            assertTableExists(connection, "auth_refresh_token");

            assertColumnExists(connection, "task", "owner_member_id");
            assertColumnExists(connection, "task", "due_time");
            assertColumnExists(connection, "family_member", "phone");
            assertColumnExists(connection, "family_member", "phone_verified_at");
            assertColumnExists(connection, "family_member", "is_custom");
            assertColumnExists(connection, "family_member", "custom_role_title");
            assertColumnExists(connection, "family_member", "token_version");
            assertColumnExists(connection, "agent_trace", "member_id");
            assertColumnExists(connection, "sms_verification_code", "code_hash");
            assertColumnExists(connection, "gift_record", "amount");
            assertColumnExists(connection, "family_activity", "actor_member_id");
            assertColumnExists(connection, "family_activity", "actor_name");
            assertColumnExists(connection, "family_activity", "action");
            assertColumnExists(connection, "family_activity", "summary");
            assertColumnExists(connection, "user_feedback", "member_id");
            assertColumnExists(connection, "user_feedback", "rating");
            assertColumnExists(connection, "user_feedback", "message");
            assertColumnExists(connection, "auth_refresh_token", "token_hash");
            assertColumnExists(connection, "auth_refresh_token", "member_id");
            assertColumnExists(connection, "auth_refresh_token", "family_id");
            assertColumnExists(connection, "auth_refresh_token", "consumed_at");
            assertColumnExists(connection, "auth_refresh_token", "revoked_at");

            assertIndexExists(connection, "task", "idx_task_owner_member_status");
            assertIndexExists(connection, "task", "idx_task_owner_member_due_time");
            assertIndexExists(connection, "agent_trace", "idx_agent_trace_member_created");
            assertIndexExists(connection, "sms_verification_code", "idx_sms_code_lookup");
            assertIndexExists(connection, "gift_record", "idx_gift_record_created_at");
            assertIndexExists(connection, "family_activity", "idx_family_activity_created_at");
            assertIndexExists(connection, "user_feedback", "idx_user_feedback_created_at");
            assertIndexExists(
                    connection,
                    "auth_refresh_token",
                    "idx_auth_refresh_member_family");

            assertForeignKeyExists(connection, "task", "fk_task_owner_member");
            assertForeignKeyExists(connection, "agent_trace", "fk_agent_trace_member");
            assertForeignKeyExists(connection, "family_activity", "fk_family_activity_member");
            assertForeignKeyExists(connection, "user_feedback", "fk_user_feedback_member");
            assertForeignKeyExists(
                    connection,
                    "auth_refresh_token",
                    "fk_auth_refresh_member");

            assertEquals(6, queryLong(connection, "SELECT COUNT(*) FROM family_member"));
            assertEquals(5, queryLong(connection, "SELECT COUNT(*) FROM game"));
            assertEquals(
                    6,
                    queryLong(
                            connection,
                            "SELECT COUNT(*) FROM family_member WHERE password LIKE '$2a$10$%'"));
            assertEquals(
                    1,
                    queryLong(
                            connection,
                            "SELECT COUNT(*) FROM family_member WHERE username = 'groom'"));
            assertEquals(
                    1,
                    queryLong(
                            connection,
                            "SELECT COUNT(*) FROM family_member "
                                    + "WHERE username = 'host' AND name = '管理员'"));
            assertFalse(
                    queryLong(
                            connection,
                            "SELECT COUNT(*) FROM family_member WHERE password = '888888'") > 0,
                    "Migration should not leave plaintext demo passwords");
            assertEquals(
                    0,
                    queryLong(
                            connection,
                            "SELECT COUNT(*) FROM task WHERE BINARY title = 'Day3??????'"),
                    "Migration should repair the malformed demo task title");
        }
    }

    private static void assertTableExists(Connection connection, String tableName)
            throws SQLException {
        assertEquals(
                1,
                queryLong(
                        connection,
                        "SELECT COUNT(*) FROM information_schema.tables "
                                + "WHERE table_schema = DATABASE() AND table_name = ?",
                        tableName),
                "Missing table: " + tableName);
    }

    private static void assertColumnExists(
            Connection connection,
            String tableName,
            String columnName) throws SQLException {
        assertEquals(
                1,
                queryLong(
                        connection,
                        "SELECT COUNT(*) FROM information_schema.columns "
                                + "WHERE table_schema = DATABASE() AND table_name = ? "
                                + "AND column_name = ?",
                        tableName,
                        columnName),
                "Missing column: " + tableName + "." + columnName);
    }

    private static void assertIndexExists(
            Connection connection,
            String tableName,
            String indexName) throws SQLException {
        assertEquals(
                1,
                queryLong(
                        connection,
                        "SELECT COUNT(DISTINCT index_name) FROM information_schema.statistics "
                                + "WHERE table_schema = DATABASE() AND table_name = ? "
                                + "AND index_name = ?",
                        tableName,
                        indexName),
                "Missing index: " + tableName + "." + indexName);
    }

    private static void assertForeignKeyExists(
            Connection connection,
            String tableName,
            String constraintName) throws SQLException {
        assertEquals(
                1,
                queryLong(
                        connection,
                        "SELECT COUNT(*) FROM information_schema.referential_constraints "
                                + "WHERE constraint_schema = DATABASE() "
                                + "AND table_name = ? AND constraint_name = ?",
                        tableName,
                        constraintName),
                "Missing foreign key: " + tableName + "." + constraintName);
    }

    private static long queryLong(Connection connection, String sql, Object... parameters)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) {
                statement.setObject(i + 1, parameters[i]);
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next(), "Query should return one row");
                return resultSet.getLong(1);
            }
        }
    }

    private static String requiredEnvironmentVariable(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing environment variable: " + name);
        }
        return value;
    }
}
