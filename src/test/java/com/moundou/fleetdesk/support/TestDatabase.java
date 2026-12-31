package com.moundou.fleetdesk.support;

import org.flywaydb.core.Flyway;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.postgresql.PostgreSQLContainer;

import javax.sql.DataSource;

/**
 * The PostgreSQL that the slow suite runs against: a container by default, or the database
 * named by IT_DATABASE_URL on a machine without Docker. That database is WIPED by every test
 * class, so never point it at anything that matters.
 */
public final class TestDatabase {

    private static DriverManagerDataSource dataSource;

    private TestDatabase() { }

    public static synchronized DataSource dataSource() {
        if (dataSource == null) {
            String external = System.getenv("IT_DATABASE_URL");
            if (external != null && !external.isBlank()) {
                dataSource = new DriverManagerDataSource(external);
            } else {
                if (!DockerClientFactory.instance().isDockerAvailable()) {
                    throw new IllegalStateException("The slow suite needs a PostgreSQL. Start Docker, or set "
                            + "IT_DATABASE_URL to a database that may be erased (see the README).");
                }
                PostgreSQLContainer container = new PostgreSQLContainer("postgres:16-alpine");
                container.start();   // removed by Testcontainers when the tests end
                dataSource = new DriverManagerDataSource(
                        container.getJdbcUrl(), container.getUsername(), container.getPassword());
            }
        }
        return dataSource;
    }

    /** Empties the database, leaving no tables. */
    public static void wipe() {
        Flyway.configure().dataSource(dataSource()).cleanDisabled(false).load().clean();
    }

    /** Empties the database, then applies every migration. */
    public static void migrateFromEmpty() {
        wipe();
        Flyway.configure().dataSource(dataSource()).load().migrate();
    }

    /** Points the application under test at this database. */
    public static void register(DynamicPropertyRegistry registry) {
        dataSource();
        registry.add("spring.datasource.url", () -> dataSource.getUrl());
        registry.add("spring.datasource.username", () -> dataSource.getUsername() == null ? "" : dataSource.getUsername());
        registry.add("spring.datasource.password", () -> dataSource.getPassword() == null ? "" : dataSource.getPassword());
    }
}
