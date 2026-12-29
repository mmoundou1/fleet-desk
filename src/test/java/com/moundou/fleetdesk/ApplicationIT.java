package com.moundou.fleetdesk;

import com.moundou.fleetdesk.support.TestDatabase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/** Slow suite. The whole application, started on an empty database as a new deployment would be. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT,
        properties = "fleetdesk.first-admin-email= Admin@Example.com ")
class ApplicationIT {

    @DynamicPropertySource
    static void emptyDatabase(DynamicPropertyRegistry registry) {
        TestDatabase.wipe();
        TestDatabase.register(registry);
    }

    @Autowired JdbcClient jdbc;
    @Autowired ServletWebServerApplicationContext context;
    @LocalServerPort int port;

    @Test
    void startupAppliesEveryMigration() {
        assertThat(jdbc.sql("SELECT version FROM flyway_schema_history WHERE success ORDER BY installed_rank")
                .query(String.class).list()).containsExactly("1", "2", "3");
    }

    @Test
    void theFirstAdministratorIsRegistered() {
        assertThat(jdbc.sql("SELECT email || ' ' || role FROM employee JOIN employee_role USING (employee_id)")
                .query(String.class).list()).containsExactly("admin@example.com system_administrator");
    }

    @Test
    void sessionsEndAfterThirtyMinutesWithoutActivity() {                          // T-Login-4a, Auth.Login-4
        assertThat(context.getServletContext().getSessionTimeout()).isEqualTo(30);
    }

    @Test
    void signInLeavesForGoogleWithASecureCookie() throws Exception {
        HttpResponse<String> response = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/oauth2/authorization/google")).build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.headers().firstValue("Location").orElseThrow()).startsWith("https://accounts.google.com/");
        assertThat(response.headers().firstValue("Set-Cookie").orElseThrow())
                .contains("Secure", "HttpOnly", "SameSite=Lax");
    }
}
