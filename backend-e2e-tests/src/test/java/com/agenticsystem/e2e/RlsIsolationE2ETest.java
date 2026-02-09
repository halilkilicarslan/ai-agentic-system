package com.agenticsystem.e2e;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RlsIsolationE2ETest {

    @Test
    void shouldBlockCrossTenantAccessWhenTenantContextChanges() throws Exception {
        Assumptions.assumeTrue(DockerEnvironment.isDockerAvailable(), "Docker is required for e2e tests");

        try (PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")) {
            postgres.start();
            Flyway.configure()
                    .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                    .locations("classpath:db/migration")
                    .load()
                    .migrate();

            UUID orgA = UUID.randomUUID();
            UUID orgB = UUID.randomUUID();
            UUID executionId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();

            try (Connection admin = DriverManager.getConnection(
                    postgres.getJdbcUrl(),
                    postgres.getUsername(),
                    postgres.getPassword())
            ) {
                admin.createStatement().execute("create role app_rls_test login password 'app_rls_test'");
                admin.createStatement().execute("grant usage on schema public, app to app_rls_test");
                admin.createStatement().execute("grant select, insert on executions to app_rls_test");
            }

            try (Connection app = DriverManager.getConnection(
                    postgres.getJdbcUrl(),
                    "app_rls_test",
                    "app_rls_test")
            ) {
                setTenant(app, orgA);
                insertExecution(app, executionId, orgA, projectId);

                SQLException crossTenantInsert = assertThrows(SQLException.class, () ->
                        insertExecution(app, UUID.randomUUID(), orgB, projectId)
                );
                assertEquals("42501", crossTenantInsert.getSQLState());

                setTenant(app, orgB);
                assertEquals(0, countExecution(app, executionId));
            }
        }
    }

    private static void setTenant(Connection connection, UUID orgId) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "select set_config('app.current_org_id', ?, false)")
        ) {
            statement.setString(1, orgId.toString());
            statement.executeQuery();
        }
    }

    private static void insertExecution(Connection connection, UUID executionId, UUID orgId, UUID projectId) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "insert into executions(id, org_id, project_id, state, attempt_fence, preserve) values (?, ?, ?, 'QUEUED', 1, false)")
        ) {
            statement.setObject(1, executionId);
            statement.setObject(2, orgId);
            statement.setObject(3, projectId);
            statement.executeUpdate();
        }
    }

    private static int countExecution(Connection connection, UUID executionId) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "select count(*) from executions where id = ?")
        ) {
            statement.setObject(1, executionId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }
}
