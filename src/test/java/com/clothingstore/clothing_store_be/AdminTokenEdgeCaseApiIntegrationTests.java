package com.clothingstore.clothing_store_be;

import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.ADMIN_PASSWORD;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.ADMIN_ROLE;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.AUTHORIZATION;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.BEARER;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.CUSTOMER_ROLE;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.ME_PATH;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.PROBLEM_JSON;
import static com.clothingstore.clothing_store_be.AdminApiTestFixtures.nowInSeconds;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AdminTokenEdgeCaseApiIntegrationTests {

    private static final Duration DECODER_CLOCK_SKEW = Duration.ofSeconds(60);
    private static final List<String> PUBLIC_PATH_PREFIXES = List.of("/api/v1/categories", "/api/v1/products",
            "/api/v1/promotions", "/api/v1/cart", "/api/v1/auth/admin/login", "/api/v1/auth/customer/register",
            "/api/v1/auth/customer/login", "/api/v1/checkout", "/api/v1/orders",
            "/api/v1/payments", "/v3/api-docs", "/swagger-ui", "/error");
    private static final Set<String> GUEST_CHECKOUT_WRITES = Set.of("/api/v1/checkout/quote",
            "/api/v1/checkout/payments", "/api/v1/payments/webhooks",
            "/api/v1/payments/mock/{providerPaymentId}/complete");
    private static final Set<String> NON_ADMIN_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE", "OPTIONS", "TRACE");

    @LocalServerPort
    private int port;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping requestMappingHandlerMapping;

    private AdminApiTestFixtures fixtures;

    @BeforeEach
    void createFixtures() {
        fixtures = new AdminApiTestFixtures(port, userRepository, jwtEncoder);
    }

    private User activeAdmin() {
        return fixtures.saveUser(fixtures.uniqueEmail(), UserRole.ADMIN, true);
    }

    private static void assertProblem(CartApiTestResponse response, int status, String code) {
        assertThat(response.status()).isEqualTo(status);
        assertThat(response.header("Content-Type")).startsWith(PROBLEM_JSON);
        assertThat(response.<String>read("$.code")).isEqualTo(code);
    }

    @Test
    void tokenAboutToExpireStillOpensTheAdminProfile() {
        User admin = activeAdmin();

        CartApiTestResponse response = fixtures.getMeWithToken(
                fixtures.tokenExpiringAt(admin.id(), List.of(ADMIN_ROLE), nowInSeconds().plusSeconds(5)));

        assertThat(response.status()).isEqualTo(200);
    }

    @Test
    void tokenExpiredWithinTheDecoderClockSkewIsStillAccepted() {
        User admin = activeAdmin();
        Instant justExpired = nowInSeconds().minus(DECODER_CLOCK_SKEW.dividedBy(2));

        CartApiTestResponse response = fixtures.getMeWithToken(
                fixtures.encode(fixtures.claims(admin.id(), List.of(ADMIN_ROLE))
                        .issuedAt(justExpired.minus(Duration.ofHours(2))).expiresAt(justExpired).build()));

        assertThat(response.status()).isEqualTo(200);
    }

    @Test
    void tokenExpiredBeyondTheDecoderClockSkewGets401() {
        User admin = activeAdmin();
        Instant expired = nowInSeconds().minus(DECODER_CLOCK_SKEW).minusSeconds(30);

        CartApiTestResponse response = fixtures.getMeWithToken(
                fixtures.encode(fixtures.claims(admin.id(), List.of(ADMIN_ROLE))
                        .issuedAt(expired.minus(Duration.ofHours(2))).expiresAt(expired).build()));

        assertProblem(response, 401, "AUTHENTICATION_REQUIRED");
        assertThat(response.header("WWW-Authenticate")).isEqualTo("Bearer");
    }

    @Test
    void tokenNotYetValidBeyondTheClockSkewGets401() {
        User admin = activeAdmin();
        Instant notBefore = nowInSeconds().plus(DECODER_CLOCK_SKEW).plusSeconds(60);

        CartApiTestResponse response = fixtures.getMeWithToken(fixtures.encode(fixtures.claims(admin.id(), List.of(ADMIN_ROLE))
                .notBefore(notBefore).expiresAt(notBefore.plus(Duration.ofHours(1))).build()));

        assertProblem(response, 401, "AUTHENTICATION_REQUIRED");
    }

    @Test
    void tokenWithoutAnExpiryClaimGets401() {
        User admin = activeAdmin();

        CartApiTestResponse response = fixtures.getMeWithToken(
                fixtures.encode(fixtures.claims(admin.id(), List.of(ADMIN_ROLE)).build()));

        assertProblem(response, 401, "AUTHENTICATION_REQUIRED");
    }

    @Test
    void tokenWithoutASubjectGets401NotA500() {
        CartApiTestResponse response = fixtures.getMeWithToken(fixtures.encode(JwtClaimsSet.builder()
                .issuer(AdminApiTestFixtures.ISSUER).issuedAt(nowInSeconds()).expiresAt(nowInSeconds().plusSeconds(600))
                .claim("roles", List.of(ADMIN_ROLE)).build()));

        assertProblem(response, 401, "AUTHENTICATION_REQUIRED");
    }

    @Test
    void rolesClaimNeverGrantsAdminAccessBecauseTheRoleComesFromTheDatabase() {
        User admin = activeAdmin();
        User customer = fixtures.saveUser(fixtures.uniqueEmail(), UserRole.CUSTOMER, true);

        for (List<String> roles : List.of(List.of(ADMIN_ROLE), List.of("admin"), List.of("ROLE_ADMIN"), List.of("Admin"))) {
            assertProblem(fixtures.getMeWithToken(fixtures.validToken(customer.id(), roles)), 401,
                    "AUTHENTICATION_REQUIRED");
        }
        for (List<String> roles : List.of(List.of(CUSTOMER_ROLE), List.of("admin"), List.<String>of())) {
            assertThat(fixtures.getMeWithToken(fixtures.validToken(admin.id(), roles)).status()).as("%s", roles)
                    .isEqualTo(200);
        }
    }

    @Test
    void tokenOfAnAdminDemotedToCustomerGets401() {
        User admin = activeAdmin();
        String token = fixtures.validToken(admin.id(), List.of(ADMIN_ROLE));
        userRepository.save(new User(admin.id(), admin.email(), null, null, admin.passwordHash(), UserRole.CUSTOMER, true,
                admin.createdAt(), Instant.now()));

        assertProblem(fixtures.getMeWithToken(token), 401, "AUTHENTICATION_REQUIRED");
    }

    @Test
    void tokenIssuedByLoginExpiresAtTheAdvertisedInstant() {
        User admin = activeAdmin();

        CartApiTestResponse login = fixtures.login(admin.email(), ADMIN_PASSWORD);

        Instant advertised = Instant.parse(login.read("$.expiresAt"));
        assertThat(advertised).isAfter(Instant.now());
        assertThat(fixtures.getMeWithToken(login.read("$.accessToken")).status()).isEqualTo(200);
    }

    @Test
    void headAndNonGetMethodsOnTheAdminProfileWithoutATokenNeverSucceed() {
        for (String method : List.of("HEAD", "OPTIONS", "POST", "PUT", "PATCH", "DELETE")) {
            CartApiTestResponse response = fixtures.send(method, ME_PATH, null, null);
            assertThat(response.status()).as(method).isIn(401, 405);
            assertThat(response.body()).as(method).doesNotContain("\"role\"");
        }
    }

    @Test
    void nonGetMethodsOnTheAdminProfileWithACustomerTokenNeverSucceed() {
        User customer = fixtures.saveUser(fixtures.uniqueEmail(), UserRole.CUSTOMER, true);
        String token = fixtures.validToken(customer.id(), List.of(CUSTOMER_ROLE));

        for (String method : List.of("HEAD", "OPTIONS", "POST", "PUT", "PATCH", "DELETE")) {
            CartApiTestResponse response = fixtures.send(method, ME_PATH, null, null, AUTHORIZATION, BEARER + token);
            assertThat(response.status()).as(method).isEqualTo(401);
            assertThat(response.body()).as(method).doesNotContain("\"role\"");
        }
    }

    @Test
    void unsupportedMethodsWithAnAdminTokenGet405ProblemsNot500() {
        User admin = activeAdmin();
        String token = fixtures.validToken(admin.id(), List.of(ADMIN_ROLE));

        for (String method : List.of("POST", "PUT", "PATCH", "DELETE")) {
            CartApiTestResponse response = fixtures.send(method, ME_PATH, null, null, AUTHORIZATION, BEARER + token);
            assertThat(response.status()).as(method).isEqualTo(405);
            assertThat(response.header("Content-Type")).as(method).startsWith(PROBLEM_JSON);
            assertThat(response.<String>read("$.code")).as(method).isEqualTo("METHOD_NOT_ALLOWED");
        }
    }

    @Test
    void headWithAnAdminTokenReturnsNoBody() {
        User admin = activeAdmin();

        CartApiTestResponse response = fixtures.send("HEAD", ME_PATH, null, null, AUTHORIZATION,
                BEARER + fixtures.validToken(admin.id(), List.of(ADMIN_ROLE)));

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.body()).isEmpty();
    }

    @Test
    void unknownAdminPathsRequireAuthenticationBeforeRevealingWhetherTheyExist() {
        assertProblem(fixtures.send("GET", "/api/v1/admin/does-not-exist", null, null), 401, "AUTHENTICATION_REQUIRED");
        assertProblem(fixtures.send("DELETE", "/api/v1/admin/products/123", null, null), 401, "AUTHENTICATION_REQUIRED");
    }

    @Test
    void everyAdminHandlerMethodRequiresTheAdminRole() {
        Map<RequestMappingInfo, HandlerMethod> handlerMethods = requestMappingHandlerMapping.getHandlerMethods();

        List<HandlerMethod> adminHandlers = handlerMethods.entrySet().stream()
                .filter(entry -> entry.getKey().getPatternValues().stream()
                        .anyMatch(pattern -> pattern.startsWith(SecurityConstants.ADMIN_PATH)))
                .map(Map.Entry::getValue)
                .toList();

        assertThat(adminHandlers).isNotEmpty();
        assertThat(adminHandlers).allSatisfy(handler -> assertThat(preAuthorizeOf(handler))
                .as("@PreAuthorize on %s", handler.getShortLogMessage())
                .contains(SecurityConstants.HAS_ROLE_ADMIN));
    }

    @Test
    void everyEndpointWithoutPreAuthorizeIsAKnownPublicStorefrontOrGuestCartEndpoint() {
        Map<RequestMappingInfo, HandlerMethod> handlerMethods = requestMappingHandlerMapping.getHandlerMethods();

        assertThat(handlerMethods).allSatisfy((mapping, handler) -> {
            if (preAuthorizeOf(handler).isEmpty()) {
                assertThat(mapping.getPatternValues())
                        .as("unprotected endpoint %s", mapping)
                        .allSatisfy(pattern -> assertThat(PUBLIC_PATH_PREFIXES).anySatisfy(
                                prefix -> assertThat(pattern).startsWith(prefix)));
            }
        });
    }

    @Test
    void publicLoginIsTheOnlyUnprotectedWriteOutsideTheGuestCart() {
        Map<RequestMappingInfo, HandlerMethod> handlerMethods = requestMappingHandlerMapping.getHandlerMethods();

        assertThat(handlerMethods).allSatisfy((mapping, handler) -> {
            boolean writes = mapping.getMethodsCondition().getMethods().stream()
                    .anyMatch(method -> NON_ADMIN_METHODS.contains(method.name()));
            if (writes && preAuthorizeOf(handler).isEmpty()) {
                assertThat(mapping.getPatternValues()).as("unprotected write %s", mapping)
                        .allSatisfy(pattern -> assertThat(pattern).satisfiesAnyOf(
                                value -> assertThat(value).startsWith("/api/v1/cart"),
                                value -> assertThat(value).isIn("/api/v1/auth/admin/login",
                                        "/api/v1/auth/customer/register", "/api/v1/auth/customer/login"),
                                value -> {
                                    assertThat(GUEST_CHECKOUT_WRITES).contains(value);
                                    assertThat(mapping.getMethodsCondition().getMethods())
                                            .extracting(Enum::name).containsOnly("POST");
                                }));
            }
        });
    }

    private static Optional<String> preAuthorizeOf(HandlerMethod handler) {
        return Optional.ofNullable(AnnotatedElementUtils.findMergedAnnotation(handler.getMethod(), PreAuthorize.class))
                .or(() -> Optional.ofNullable(
                        AnnotatedElementUtils.findMergedAnnotation(handler.getBeanType(), PreAuthorize.class)))
                .map(PreAuthorize::value);
    }
}
