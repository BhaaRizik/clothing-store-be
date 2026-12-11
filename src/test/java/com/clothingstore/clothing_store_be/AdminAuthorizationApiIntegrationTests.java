package com.clothingstore.clothing_store_be;

import com.clothingstore.clothing_store_be.config.JwtConfig;
import com.clothingstore.clothing_store_be.config.JwtProperties;
import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AdminAuthorizationApiIntegrationTests {

    private static final String LOGIN_PATH = "/api/v1/auth/admin/login";
    private static final String ME_PATH = "/api/v1/admin/me";
    private static final String PROBLEM_JSON = "application/problem+json";
    private static final String ALLOWED_ORIGIN = "http://localhost:5173";
    private static final String ADMIN_PASSWORD = "correct-admin-password";
    private static final String ISSUER = "clothing-store-be";
    private static final BCryptPasswordEncoder FAST_ENCODER = new BCryptPasswordEncoder(4);

    @LocalServerPort
    private int port;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

    private CartApiTestClient client;

    @BeforeEach
    void resetUsers() {
        mongoTemplate.getCollection("users").deleteMany(new Document());
        client = new CartApiTestClient(port);
    }

    private static String uniqueEmail() {
        return "admin-" + UUID.randomUUID() + "@example.test";
    }

    private User saveUser(String email, UserRole role, boolean active) {
        Instant now = Instant.now();
        return userRepository.save(new User(null, email, null, null, FAST_ENCODER.encode(ADMIN_PASSWORD), role, active, now, now));
    }

    private CartApiTestResponse login(String email, String password) {
        return client.sendWithHeaders("POST", LOGIN_PATH,
                "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
    }

    private CartApiTestResponse getMe(String... headers) {
        return client.sendWithHeaders("GET", ME_PATH, null, headers);
    }

    private String token(JwtEncoder encoder, String subject, List<String> roles, String issuer, Instant issuedAt,
            Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(issuer).subject(subject).issuedAt(issuedAt)
                .expiresAt(expiresAt).claim("email", "someone@example.test").claim("roles", roles).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).type("JWT").build(), claims))
                .getTokenValue();
    }

    private String validToken(String subject, List<String> roles) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        return token(jwtEncoder, subject, roles, ISSUER, now, now.plus(Duration.ofHours(1)));
    }

    private static void assertProblem(CartApiTestResponse response, int status, String code) {
        assertThat(response.status()).isEqualTo(status);
        assertThat(response.header("Content-Type")).startsWith(PROBLEM_JSON);
        assertThat(response.<String>read("$.code")).isEqualTo(code);
        assertThat(response.<Integer>read("$.status")).isEqualTo(status);
        assertThat(response.body()).doesNotContain("passwordHash").doesNotContain("$2");
    }

    @Test
    void adminLoginReturnsABearerTokenThatOpensTheAdminProfile() {
        String email = uniqueEmail();
        User admin = saveUser(email, UserRole.ADMIN, true);

        CartApiTestResponse loginResponse = login(email.toUpperCase(), ADMIN_PASSWORD);

        assertThat(loginResponse.status()).isEqualTo(200);
        assertThat(loginResponse.<String>read("$.tokenType")).isEqualTo("Bearer");
        String accessToken = loginResponse.read("$.accessToken");
        assertThat(accessToken.split("\\.")).hasSize(3);
        Instant expiresAt = Instant.parse(loginResponse.read("$.expiresAt"));
        assertThat(expiresAt).isBetween(Instant.now().plus(Duration.ofMinutes(119)), Instant.now().plus(Duration.ofMinutes(121)));
        assertThat(loginResponse.header("Cache-Control")).contains("no-store");
        assertThat(loginResponse.body()).doesNotContain("passwordHash").doesNotContain("$2");

        CartApiTestResponse meResponse = getMe("Authorization", "Bearer " + accessToken);

        assertThat(meResponse.status()).isEqualTo(200);
        assertThat(meResponse.<String>read("$.id")).isEqualTo(admin.id());
        assertThat(meResponse.<String>read("$.email")).isEqualTo(email);
        assertThat(meResponse.<String>read("$.role")).isEqualTo("ADMIN");
        assertThat(meResponse.body()).doesNotContain("passwordHash").doesNotContain("$2").doesNotContain("active");
        assertThat(meResponse.header("Cache-Control")).contains("no-store");
    }

    @Test
    void loginRejectsInvalidBodiesWithValidationErrors() {
        CartApiTestResponse blank = client.sendWithHeaders("POST", LOGIN_PATH, "{\"email\":\"\",\"password\":\"\"}");
        CartApiTestResponse malformedEmail = client.sendWithHeaders("POST", LOGIN_PATH,
                "{\"email\":\"not-an-email\",\"password\":\"x\"}");
        CartApiTestResponse tooLongPassword = client.sendWithHeaders("POST", LOGIN_PATH,
                "{\"email\":\"admin@example.test\",\"password\":\"" + "p".repeat(129) + "\"}");
        CartApiTestResponse missingBody = client.sendWithHeaders("POST", LOGIN_PATH, "");

        assertProblem(blank, 400, "VALIDATION_ERROR");
        assertThat(blank.<List<String>>read("$.errors[*].field")).contains("email", "password");
        assertProblem(malformedEmail, 400, "VALIDATION_ERROR");
        assertThat(malformedEmail.<List<String>>read("$.errors[*].field")).containsExactly("email");
        assertProblem(tooLongPassword, 400, "VALIDATION_ERROR");
        assertThat(tooLongPassword.<List<String>>read("$.errors[*].field")).containsExactly("password");
        assertProblem(missingBody, 400, "VALIDATION_ERROR");
    }

    @Test
    void everyCredentialFailureGetsTheSameGeneric401() {
        String wrongPasswordEmail = uniqueEmail();
        String inactiveEmail = uniqueEmail();
        String customerEmail = uniqueEmail();
        saveUser(wrongPasswordEmail, UserRole.ADMIN, true);
        saveUser(inactiveEmail, UserRole.ADMIN, false);
        saveUser(customerEmail, UserRole.CUSTOMER, true);

        List<CartApiTestResponse> responses = List.of(
                login(uniqueEmail(), ADMIN_PASSWORD),
                login(wrongPasswordEmail, "wrong-password"),
                login(inactiveEmail, ADMIN_PASSWORD),
                login(customerEmail, ADMIN_PASSWORD));

        responses.forEach(response -> assertProblem(response, 401, "INVALID_CREDENTIALS"));
        assertThat(responses).extracting(CartApiTestResponse::body).containsOnly(responses.getFirst().body());
        assertThat(responses.getFirst().<String>read("$.detail")).isEqualTo("The email or password is incorrect.");
    }

    @Test
    void repeatedFailuresAreThrottledWithRetryAfterEvenForTheCorrectPassword() {
        String email = uniqueEmail();
        saveUser(email, UserRole.ADMIN, true);
        for (int attempt = 0; attempt < 5; attempt++) {
            assertThat(login(email, "wrong-password").status()).isEqualTo(401);
        }

        CartApiTestResponse throttled = login(email, ADMIN_PASSWORD);

        assertProblem(throttled, 429, "TOO_MANY_LOGIN_ATTEMPTS");
        long retryAfter = Long.parseLong(throttled.header("Retry-After"));
        assertThat(retryAfter).isBetween(1L, Duration.ofMinutes(15).toSeconds());
        assertThat(throttled.<Integer>read("$.retryAfterSeconds").longValue()).isEqualTo(retryAfter);
    }

    @Test
    void adminProfileRequiresAToken() {
        CartApiTestResponse response = getMe();

        assertProblem(response, 401, "AUTHENTICATION_REQUIRED");
        assertThat(response.header("WWW-Authenticate")).isEqualTo("Bearer");
    }

    @Test
    void malformedExpiredTamperedAndForeignTokensGet401() {
        User admin = saveUser(uniqueEmail(), UserRole.ADMIN, true);
        String validToken = validToken(admin.id(), List.of("ADMIN"));
        Instant past = Instant.now().minus(Duration.ofHours(3)).truncatedTo(ChronoUnit.SECONDS);
        String expiredToken = token(jwtEncoder, admin.id(), List.of("ADMIN"), ISSUER, past, past.plus(Duration.ofHours(1)));
        String[] parts = validToken.split("\\.");
        String forgedPayload = Base64.getUrlEncoder().withoutPadding().encodeToString(
                ("{\"sub\":\"" + admin.id() + "\",\"roles\":[\"ADMIN\"],\"iss\":\"" + ISSUER + "\",\"exp\":"
                        + Instant.now().plus(Duration.ofDays(30)).getEpochSecond() + "}").getBytes(StandardCharsets.UTF_8));
        String tamperedToken = parts[0] + "." + forgedPayload + "." + parts[2];
        JwtEncoder foreignEncoder = new JwtConfig(new JwtProperties("a-completely-different-secret-of-32-bytes",
                ISSUER, Duration.ofHours(1), Duration.ofHours(24), Duration.ofSeconds(60))).jwtEncoder();
        String wrongKeyToken = validTokenFrom(foreignEncoder, admin.id());
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        String wrongIssuerToken = token(jwtEncoder, admin.id(), List.of("ADMIN"), "someone-else", now, now.plusSeconds(600));
        String unsignedToken = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"alg\":\"none\"}".getBytes(StandardCharsets.UTF_8)) + "." + forgedPayload + ".";

        for (String authorization : List.of("Bearer not-a-jwt", "Bearer ", "Bearer " + expiredToken,
                "Bearer " + tamperedToken, "Bearer " + wrongKeyToken, "Bearer " + wrongIssuerToken,
                "Bearer " + unsignedToken, "Basic YWRtaW46YWRtaW4=")) {
            CartApiTestResponse response = getMe("Authorization", authorization);
            assertProblem(response, 401, "AUTHENTICATION_REQUIRED");
            assertThat(response.body()).doesNotContain(admin.id());
        }
    }

    private String validTokenFrom(JwtEncoder encoder, String subject) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        return token(encoder, subject, List.of("ADMIN"), ISSUER, now, now.plusSeconds(600));
    }

    @Test
    void validTokenOfANonAdminUserGets401() {
        User customer = saveUser(uniqueEmail(), UserRole.CUSTOMER, true);

        CartApiTestResponse customerRole = getMe("Authorization", "Bearer " + validToken(customer.id(), List.of("CUSTOMER")));
        CartApiTestResponse noRoles = getMe("Authorization", "Bearer " + validToken(customer.id(), List.of()));

        assertProblem(customerRole, 401, "AUTHENTICATION_REQUIRED");
        assertThat(customerRole.header("WWW-Authenticate")).isEqualTo("Bearer");
        assertProblem(noRoles, 401, "AUTHENTICATION_REQUIRED");
    }

    @Test
    void tokenOfADeletedOrDeactivatedAdminGets401() {
        User deleted = saveUser(uniqueEmail(), UserRole.ADMIN, true);
        User deactivated = saveUser(uniqueEmail(), UserRole.ADMIN, true);
        String deletedToken = validToken(deleted.id(), List.of("ADMIN"));
        String deactivatedToken = validToken(deactivated.id(), List.of("ADMIN"));
        userRepository.deleteById(deleted.id());
        userRepository.save(new User(deactivated.id(), deactivated.email(), null, null, deactivated.passwordHash(), UserRole.ADMIN,
                false, deactivated.createdAt(), Instant.now()));

        CartApiTestResponse deletedResponse = getMe("Authorization", "Bearer " + deletedToken);
        CartApiTestResponse deactivatedResponse = getMe("Authorization", "Bearer " + deactivatedToken);

        assertProblem(deletedResponse, 401, "AUTHENTICATION_REQUIRED");
        assertThat(deletedResponse.header("WWW-Authenticate")).isEqualTo("Bearer");
        assertProblem(deactivatedResponse, 401, "AUTHENTICATION_REQUIRED");
    }

    @Test
    void adminPreflightAllowsTheAuthorizationHeaderForAConfiguredOrigin() {
        CartApiTestResponse response = client.sendWithHeaders("OPTIONS", ME_PATH, null, "Origin", ALLOWED_ORIGIN,
                "Access-Control-Request-Method", "GET", "Access-Control-Request-Headers", "authorization");

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.header("Access-Control-Allow-Origin")).isEqualTo(ALLOWED_ORIGIN);
        assertThat(response.header("Access-Control-Allow-Headers")).containsIgnoringCase("authorization");
        assertThat(response.header("Access-Control-Allow-Credentials")).isNull();
    }

    @Test
    void adminPreflightAllowsWriteMethods() {
        for (String method : List.of("POST", "PUT", "PATCH", "DELETE")) {
            CartApiTestResponse response = client.sendWithHeaders("OPTIONS", "/api/v1/admin/products", null,
                    "Origin", ALLOWED_ORIGIN, "Access-Control-Request-Method", method,
                    "Access-Control-Request-Headers", "authorization,content-type");
            assertThat(response.status()).as(method).isEqualTo(200);
            assertThat(response.header("Access-Control-Allow-Methods")).contains(method);
        }
    }

    @Test
    void adminPreflightRejectsUnknownOrigins() {
        CartApiTestResponse response = client.sendWithHeaders("OPTIONS", ME_PATH, null, "Origin", "https://evil.example",
                "Access-Control-Request-Method", "GET", "Access-Control-Request-Headers", "authorization");

        assertThat(response.status()).isEqualTo(403);
        assertThat(response.header("Access-Control-Allow-Origin")).isNull();
    }

    @Test
    void loginPreflightAllowsPostWithJsonBody() {
        CartApiTestResponse response = client.sendWithHeaders("OPTIONS", LOGIN_PATH, null, "Origin", ALLOWED_ORIGIN,
                "Access-Control-Request-Method", "POST", "Access-Control-Request-Headers", "content-type");

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.header("Access-Control-Allow-Methods")).contains("POST");
    }

    @Test
    void loginPreflightDoesNotAllowTheAuthorizationHeader() {
        CartApiTestResponse onlyAuthorization = client.sendWithHeaders("OPTIONS", LOGIN_PATH, null, "Origin",
                ALLOWED_ORIGIN, "Access-Control-Request-Method", "POST", "Access-Control-Request-Headers", "authorization");
        CartApiTestResponse withContentType = client.sendWithHeaders("OPTIONS", LOGIN_PATH, null, "Origin",
                ALLOWED_ORIGIN, "Access-Control-Request-Method", "POST",
                "Access-Control-Request-Headers", "content-type,authorization");

        assertThat(onlyAuthorization.status()).isEqualTo(403);
        assertThat(withContentType.header("Access-Control-Allow-Headers")).isEqualToIgnoringCase("content-type");
    }

    @Test
    void publicCatalogAndCartEndpointsWorkAnonymouslyAndIgnoreGarbageAuthorization() {
        for (String[] authorization : List.of(new String[0], new String[]{"Authorization", "Bearer garbage.token.value"},
                new String[]{"Authorization", "Basic Zm9vOmJhcg=="})) {
            assertThat(client.sendWithHeaders("GET", "/api/v1/categories", null, authorization).status()).isEqualTo(200);
            assertThat(client.sendWithHeaders("GET", "/api/v1/products", null, authorization).status()).isEqualTo(200);
            assertThat(client.sendWithHeaders("GET", "/api/v1/promotions", null, authorization).status()).isEqualTo(200);
            CartApiTestResponse created = client.sendWithHeaders("POST", "/api/v1/cart", null, authorization);
            assertThat(created.status()).isEqualTo(201);
            String cartId = created.read("$.id");
            String[] cartHeaders = authorization.length == 0
                    ? new String[]{"X-Cart-Id", cartId}
                    : new String[]{"X-Cart-Id", cartId, authorization[0], authorization[1]};
            assertThat(client.sendWithHeaders("GET", "/api/v1/cart", null, cartHeaders).status()).isEqualTo(200);
        }
    }

    @Test
    void encodedPathVariantsNeverReachTheAdminEndpointWithoutAToken() {
        for (String path : List.of("/api/v1/admin/%2E/me", "/api/v1/admin/%2E%2E/admin/me", "/api/v1/%2E%2E/v1/admin/me",
                "/api/v1/products/%2E%2E/%2E%2E/admin/me", "/api/v1/ADMIN/me", "/api/v1/admin/me/", "/api/v1/admin//me",
                "/api/v1/admin/me%0A", "/api/v1/admin/me;x=1", "/api/v1/admin%2Fme")) {
            CartApiTestResponse response = client.sendWithHeaders("GET", path, null);
            assertThat(response.status()).as(path).isBetween(400, 499);
            assertThat(response.body()).as(path).doesNotContain("\"role\"");
        }
    }

    @Test
    void publicCatalogResponsesKeepTheirCachingHeadersUnchanged() {
        CartApiTestResponse categories = client.sendWithHeaders("GET", "/api/v1/categories", null);

        assertThat(categories.header("Cache-Control")).isNull();
    }

    @Test
    void openApiDocumentDeclaresTheBearerSchemeOnAdminEndpointsOnly() {
        CartApiTestResponse response = client.sendWithHeaders("GET", "/v3/api-docs", null);

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.<String>read("$.components.securitySchemes.bearerAuth.scheme")).isEqualTo("bearer");
        assertThat(response.<String>read("$.components.securitySchemes.bearerAuth.bearerFormat")).isEqualTo("JWT");
        assertThat(response.<List<Object>>read("$.paths['/api/v1/admin/me'].get.security[*].bearerAuth")).hasSize(1);
        assertThat(response.<Object>read("$.paths['/api/v1/auth/admin/login'].post")).isNotNull();
        assertThat(response.body()).contains("/api/v1/auth/admin/login");
    }

    @Test
    void usersCollectionHasAUniqueEmailIndex() {
        assertThat(mongoTemplate.indexOps(User.class).getIndexInfo())
                .anySatisfy(index -> {
                    assertThat(index.getName()).isEqualTo("uk_users_email");
                    assertThat(index.isUnique()).isTrue();
                });
    }
}
