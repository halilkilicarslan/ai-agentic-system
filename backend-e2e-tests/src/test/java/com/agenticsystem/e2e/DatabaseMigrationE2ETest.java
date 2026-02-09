package com.agenticsystem.e2e;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import org.testcontainers.containers.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseMigrationE2ETest {

    @Test
    void shouldApplyMigrationAndCreateCoreTables() throws Exception {
        Assumptions.assumeTrue(DockerEnvironment.isDockerAvailable(), "Docker is required for e2e tests");

        try (PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")) {
            postgres.start();

            Flyway.configure()
                    .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                    .locations("classpath:db/migration")
                    .load()
                    .migrate();

            try (Connection connection = DriverManager.getConnection(
                    postgres.getJdbcUrl(),
                    postgres.getUsername(),
                    postgres.getPassword())
            ) {
                assertTrue(tableExists(connection, "executions"));
                assertTrue(tableExists(connection, "pq_registry_sets"));
                assertTrue(tableExists(connection, "usage_ledger"));
                assertTrue(tableExists(connection, "provider_policies"));
                assertTrue(tableExists(connection, "provider_policy_audit"));
                assertTrue(tableExists(connection, "preserved_snapshots"));
                assertTrue(tableExists(connection, "outbox_events"));
                assertTrue(tableExists(connection, "execution_dlq_events"));
                assertTrue(policyExists(connection, "executions_isolation"));
                assertTrue(policyExists(connection, "usage_ledger_isolation"));
                assertTrue(indexExists(connection, "uq_preserved_snapshots_execution_checksum"));
                assertTrue(indexExists(connection, "idx_provider_policy_audit_provider_created"));
                assertTrue(indexExists(connection, "idx_execution_dlq_events_pending"));
                assertTrue(columnExists(connection, "pq_registry_sets", "grace_previous_set_id"));
            }
        }
    }

    private static boolean tableExists(Connection connection, String tableName) throws Exception {
        try (ResultSet resultSet = connection.createStatement()
                .executeQuery("select to_regclass('public." + tableName + "')")) {
            resultSet.next();
            return resultSet.getString(1) != null;
        }
    }

    private static boolean policyExists(Connection connection, String policyName) throws Exception {
        try (ResultSet resultSet = connection.createStatement().executeQuery(
                "select count(*) from pg_policies where policyname = '" + policyName + "'"
        )) {
            resultSet.next();
            return resultSet.getInt(1) == 1;
        }
    }

    private static boolean indexExists(Connection connection, String indexName) throws Exception {
        try (ResultSet resultSet = connection.createStatement().executeQuery(
                "select count(*) from pg_indexes where indexname = '" + indexName + "'"
        )) {
            resultSet.next();
            return resultSet.getInt(1) == 1;
        }
    }

    private static boolean columnExists(Connection connection, String tableName, String columnName) throws Exception {
        try (ResultSet resultSet = connection.createStatement().executeQuery(
                "select count(*) from information_schema.columns where table_name = '" + tableName
                        + "' and column_name = '" + columnName + "'"
        )) {
            resultSet.next();
            return resultSet.getInt(1) == 1;
        }
    }
}
