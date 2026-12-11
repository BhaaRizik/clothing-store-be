package com.clothingstore.clothing_store_be;

import com.clothingstore.clothing_store_be.config.JwtConfig;
import com.clothingstore.clothing_store_be.config.JwtProperties;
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

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.ADMIN_PASSWORD;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.ADMIN_ROLE;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.AUTHORIZATION;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.BEARER;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.ISSUER;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.ME_PATH;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.nowInSeconds;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.PROBLEM_JSON;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AdminAccessRevocationApiIntegrationTests {

    private static final String UNKNOWN_ADMIN_PATH = "/api/v1/admin/does-not-exist";
    private static final String REVOCATION_LOG = "Admin access token rejected";
    private static final Duration DECODER_CLOCK_SKEW = Duration.ofSeconds(60);
    private static final List<String> ADMIN_MATCHED_PATH_VARIANTS = List.of(ME_PATH, "/api/v1/admin", "/api/v1/admin/",
            "/api/v1/admin/me/", "/api/v1/admin/%6De");
    private static final List<String> OTHER_ADMIN_PATH_VARIANTS = List.of("/api/v1/admin//me", "/api/v1/ADMIN/me",
            "/api/v1/Admin/me", "/api/v1/admin/%2E/me", "/api/v1/admin/%2E%2E/admin/me", "/api/v1/%2E%2E/v1/admin/me",
            "/api/v1/admin%2Fme", "/api/v1/admin/me%0A", "/api/v1/admin/me;x=1", "//api/v1/admin/me");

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

    private User activeAdmin() {
        return fixtures.saveUser(fixtures.uniqueEmail(), UserRole.ADMIN, true);
    }

    private String loginToken(User admin) {
        CartApiTestResponse login = fixtures.login(admin.email(), ADMIN_PASSWORD);
        assertThat(login.status()).isEqualTo(200);
        return login.read("$.accessToken");
    }

    private User saveWith(User user, UserRole role, boolean active) {
        return userRepository.save(new User(user.id(), user.email(), null, null, user.passwordHash(), role, active, user.createdAt(),
                Instant.now()));
    }

    private CartApiTestResponse getWithToken(String path, String token) {
        return fixtures.send("GET", path, null, null, AUTHORIZATION, BEARER + token);
    }

    private static void assertAuthenticationRequired(CartApiTestResponse response) {
        assertThat(response.status()).isEqualTo(401);
        assertThat(response.header("Content-Type")).startsWith(PROBLEM_JSON);
        assertThat(response.<String>read("$.code")).isEqualTo("AUTHENTICATION_REQUIRED");
        assertThat(response.<Integer>read("$.status")).isEqualTo(401);
        assertThat(response.header("WWW-Authenticate")).isEqualTo("Bearer");
        assertThat(response.body()).doesNotContain("\"role\"");
    }

    @Test
    void activeAdminTokenStillOpensTheAdminProfile() {
        User admin = activeAdmin();

        CartApiTestResponse response = fixtures.getMeWithToken(loginToken(admin));

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.<String>read("$.id")).isEqualTo(admin.id());
        assertThat(response.<String>read("$.role")).isEqualTo(ADMIN_ROLE);
    }

    @Test
    void tokenOfAnAdminDeactivatedAfterLoginGets401() {
        User admin = activeAdmin();
        String token = loginToken(admin);
        assertThat(fixtures.getMeWithToken(token).status()).isEqualTo(200);

        saveWith(admin, UserRole.ADMIN, false);

        assertAuthenticationRequired(fixtures.getMeWithToken(token));
    }

    @Test
    void tokenOfAnAdminDemotedAfterLoginGets401() {
        User admin = activeAdmin();
        String token = loginToken(admin);
        assertThat(fixtures.getMeWithToken(token).status()).isEqualTo(200);

        saveWith(admin, UserRole.CUSTOMER, true);

        assertAuthenticationRequired(fixtures.getMeWithToken(token));
    }

    @Test
    void tokenOfAnAdminDeletedAfterLoginGets401() {
        User admin = activeAdmin();
        String token = loginToken(admin);
        assertThat(fixtures.getMeWithToken(token).status()).isEqualTo(200);

        userRepository.deleteById(admin.id());

        assertAuthenticationRequired(fixtures.getMeWithToken(token));
    }

    @Test
    void adminRolesClaimForAUserWhoIsNotAnAdminInTheDatabaseGets401() {
        User customer = fixtures.saveUser(fixtures.uniqueEmail(), UserRole.CUSTOMER, true);
        User inactiveAdmin = fixtures.saveUser(fixtures.uniqueEmail(), UserRole.ADMIN, false);

        assertAuthenticationRequired(fixtures.getMeWithToken(fixtures.validToken(customer.id(), List.of(ADMIN_ROLE))));
        assertAuthenticationRequired(fixtures.getMeWithToken(fixtures.validToken(inactiveAdmin.id(), List.of(ADMIN_ROLE))));
        assertAuthenticationRequired(fixtures.getMeWithToken(fixtures.validToken("not-a-user-id", List.of(ADMIN_ROLE))));
    }

    @Test
    void revocationIsEnforcedCentrallyOnEveryAdminPathNotOnlyTheProfile() {
        User admin = activeAdmin();
        String token = loginToken(admin);
        CartApiTestResponse beforeRevocation = getWithToken(UNKNOWN_ADMIN_PATH, token);
        assertThat(beforeRevocation.status()).isEqualTo(404);

        saveWith(admin, UserRole.ADMIN, false);

        assertAuthenticationRequired(getWithToken(UNKNOWN_ADMIN_PATH, token));
        assertAuthenticationRequired(fixtures.send("DELETE", "/api/v1/admin/products/123", null, null,
                AUTHORIZATION, BEARER + token));
    }

    @Test
    void reactivatedAdminTokenWorksAgainBecauseNothingIsCached() {
        User admin = activeAdmin();
        String token = loginToken(admin);
        saveWith(admin, UserRole.ADMIN, false);
        assertAuthenticationRequired(fixtures.getMeWithToken(token));

        saveWith(admin, UserRole.ADMIN, true);

        assertThat(fixtures.getMeWithToken(token).status()).isEqualTo(200);
    }

    @Test
    void tokenSignedWithAnotherSecretGets401EvenForAnActiveAdmin() {
        User admin = activeAdmin();
        JwtEncoder rotatedSecretEncoder = new JwtConfig(new JwtProperties("a-rotated-jwt-secret-of-at-least-32-bytes",
                ISSUER, Duration.ofHours(1), Duration.ofHours(24), Duration.ofSeconds(60))).jwtEncoder();
        AdminApiTestFixtures rotatedSecretFixtures = new AdminApiTestFixtures(port, userRepository, rotatedSecretEncoder);

        assertAuthenticationRequired(fixtures.getMeWithToken(rotatedSecretFixtures.validToken(admin.id(),
                List.of(ADMIN_ROLE))));
    }

    @Test
    void revokedAdminTokenIsIgnoredOnPublicEndpoints() {
        User admin = activeAdmin();
        String token = loginToken(admin);
        saveWith(admin, UserRole.ADMIN, false);

        assertThat(getWithToken("/api/v1/categories", token).status()).isEqualTo(200);
        assertThat(getWithToken("/api/v1/products", token).status()).isEqualTo(200);
    }

    @Test
    void revocationIsLoggedWithTheUserIdOnly(CapturedOutput output) {
        User admin = activeAdmin();
        String token = loginToken(admin);
        saveWith(admin, UserRole.ADMIN, false);

        assertAuthenticationRequired(fixtures.getMeWithToken(token));

        assertThat(output.getAll()).contains(REVOCATION_LOG).contains(admin.id())
                .doesNotContain(admin.email()).doesNotContain(token).doesNotContain(token.split("\\.")[2])
                .doesNotContain(admin.passwordHash());
    }

    @Test
    void revokedTokenGets401OnEveryPathVariantThatMatchesTheAdminArea() {
        User admin = activeAdmin();
        String token = loginToken(admin);
        saveWith(admin, UserRole.ADMIN, false);

        for (String path : ADMIN_MATCHED_PATH_VARIANTS) {
            for (String method : List.of("GET", "POST", "DELETE")) {
                CartApiTestResponse response = fixtures.send(method, path, null, null, AUTHORIZATION, BEARER + token);
                assertThat(response.status()).as("%s %s", method, path).isEqualTo(401);
                assertThat(response.<String>read("$.code")).as("%s %s", method, path)
                        .isEqualTo("AUTHENTICATION_REQUIRED");
            }
        }
    }

    @Test
    void revokedTokenNeverOpensTheAdminProfileThroughEncodedCaseOrSlashVariants() {
        User admin = activeAdmin();
        String token = loginToken(admin);
        saveWith(admin, UserRole.ADMIN, false);

        for (String path : OTHER_ADMIN_PATH_VARIANTS) {
            CartApiTestResponse response = getWithToken(path, token);
            assertThat(response.status()).as(path).isBetween(400, 499);
            assertThat(response.body()).as(path).doesNotContain("\"role\"").doesNotContain(admin.email())
                    .doesNotContain(admin.id());
        }
    }

    @Test
    void revokedTokenGets401ForHeadAndOptionsWithoutRevealingAnything() {
        User admin = activeAdmin();
        String token = loginToken(admin);
        assertThat(fixtures.send("HEAD", ME_PATH, null, null, AUTHORIZATION, BEARER + token).status()).isEqualTo(200);
        saveWith(admin, UserRole.ADMIN, false);

        CartApiTestResponse head = fixtures.send("HEAD", ME_PATH, null, null, AUTHORIZATION, BEARER + token);
        CartApiTestResponse options = fixtures.send("OPTIONS", ME_PATH, null, null, AUTHORIZATION, BEARER + token);

        assertThat(head.status()).isEqualTo(401);
        assertThat(head.body()).isEmpty();
        assertThat(head.header("WWW-Authenticate")).isEqualTo("Bearer");
        assertAuthenticationRequired(options);
        assertThat(options.header("Allow")).isNull();
    }

    @Test
    void tokenStillInsideTheClockSkewIsRejectedOnceTheAdminIsDeactivated() {
        User admin = activeAdmin();
        Instant justExpired = nowInSeconds().minus(DECODER_CLOCK_SKEW.dividedBy(2));
        String token = fixtures.encode(fixtures.claims(admin.id(), List.of(ADMIN_ROLE))
                .issuedAt(justExpired.minus(Duration.ofHours(2))).expiresAt(justExpired).build());
        assertThat(fixtures.getMeWithToken(token).status()).isEqualTo(200);

        saveWith(admin, UserRole.ADMIN, false);

        assertAuthenticationRequired(fixtures.getMeWithToken(token));
    }

    @Test
    void expiredTokenOfAnActiveAdminStays401SoTheDatabaseCheckNeverRevivesIt() {
        User admin = activeAdmin();
        Instant expired = nowInSeconds().minus(DECODER_CLOCK_SKEW).minusSeconds(30);

        assertAuthenticationRequired(fixtures.getMeWithToken(fixtures.encode(fixtures.claims(admin.id(),
                List.of(ADMIN_ROLE)).issuedAt(expired.minus(Duration.ofHours(1))).expiresAt(expired).build())));
    }

    @Test
    void adminPromotedBackFromCustomerRegainsAccessBecauseNothingIsCached() {
        User admin = activeAdmin();
        String token = loginToken(admin);
        saveWith(admin, UserRole.CUSTOMER, true);
        assertAuthenticationRequired(fixtures.getMeWithToken(token));

        saveWith(admin, UserRole.ADMIN, true);

        CartApiTestResponse response = fixtures.getMeWithToken(token);
        assertThat(response.status()).isEqualTo(200);
        assertThat(response.<String>read("$.role")).isEqualTo(ADMIN_ROLE);
    }

    @Test
    void subjectsThatAreNotAnExactAdminIdGet401NotA500() {
        User admin = activeAdmin();
        List<String> subjects = List.of("zzzzzzzzzzzzzzzzzzzzzzzz", admin.id() + "0", admin.id().substring(1),
                " " + admin.id() + " ", admin.email(), "{\"$ne\":null}", "{\"$gt\":\"\"}", ".*", "null",
                "\u0000" + admin.id());

        for (String subject : subjects) {
            CartApiTestResponse response = fixtures.getMeWithToken(fixtures.validToken(subject, List.of(ADMIN_ROLE)));
            assertThat(response.status()).as(subject).isEqualTo(401);
            assertThat(response.<String>read("$.code")).as(subject).isEqualTo("AUTHENTICATION_REQUIRED");
        }
    }

    @Test
    void nonStringSubjectClaimGets401NotA500() {
        User admin = activeAdmin();

        for (Object subject : List.<Object>of(42, List.of(admin.id()), Map.of("$ne", ""))) {
            String token = fixtures.encode(fixtures.claims(admin.id(), List.of(ADMIN_ROLE)).claim("sub", subject)
                    .expiresAt(nowInSeconds().plus(Duration.ofHours(1))).build());
            CartApiTestResponse response = fixtures.getMeWithToken(token);
            assertThat(response.status()).as("%s", subject).isEqualTo(401);
            assertThat(response.header("Content-Type")).as("%s", subject).startsWith(PROBLEM_JSON);
        }
    }
}
