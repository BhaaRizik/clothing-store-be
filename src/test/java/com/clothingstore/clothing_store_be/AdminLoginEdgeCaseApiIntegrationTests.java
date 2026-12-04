package com.clothingstore.clothing_store_be;

import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.ADMIN_PASSWORD;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.LOGIN_PATH;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.MAX_FAILED_ATTEMPTS;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.PROBLEM_JSON;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.WRONG_PASSWORD;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.loginBody;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AdminLoginEdgeCaseApiIntegrationTests {

    private static final String JSON = "application/json";
    private static final int CONCURRENT_ATTEMPTS = 20;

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

    private static void assertProblem(CartApiTestResponse response, int status, String code) {
        assertThat(response.status()).isEqualTo(status);
        assertThat(response.header("Content-Type")).startsWith(PROBLEM_JSON);
        assertThat(response.<String>read("$.code")).isEqualTo(code);
        assertThat(response.<Integer>read("$.status")).isEqualTo(status);
    }

    private static String mixedCase(String email) {
        StringBuilder mixed = new StringBuilder();
        for (int index = 0; index < email.length(); index++) {
            char character = email.charAt(index);
            mixed.append(index % 2 == 0 ? Character.toUpperCase(character) : character);
        }
        return mixed.toString();
    }

    private static String emailOfLength(int length) {
        String localPart = "a".repeat(64);
        String domain = "b".repeat(63) + "." + "c".repeat(63) + "." + "d".repeat(length - 64 - 1 - 63 - 1 - 63 - 1);
        return localPart + "@" + domain;
    }

    private void failLogins(String email, int failures) {
        for (int attempt = 0; attempt < failures; attempt++) {
            assertThat(fixtures.login(email, WRONG_PASSWORD).status()).as("failure %d", attempt + 1).isEqualTo(401);
        }
    }

    @Test
    void loginWithAMixedCaseEmailOpensTheAdminArea() {
        String email = fixtures.uniqueEmail();
        fixtures.saveUser(email, UserRole.ADMIN, true);

        CartApiTestResponse response = fixtures.login(mixedCase(email), ADMIN_PASSWORD);

        assertThat(response.status()).isEqualTo(200);
        assertThat(fixtures.getMeWithToken(response.read("$.accessToken")).<String>read("$.email")).isEqualTo(email);
    }

    @Test
    void loginWithSurroundingWhitespaceInTheEmailIsAValidationErrorNot500() {
        String email = fixtures.uniqueEmail();
        fixtures.saveUser(email, UserRole.ADMIN, true);

        CartApiTestResponse response = fixtures.login("  " + email.toUpperCase(Locale.ROOT) + "  ", ADMIN_PASSWORD);

        assertProblem(response, 400, "VALIDATION_ERROR");
        assertThat(response.<List<String>>read("$.errors[*].field")).containsExactly("email");
    }

    @Test
    void throttleCountsFailuresAcrossEmailCaseVariants() {
        String email = fixtures.uniqueEmail();
        fixtures.saveUser(email, UserRole.ADMIN, true);
        List<String> variants = List.of(email, email.toUpperCase(Locale.ROOT), mixedCase(email),
                email.toUpperCase(Locale.ROOT), mixedCase(email));
        variants.forEach(variant -> assertThat(fixtures.login(variant, WRONG_PASSWORD).status()).isEqualTo(401));

        CartApiTestResponse throttled = fixtures.login(email, ADMIN_PASSWORD);

        assertProblem(throttled, 429, "TOO_MANY_LOGIN_ATTEMPTS");
        assertThat(throttled.header("Retry-After")).isNotBlank();
    }

    @Test
    void fourFailuresAreNotYetThrottledAndTheFifthLocksTheAccount() {
        String email = fixtures.uniqueEmail();
        fixtures.saveUser(email, UserRole.ADMIN, true);
        failLogins(email, MAX_FAILED_ATTEMPTS - 1);

        assertProblem(fixtures.login(email, WRONG_PASSWORD), 401, "INVALID_CREDENTIALS");
        assertProblem(fixtures.login(email, ADMIN_PASSWORD), 429, "TOO_MANY_LOGIN_ATTEMPTS");
    }

    @Test
    void throttleAppliesToUnknownEmailsWithTheSameResponseShape() {
        String unknownEmail = fixtures.uniqueEmail();
        failLogins(unknownEmail, MAX_FAILED_ATTEMPTS);

        CartApiTestResponse throttled = fixtures.login(unknownEmail, ADMIN_PASSWORD);

        assertProblem(throttled, 429, "TOO_MANY_LOGIN_ATTEMPTS");
        assertThat(throttled.<Integer>read("$.retryAfterSeconds")).isPositive();
    }

    @Test
    void successfulLoginResetsTheFailureCounter() {
        String email = fixtures.uniqueEmail();
        fixtures.saveUser(email, UserRole.ADMIN, true);
        failLogins(email, MAX_FAILED_ATTEMPTS - 1);
        assertThat(fixtures.login(email, ADMIN_PASSWORD).status()).isEqualTo(200);

        failLogins(email, MAX_FAILED_ATTEMPTS - 1);

        assertThat(fixtures.login(email, ADMIN_PASSWORD).status()).isEqualTo(200);
    }

    @Test
    void throttlingOneEmailDoesNotAffectAnotherAdmin() {
        String lockedEmail = fixtures.uniqueEmail();
        String otherEmail = fixtures.uniqueEmail();
        fixtures.saveUser(lockedEmail, UserRole.ADMIN, true);
        fixtures.saveUser(otherEmail, UserRole.ADMIN, true);
        failLogins(lockedEmail, MAX_FAILED_ATTEMPTS);

        assertThat(fixtures.login(otherEmail, ADMIN_PASSWORD).status()).isEqualTo(200);
    }

    @Test
    void concurrentFailedLoginsNeverGetMoreThanTheAllowedNumberOfPasswordChecks() throws Exception {
        String email = "concurrent-" + UUID.randomUUID() + "@example.test";
        CountDownLatch startGate = new CountDownLatch(1);
        List<CartApiTestResponse> responses;
        try (ExecutorService executor = Executors.newFixedThreadPool(CONCURRENT_ATTEMPTS)) {
            List<CompletableFuture<CartApiTestResponse>> attempts = IntStream.range(0, CONCURRENT_ATTEMPTS)
                    .mapToObj(attempt -> CompletableFuture.supplyAsync(() -> {
                        try {
                            startGate.await();
                        } catch (InterruptedException exception) {
                            Thread.currentThread().interrupt();
                            throw new IllegalStateException(exception);
                        }
                        return fixtures.login(email, WRONG_PASSWORD);
                    }, executor))
                    .toList();
            startGate.countDown();
            responses = attempts.stream().map(CompletableFuture::join).toList();
        }

        List<Integer> statuses = responses.stream().map(CartApiTestResponse::status).toList();
        assertThat(statuses).isSubsetOf(401, 429);
        assertThat(statuses.stream().filter(status -> status == 401).count())
                .as("password checks allowed for one email under concurrent attempts, statuses %s", statuses)
                .isLessThanOrEqualTo(MAX_FAILED_ATTEMPTS);
    }

    @Test
    void emailAtTheMaximumLengthIsAcceptedForACredentialCheck() {
        String email = emailOfLength(254);

        assertThat(email).hasSize(254);
        assertProblem(fixtures.login(email, ADMIN_PASSWORD), 401, "INVALID_CREDENTIALS");
    }

    @Test
    void emailOneCharacterOverTheMaximumIsAValidationError() {
        String email = emailOfLength(255);

        CartApiTestResponse response = fixtures.login(email, ADMIN_PASSWORD);

        assertThat(email).hasSize(255);
        assertProblem(response, 400, "VALIDATION_ERROR");
        assertThat(response.<List<String>>read("$.errors[*].field")).containsExactly("email");
        assertThat(response.body()).doesNotContain(email);
    }

    @Test
    void passwordAtTheMaximumLengthIsAcceptedForACredentialCheck() {
        assertProblem(fixtures.login(fixtures.uniqueEmail(), "p".repeat(128)), 401, "INVALID_CREDENTIALS");
    }

    @Test
    void oversizedPasswordIsRejectedWithoutEchoingIt() {
        String password = "secret-" + "p".repeat(122);

        CartApiTestResponse response = fixtures.login(fixtures.uniqueEmail(), password);

        assertThat(password).hasSize(129);
        assertProblem(response, 400, "VALIDATION_ERROR");
        assertThat(response.body()).doesNotContain(password);
    }

    @Test
    void emptyJsonObjectReportsBothMissingFields() {
        CartApiTestResponse response = fixtures.send("POST", LOGIN_PATH, JSON, "{}");

        assertProblem(response, 400, "VALIDATION_ERROR");
        assertThat(response.<List<String>>read("$.errors[*].field")).containsExactlyInAnyOrder("email", "password");
    }

    @Test
    void malformedOrNonObjectBodiesAreValidationErrorsNot500() {
        for (String body : List.of("{", "null", "[]", "\"admin@example.test\"", "{\"email\":[],\"password\":{}}",
                "{\"email\":\"admin@example.test\",\"password\":\"x\"} trailing")) {
            CartApiTestResponse response = fixtures.send("POST", LOGIN_PATH, JSON, body);
            assertThat(response.status()).as(body).isEqualTo(400);
            assertThat(response.header("Content-Type")).as(body).startsWith(PROBLEM_JSON);
            assertThat(response.<String>read("$.code")).as(body).isEqualTo("VALIDATION_ERROR");
        }
    }

    @Test
    void missingBodyWithoutAContentTypeIsAProblemNot500() {
        CartApiTestResponse response = fixtures.send("POST", LOGIN_PATH, null, null);

        assertThat(response.status()).isIn(400, 415);
        assertThat(response.header("Content-Type")).startsWith(PROBLEM_JSON);
    }

    @Test
    void unsupportedContentTypesGet415Problems() {
        for (String contentType : List.of("text/plain", "application/x-www-form-urlencoded", "application/xml")) {
            CartApiTestResponse response = fixtures.send("POST", LOGIN_PATH, contentType,
                    loginBody("admin@example.test", ADMIN_PASSWORD));
            assertThat(response.status()).as(contentType).isEqualTo(415);
            assertThat(response.header("Content-Type")).as(contentType).startsWith(PROBLEM_JSON);
            assertThat(response.<String>read("$.code")).as(contentType).isEqualTo("UNSUPPORTED_MEDIA_TYPE");
            assertThat(response.body()).as(contentType).doesNotContain(ADMIN_PASSWORD);
        }
    }

    @Test
    void loginEndpointRejectsOtherMethodsWith405Problems() {
        for (String method : List.of("GET", "PUT", "PATCH", "DELETE")) {
            CartApiTestResponse response = fixtures.send(method, LOGIN_PATH, null, null);
            assertThat(response.status()).as(method).isEqualTo(405);
            assertThat(response.header("Content-Type")).as(method).startsWith(PROBLEM_JSON);
            assertThat(response.<String>read("$.code")).as(method).isEqualTo("METHOD_NOT_ALLOWED");
        }
    }
}
