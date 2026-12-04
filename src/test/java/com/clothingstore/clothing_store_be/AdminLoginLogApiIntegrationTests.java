package com.clothingstore.clothing_store_be;

import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Locale;

import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.ADMIN_PASSWORD;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.CUSTOMER_ROLE;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.MAX_FAILED_ATTEMPTS;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.WRONG_PASSWORD;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AdminLoginLogApiIntegrationTests {

    private static final String LOGIN_SUCCEEDED = "Admin login succeeded";
    private static final String LOGIN_FAILED = "Admin login failed";
    private static final String LOGIN_THROTTLED = "Admin login rejected after too many failed attempts";

    @LocalServerPort
    private int port;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

    private AdminApiTestFixtures fixtures;

    @BeforeEach
    void createFixtures() {
        fixtures = new AdminApiTestFixtures(port, userRepository, jwtEncoder);
    }

    private static void assertNoSecrets(CapturedOutput output, List<String> secrets) {
        String captured = output.getAll();
        secrets.forEach(secret -> assertThat(captured).as("log output").doesNotContain(secret)
                .doesNotContainIgnoringCase(secret.toLowerCase(Locale.ROOT)));
    }

    @Test
    void successfulLoginLogsWithoutEmailPasswordHashOrToken(CapturedOutput output) {
        User admin = fixtures.saveUser(fixtures.uniqueEmail(), UserRole.ADMIN, true);

        CartApiTestResponse login = fixtures.login(admin.email().toUpperCase(Locale.ROOT), ADMIN_PASSWORD);
        String accessToken = login.read("$.accessToken");
        assertThat(fixtures.getMeWithToken(accessToken).status()).isEqualTo(200);

        assertThat(output.getAll()).contains(LOGIN_SUCCEEDED);
        assertNoSecrets(output, List.of(admin.email(), ADMIN_PASSWORD, admin.passwordHash(), accessToken,
                accessToken.split("\\.")[2], admin.id()));
    }

    @Test
    void failedAndThrottledLoginsLogWithoutEmailOrAttemptedPassword(CapturedOutput output) {
        User admin = fixtures.saveUser(fixtures.uniqueEmail(), UserRole.ADMIN, true);
        String unknownEmail = fixtures.uniqueEmail();

        assertThat(fixtures.login(unknownEmail, WRONG_PASSWORD).status()).isEqualTo(401);
        for (int attempt = 0; attempt < MAX_FAILED_ATTEMPTS; attempt++) {
            assertThat(fixtures.login(admin.email(), WRONG_PASSWORD).status()).isEqualTo(401);
        }
        assertThat(fixtures.login(admin.email(), ADMIN_PASSWORD).status()).isEqualTo(429);

        assertThat(output.getAll()).contains(LOGIN_FAILED).contains(LOGIN_THROTTLED);
        assertNoSecrets(output, List.of(admin.email(), unknownEmail, WRONG_PASSWORD, ADMIN_PASSWORD,
                admin.passwordHash()));
    }

    @Test
    void rejectedTokensAreNotLogged(CapturedOutput output) {
        User customer = fixtures.saveUser(fixtures.uniqueEmail(), UserRole.CUSTOMER, true);
        String customerToken = fixtures.validToken(customer.id(), List.of(CUSTOMER_ROLE));
        String garbageToken = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ4In0.not-a-valid-signature-value";

        assertThat(fixtures.getMeWithToken(customerToken).status()).isEqualTo(403);
        assertThat(fixtures.getMeWithToken(garbageToken).status()).isEqualTo(401);

        assertNoSecrets(output, List.of(customerToken, customerToken.split("\\.")[2], garbageToken,
                "not-a-valid-signature-value"));
    }
}
