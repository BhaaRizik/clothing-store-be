package com.clothingstore.clothing_store_be;

import com.clothingstore.clothing_store_be.model.order.Order;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import com.clothingstore.clothing_store_be.model.order.OrderItem;
import com.clothingstore.clothing_store_be.model.order.OrderPaymentStatus;
import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.order.OrderRepository;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static com.clothingstore.clothing_store_be.LocalizedTestDocuments.color;
import static com.clothingstore.clothing_store_be.LocalizedTestDocuments.localized;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.cors.allowed-origins=" + CustomerAccountApiIntegrationTests.ALLOWED_ORIGIN,
        "app.payment.provider=mock",
        "app.payment.mock.webhook-secret=integration-test-webhook-secret-for-customer-accounts",
        "app.checkout.fulfillment.delivery.fee=30.00"})
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class CustomerAccountApiIntegrationTests {

    static final String ALLOWED_ORIGIN = "https://shop.example.test";

    private static final String REGISTER_PATH = "/api/v1/auth/customer/register";
    private static final String LOGIN_PATH = "/api/v1/auth/customer/login";
    private static final String ME_PATH = "/api/v1/account/me";
    private static final String ORDERS_PATH = "/api/v1/account/orders";
    private static final String PASSWORD = "correct-customer-password";
    private static final String AUTHORIZATION = "Authorization";
    private static final String BEARER = "Bearer ";
    private static final Date CREATED = Date.from(Instant.parse("2026-01-10T00:00:00Z"));
    private static final ObjectId CATEGORY = new ObjectId("680000000000000000000a01");
    private static final ObjectId SHIRT = new ObjectId("680000000000000000000b01");
    private static final ObjectId SHIRT_BLUE_M = new ObjectId("680000000000000000000c01");

    @LocalServerPort
    private int port;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

    @BeforeEach
    void seed() {
        for (String collection : List.of("users", "carts", "categories", "products", "product_variants",
                "checkout_payments", "orders", "mock_provider_payments")) {
            mongoTemplate.getCollection(collection).deleteMany(new Document());
        }
        mongoTemplate.getCollection("categories").insertOne(new Document("_id", CATEGORY).append("slug", "men")
                .append("name", localized("Men", "גברים", "رجال")).append("displayOrder", 1).append("active", true)
                .append("createdAt", CREATED).append("updatedAt", CREATED));
        mongoTemplate.getCollection("products").insertOne(new Document("_id", SHIRT).append("slug", "oxford-shirt")
                .append("name", localized("Oxford Shirt", "חולצת אוקספורד", "قميص أكسفورد"))
                .append("description", localized("Shirt", "חולצה", "قميص")).append("categoryId", CATEGORY)
                .append("basePrice", Decimal128.parse("50.00")).append("salePrice", Decimal128.parse("40.00"))
                .append("images", List.of(new Document("url", "/img/blue.svg")
                        .append("alt", localized("Blue", "כחול", "أزرق")).append("color", "blue")))
                .append("active", true).append("featured", false)
                .append("createdAt", CREATED).append("updatedAt", CREATED));
        mongoTemplate.getCollection("product_variants").insertOne(new Document("_id", SHIRT_BLUE_M)
                .append("productId", SHIRT).append("sku", "SHIRT-BLU-M").append("size", "M")
                .append("color", color("blue", "Blue", "#0000FF")).append("stockQuantity", 50).append("active", true)
                .append("displayOrder", 1).append("createdAt", CREATED).append("updatedAt", CREATED));
    }

    private CartApiTestClient api() {
        return new CartApiTestClient(port);
    }

    private static String uniqueEmail() {
        return "customer-" + UUID.randomUUID() + "@example.test";
    }

    private CartApiTestResponse register(String fullName, String email, String password, String phone) {
        String phoneField = phone == null ? "" : ",\"phone\":\"" + phone + "\"";
        return api().sendWithHeaders("POST", REGISTER_PATH, "{\"fullName\":\"" + fullName + "\",\"email\":\"" + email
                + "\",\"password\":\"" + password + "\"" + phoneField + "}");
    }

    private String registerAndGetToken(String email) {
        CartApiTestResponse registration = register("Dana Levi", email, PASSWORD, null);
        assertThat(registration.status()).isEqualTo(201);
        return registration.read("$.accessToken");
    }

    private CartApiTestResponse login(String path, String email, String password) {
        return api().sendWithHeaders("POST", path, "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
    }

    private CartApiTestResponse getWithToken(String path, String token, String... extraHeaders) {
        List<String> headers = new ArrayList<>(List.of(AUTHORIZATION, BEARER + token));
        headers.addAll(List.of(extraHeaders));
        return api().sendWithHeaders("GET", path, null, headers.toArray(String[]::new));
    }

    private Document storedUser(String email) {
        return mongoTemplate.getCollection("users").find(new Document("email", email)).first();
    }

    private void deactivate(String email) {
        mongoTemplate.getCollection("users").updateOne(new Document("email", email),
                new Document("$set", new Document("active", false)));
    }

    private CartApiTestResponse startPayment(String cartId, String... extraHeaders) {
        List<String> headers = new ArrayList<>(List.of("X-Cart-Id", cartId));
        headers.addAll(List.of(extraHeaders));
        return api().sendWithHeaders("POST", "/api/v1/checkout/payments", """
                {"contact":{"fullName":"Dana Levi","email":"dana@example.com","phone":"0501234567"},
                 "fulfillmentMethod":"PICKUP","expectedTotal":{"amount":"80.00","currency":"ILS"}}
                """, headers.toArray(String[]::new));
    }

    private String cartWithTwoShirts() {
        String cartId = api().createCart();
        assertThat(api().addItem(cartId, SHIRT_BLUE_M.toHexString(), 2).status()).isEqualTo(200);
        return cartId;
    }

    private String placePaidOrder(String... extraHeaders) {
        CartApiTestResponse started = startPayment(cartWithTwoShirts(), extraHeaders);
        assertThat(started.status()).isEqualTo(201);
        String redirectUrl = started.read("$.redirectUrl");
        String providerPaymentId = redirectUrl.substring(redirectUrl.lastIndexOf('/') + 1);
        assertThat(api().sendWithHeaders("POST", "/api/v1/payments/mock/" + providerPaymentId + "/complete",
                "{\"outcome\":\"SUCCEEDED\"}").status()).isEqualTo(200);
        CartApiTestResponse status = api().sendWithHeaders("GET", "/api/v1/checkout/payments/"
                + started.read("$.paymentId"), null, "X-Checkout-Token", started.read("$.accessToken"));
        assertThat(status.<String>read("$.status")).isEqualTo("SUCCEEDED");
        return status.read("$.orderNumber");
    }

    private Order storedOrder(String customerId, String orderNumber, Instant createdAt, int quantity) {
        OrderItem item = new OrderItem(SHIRT.toHexString(), SHIRT_BLUE_M.toHexString(), "SHIRT-BLU-M",
                Map.of("en", "Oxford Shirt"), "oxford-shirt", null, "M", null, quantity, new BigDecimal("40.00"),
                new BigDecimal("40.00").multiply(BigDecimal.valueOf(quantity)));
        BigDecimal total = item.lineTotal();
        return orderRepository.insert(new Order(null, orderNumber, UUID.randomUUID().toString(), customerId, null, null,
                List.of(item), total, new BigDecimal("0.00"), new BigDecimal("0.00"), total, "ILS",
                OrderPaymentStatus.PAID, OrderFulfillmentStatus.NEW, "mock", "mock_" + orderNumber, "hash", createdAt,
                createdAt, null));
    }

    private String customerIdOf(String email) {
        return storedUser(email).getObjectId("_id").toHexString();
    }

    @Test
    void registrationSignsInAndTheTokenOpensTheProfile() {
        String email = uniqueEmail();
        Instant before = Instant.now();

        CartApiTestResponse registration = register("Dana Levi", email.toUpperCase(), PASSWORD,
                "+972 50-123-4567");

        assertThat(registration.status()).isEqualTo(201);
        assertThat(registration.header("Cache-Control")).contains("no-store");
        assertThat(registration.<String>read("$.tokenType")).isEqualTo("Bearer");
        Instant expiresAt = Instant.parse(registration.read("$.expiresAt"));
        assertThat(expiresAt).isBetween(before.plus(Duration.ofHours(24)).minusSeconds(5),
                Instant.now().plus(Duration.ofHours(24)).plusSeconds(5));
        Document stored = storedUser(email);
        assertThat(stored.getString("role")).isEqualTo("CUSTOMER");
        assertThat(stored.getBoolean("active")).isTrue();
        assertThat(stored.getString("fullName")).isEqualTo("Dana Levi");
        assertThat(stored.getString("passwordHash")).startsWith("{pbkdf2@SpringSecurity_v5_8}").isNotEqualTo(PASSWORD);
        assertThat(stored.toJson()).doesNotContain(PASSWORD);

        CartApiTestResponse me = getWithToken(ME_PATH, registration.read("$.accessToken"));
        assertThat(me.status()).isEqualTo(200);
        assertThat(me.<String>read("$.fullName")).isEqualTo("Dana Levi");
        assertThat(me.<String>read("$.email")).isEqualTo(email);
        assertThat(me.<String>read("$.phone")).isEqualTo("+972 50-123-4567");
        assertThat(me.body()).doesNotContain("passwordHash").doesNotContain("\"role\"");
        assertThat(me.header("Cache-Control")).contains("no-store");
    }

    @Test
    void profileOfACustomerWithoutAPhoneHasANullPhone() {
        CartApiTestResponse me = getWithToken(ME_PATH, registerAndGetToken(uniqueEmail()));

        assertThat(me.status()).isEqualTo(200);
        assertThat(me.<Object>read("$.phone")).isNull();
    }

    @Test
    void duplicateEmailInAnotherCaseOrOfAnAdminIsRejectedWith409() {
        String email = uniqueEmail();
        registerAndGetToken(email);
        String adminEmail = uniqueEmail();
        userRepository.save(new User(null, adminEmail, null, null, "$2a$04$hash", UserRole.ADMIN, true, Instant.now(),
                Instant.now()));

        CartApiTestResponse duplicateCustomer = register("Other Name", email.toUpperCase(), "another-password", null);
        CartApiTestResponse duplicateAdmin = register("Other Name", adminEmail, "another-password", null);

        for (CartApiTestResponse duplicate : List.of(duplicateCustomer, duplicateAdmin)) {
            assertThat(duplicate.status()).isEqualTo(409);
            assertThat(duplicate.header("Content-Type")).startsWith("application/problem+json");
            assertThat(duplicate.<String>read("$.code")).isEqualTo("EMAIL_ALREADY_REGISTERED");
        }
        assertThat(mongoTemplate.getCollection("users").countDocuments()).isEqualTo(2);
        assertThat(storedUser(adminEmail).getString("role")).isEqualTo("ADMIN");
    }

    @Test
    void invalidRegistrationsAreRejectedAndNothingIsStored() {
        CartApiTestResponse shortPassword = register("Dana Levi", uniqueEmail(), "short", null);
        CartApiTestResponse badEmail = register("Dana Levi", "not-an-email", PASSWORD, null);
        CartApiTestResponse badPhone = register("Dana Levi", uniqueEmail(), PASSWORD, "call me");
        CartApiTestResponse missingName = api().sendWithHeaders("POST", REGISTER_PATH,
                "{\"email\":\"" + uniqueEmail() + "\",\"password\":\"" + PASSWORD + "\"}");

        assertThat(shortPassword.<List<String>>read("$.errors[*].field")).containsExactly("password");
        assertThat(badEmail.<List<String>>read("$.errors[*].field")).containsExactly("email");
        assertThat(badPhone.<List<String>>read("$.errors[*].field")).containsExactly("phone");
        assertThat(missingName.<List<String>>read("$.errors[*].field")).containsExactly("fullName");
        for (CartApiTestResponse rejected : List.of(shortPassword, badEmail, badPhone, missingName)) {
            assertThat(rejected.status()).isEqualTo(400);
            assertThat(rejected.<String>read("$.code")).isEqualTo("VALIDATION_ERROR");
        }
        assertThat(mongoTemplate.getCollection("users").countDocuments()).isZero();
    }

    @Test
    void loginWithTheRightPasswordIssuesAWorkingToken() {
        String email = uniqueEmail();
        registerAndGetToken(email);

        CartApiTestResponse loggedIn = login(LOGIN_PATH, email.toUpperCase(), PASSWORD);

        assertThat(loggedIn.status()).isEqualTo(200);
        assertThat(loggedIn.header("Cache-Control")).contains("no-store");
        assertThat(getWithToken(ME_PATH, loggedIn.read("$.accessToken")).status()).isEqualTo(200);
    }

    @Test
    void wrongPasswordUnknownEmailInactiveAccountAndAdminAccountGetTheIdenticalResponse() {
        String email = uniqueEmail();
        registerAndGetToken(email);
        String inactiveEmail = uniqueEmail();
        registerAndGetToken(inactiveEmail);
        deactivate(inactiveEmail);
        AdminApiTestFixtures adminFixtures = new AdminApiTestFixtures(port, userRepository, jwtEncoder);
        User admin = adminFixtures.saveUser(adminFixtures.uniqueEmail(), UserRole.ADMIN, true);

        CartApiTestResponse wrongPassword = login(LOGIN_PATH, email, "wrong-customer-password");
        CartApiTestResponse unknownEmail = login(LOGIN_PATH, uniqueEmail(), PASSWORD);
        CartApiTestResponse inactive = login(LOGIN_PATH, inactiveEmail, PASSWORD);
        CartApiTestResponse adminCredentials = login(LOGIN_PATH, admin.email(), AdminApiTestFixtures.ADMIN_PASSWORD);

        for (CartApiTestResponse rejected : List.of(wrongPassword, unknownEmail, inactive, adminCredentials)) {
            assertThat(rejected.status()).isEqualTo(401);
            assertThat(rejected.<String>read("$.code")).isEqualTo("INVALID_CREDENTIALS");
            assertThat(rejected.body()).isEqualTo(wrongPassword.body());
        }
        assertThat(adminFixtures.login(admin.email(), AdminApiTestFixtures.ADMIN_PASSWORD).status()).isEqualTo(200);
    }

    @Test
    void customerCredentialsDoNotOpenTheAdminLogin() {
        String email = uniqueEmail();
        registerAndGetToken(email);

        CartApiTestResponse adminLogin = login("/api/v1/auth/admin/login", email, PASSWORD);

        assertThat(adminLogin.status()).isEqualTo(401);
        assertThat(adminLogin.<String>read("$.code")).isEqualTo("INVALID_CREDENTIALS");
    }

    @Test
    void repeatedFailedLoginsAreThrottledEvenForTheRightPassword() {
        String email = uniqueEmail();
        registerAndGetToken(email);
        for (int attempt = 0; attempt < AdminApiTestFixtures.MAX_FAILED_ATTEMPTS; attempt++) {
            assertThat(login(LOGIN_PATH, email, "wrong-customer-password").status()).isEqualTo(401);
        }

        CartApiTestResponse throttled = login(LOGIN_PATH, email, PASSWORD);

        assertThat(throttled.status()).isEqualTo(429);
        assertThat(throttled.<String>read("$.code")).isEqualTo("TOO_MANY_LOGIN_ATTEMPTS");
        assertThat(Long.parseLong(throttled.header("Retry-After"))).isPositive();
        assertThat(throttled.<Integer>read("$.retryAfterSeconds")).isPositive();
    }

    @Test
    void deactivatedCustomerLosesAccessWithAStillValidToken() {
        String email = uniqueEmail();
        String token = registerAndGetToken(email);
        assertThat(getWithToken(ME_PATH, token).status()).isEqualTo(200);

        deactivate(email);

        for (String path : List.of(ME_PATH, ORDERS_PATH)) {
            CartApiTestResponse revoked = getWithToken(path, token);
            assertThat(revoked.status()).isEqualTo(401);
            assertThat(revoked.<String>read("$.code")).isEqualTo("AUTHENTICATION_REQUIRED");
            assertThat(revoked.header("WWW-Authenticate")).isEqualTo("Bearer");
        }
        CartApiTestResponse checkout = startPayment(cartWithTwoShirts(), AUTHORIZATION, BEARER + token);
        assertThat(checkout.status()).isEqualTo(401);
        assertThat(mongoTemplate.getCollection("checkout_payments").countDocuments()).isZero();
        assertThat(login(LOGIN_PATH, email, PASSWORD).status()).isEqualTo(401);
    }

    @Test
    void accountEndpointsRequireACustomerToken() {
        AdminApiTestFixtures adminFixtures = new AdminApiTestFixtures(port, userRepository, jwtEncoder);
        User admin = adminFixtures.saveUser(adminFixtures.uniqueEmail(), UserRole.ADMIN, true);
        String adminToken = adminFixtures.login(admin.email(), AdminApiTestFixtures.ADMIN_PASSWORD).read("$.accessToken");

        for (String path : List.of(ME_PATH, ORDERS_PATH, ORDERS_PATH + "/CS-20261204-ABCDEF")) {
            CartApiTestResponse anonymous = api().sendWithHeaders("GET", path, null);
            assertThat(anonymous.status()).as(path).isEqualTo(401);
            assertThat(anonymous.<String>read("$.code")).isEqualTo("AUTHENTICATION_REQUIRED");
            CartApiTestResponse garbage = getWithToken(path, "not.a.token");
            assertThat(garbage.status()).as(path).isEqualTo(401);
            CartApiTestResponse withAdminToken = getWithToken(path, adminToken);
            assertThat(withAdminToken.status()).as(path).isEqualTo(403);
            assertThat(withAdminToken.<String>read("$.code")).isEqualTo("ACCESS_DENIED");
        }
    }

    @Test
    void customerTokenIsRejectedOnAdminEndpointsLikeAnyNonAdminToken() {
        String token = registerAndGetToken(uniqueEmail());

        CartApiTestResponse adminProfile = getWithToken("/api/v1/admin/me", token);

        assertThat(adminProfile.status()).isEqualTo(401);
        assertThat(adminProfile.<String>read("$.code")).isEqualTo("AUTHENTICATION_REQUIRED");
        assertThat(adminProfile.body()).doesNotContain("\"role\"");
    }

    @Test
    void signedInCheckoutLinksTheOrderToTheCustomer() {
        String email = uniqueEmail();
        String token = registerAndGetToken(email);

        String orderNumber = placePaidOrder(AUTHORIZATION, BEARER + token);

        Document storedOrder = mongoTemplate.getCollection("orders").find(new Document("orderNumber", orderNumber))
                .first();
        assertThat(storedOrder.get("customerId")).isEqualTo(new ObjectId(customerIdOf(email)));
        assertThat(storedOrder.get("contact", Document.class).getString("email")).isEqualTo("dana@example.com");
        CartApiTestResponse orders = getWithToken(ORDERS_PATH, token);
        assertThat(orders.status()).isEqualTo(200);
        assertThat(orders.header("Cache-Control")).contains("no-store");
        assertThat(orders.<List<String>>read("$.items[*].orderNumber")).containsExactly(orderNumber);
        assertThat(orders.<Integer>read("$.items[0].itemCount")).isEqualTo(2);
        assertThat(orders.<String>read("$.items[0].total.amount")).isEqualTo("80.00");
        assertThat(orders.<String>read("$.items[0].total.currency")).isEqualTo("ILS");
        assertThat(orders.<String>read("$.items[0].paymentStatus")).isEqualTo("PAID");
        assertThat(orders.<String>read("$.items[0].fulfillmentStatus")).isEqualTo("NEW");
        assertThat(orders.<Integer>read("$.totalItems")).isEqualTo(1);
        CartApiTestResponse order = getWithToken(ORDERS_PATH + "/" + orderNumber, token, "Accept-Language", "he");
        assertThat(order.status()).isEqualTo(200);
        assertThat(order.<String>read("$.orderNumber")).isEqualTo(orderNumber);
        assertThat(order.<String>read("$.items[0].productName")).isEqualTo("חולצת אוקספורד");
        assertThat(order.<String>read("$.total.amount")).isEqualTo("80.00");
        assertThat(order.header("Cache-Control")).contains("no-store");
    }

    @Test
    void guestCheckoutStaysUnlinkedAndIsNotVisibleInAnyAccount() {
        String email = uniqueEmail();
        String token = registerAndGetToken(email);

        String guestOrderNumber = placePaidOrder();

        Document storedOrder = mongoTemplate.getCollection("orders").find(new Document("orderNumber", guestOrderNumber))
                .first();
        assertThat(storedOrder.containsKey("customerId")).isFalse();
        assertThat(mongoTemplate.getCollection("checkout_payments").find().first().containsKey("customerId")).isFalse();
        assertThat(getWithToken(ORDERS_PATH, token).<List<String>>read("$.items")).isEmpty();
        CartApiTestResponse guestOrder = getWithToken(ORDERS_PATH + "/" + guestOrderNumber, token);
        assertThat(guestOrder.status()).isEqualTo(404);
        assertThat(guestOrder.<String>read("$.code")).isEqualTo("ORDER_NOT_FOUND");
    }

    @Test
    void customerCannotReadAnotherCustomersOrder() {
        String ownerEmail = uniqueEmail();
        registerAndGetToken(ownerEmail);
        String otherToken = registerAndGetToken(uniqueEmail());
        storedOrder(customerIdOf(ownerEmail), "CS-20261204-AAAAAA", Instant.parse("2026-12-04T10:00:00Z"), 1);

        CartApiTestResponse foreign = getWithToken(ORDERS_PATH + "/CS-20261204-AAAAAA", otherToken);
        CartApiTestResponse unknown = getWithToken(ORDERS_PATH + "/CS-20261204-ZZZZZZ", otherToken);
        CartApiTestResponse malformed = getWithToken(ORDERS_PATH + "/not-an-order", otherToken);

        for (CartApiTestResponse notFound : List.of(foreign, unknown, malformed)) {
            assertThat(notFound.status()).isEqualTo(404);
            assertThat(notFound.<String>read("$.code")).isEqualTo("ORDER_NOT_FOUND");
            assertThat(notFound.body()).isEqualTo(unknown.body());
        }
        assertThat(getWithToken(ORDERS_PATH, otherToken).<List<String>>read("$.items")).isEmpty();
    }

    @Test
    void newCustomerHasAnEmptyOrderHistory() {
        CartApiTestResponse orders = getWithToken(ORDERS_PATH, registerAndGetToken(uniqueEmail()));

        assertThat(orders.status()).isEqualTo(200);
        assertThat(orders.<List<String>>read("$.items")).isEmpty();
        assertThat(orders.<Integer>read("$.page")).isZero();
        assertThat(orders.<Integer>read("$.size")).isEqualTo(20);
        assertThat(orders.<Integer>read("$.totalItems")).isZero();
        assertThat(orders.<Integer>read("$.totalPages")).isZero();
    }

    @Test
    void ordersArePaginatedNewestFirstWithTheIdAsTieBreaker() {
        String email = uniqueEmail();
        String token = registerAndGetToken(email);
        String customerId = customerIdOf(email);
        Instant sameTime = Instant.parse("2026-12-05T10:00:00Z");
        storedOrder(customerId, "CS-20261203-AAAAAA", Instant.parse("2026-12-03T10:00:00Z"), 1);
        storedOrder(customerId, "CS-20261205-BBBBBB", sameTime, 2);
        storedOrder(customerId, "CS-20261205-CCCCCC", sameTime, 3);
        storedOrder(customerId, "CS-20261204-DDDDDD", Instant.parse("2026-12-04T10:00:00Z"), 4);

        CartApiTestResponse firstPage = getWithToken(ORDERS_PATH + "?page=0&size=3", token);
        CartApiTestResponse secondPage = getWithToken(ORDERS_PATH + "?page=1&size=3", token);
        CartApiTestResponse beyond = getWithToken(ORDERS_PATH + "?page=5&size=3", token);

        assertThat(firstPage.<List<String>>read("$.items[*].orderNumber"))
                .containsExactly("CS-20261205-CCCCCC", "CS-20261205-BBBBBB", "CS-20261204-DDDDDD");
        assertThat(firstPage.<Integer>read("$.totalItems")).isEqualTo(4);
        assertThat(firstPage.<Integer>read("$.totalPages")).isEqualTo(2);
        assertThat(secondPage.<List<String>>read("$.items[*].orderNumber")).containsExactly("CS-20261203-AAAAAA");
        assertThat(beyond.status()).isEqualTo(200);
        assertThat(beyond.<List<String>>read("$.items")).isEmpty();
    }

    @Test
    void paginationOutsideTheConfiguredBoundsIsAValidationError() {
        String token = registerAndGetToken(uniqueEmail());

        for (String query : List.of("page=-1", "page=10001", "size=0", "size=51", "size=abc")) {
            CartApiTestResponse rejected = getWithToken(ORDERS_PATH + "?" + query, token);
            assertThat(rejected.status()).as(query).isEqualTo(400);
            assertThat(rejected.<String>read("$.code")).isEqualTo("VALIDATION_ERROR");
        }
        assertThat(getWithToken(ORDERS_PATH + "?page=10000&size=50", token).status()).isEqualTo(200);
    }

    @Test
    void checkoutWithAnInvalidOrAdminTokenIsRejectedWithoutStartingAPayment() {
        AdminApiTestFixtures adminFixtures = new AdminApiTestFixtures(port, userRepository, jwtEncoder);
        User admin = adminFixtures.saveUser(adminFixtures.uniqueEmail(), UserRole.ADMIN, true);
        String adminToken = adminFixtures.login(admin.email(), AdminApiTestFixtures.ADMIN_PASSWORD).read("$.accessToken");
        Instant now = AdminApiTestFixtures.nowInSeconds();
        String expiredToken = adminFixtures.encode(JwtClaimsSet.builder().issuer(AdminApiTestFixtures.ISSUER)
                .subject(new ObjectId().toHexString()).issuedAt(now.minus(Duration.ofHours(2)))
                .expiresAt(now.minus(Duration.ofHours(1))).claim("roles", List.of("CUSTOMER")).build());

        CartApiTestResponse garbage = startPayment(cartWithTwoShirts(), AUTHORIZATION, BEARER + "not.a.token");
        CartApiTestResponse expired = startPayment(cartWithTwoShirts(), AUTHORIZATION, BEARER + expiredToken);
        CartApiTestResponse withAdminToken = startPayment(cartWithTwoShirts(), AUTHORIZATION, BEARER + adminToken);

        assertThat(garbage.status()).isEqualTo(401);
        assertThat(expired.status()).isEqualTo(401);
        assertThat(withAdminToken.status()).isEqualTo(403);
        assertThat(withAdminToken.<String>read("$.code")).isEqualTo("ACCESS_DENIED");
        assertThat(mongoTemplate.getCollection("checkout_payments").countDocuments()).isZero();
    }

    @Test
    void ordersCollectionHasTheCustomerHistoryIndex() {
        List<Document> indexes = mongoTemplate.getCollection("orders").listIndexes().into(new ArrayList<>());

        assertThat(indexes).anySatisfy(index -> {
            assertThat(index.getString("name")).isEqualTo("ix_orders_customer_id_created_at_id");
            assertThat(index.get("key", Document.class))
                    .isEqualTo(new Document("customerId", 1).append("createdAt", -1).append("_id", -1));
        });
    }

    @Test
    void preflightAllowsTheAuthorizationHeaderOnAccountAndCheckoutPayments() {
        CartApiTestResponse account = api().sendWithHeaders("OPTIONS", ORDERS_PATH, null, "Origin", ALLOWED_ORIGIN,
                "Access-Control-Request-Method", "GET", "Access-Control-Request-Headers", "authorization");
        CartApiTestResponse checkout = api().sendWithHeaders("OPTIONS", "/api/v1/checkout/payments", null,
                "Origin", ALLOWED_ORIGIN, "Access-Control-Request-Method", "POST",
                "Access-Control-Request-Headers", "authorization,content-type,x-cart-id");

        assertThat(account.status()).isEqualTo(200);
        assertThat(account.header("Access-Control-Allow-Headers")).containsIgnoringCase("authorization");
        assertThat(checkout.status()).isEqualTo(200);
        assertThat(checkout.header("Access-Control-Allow-Headers")).containsIgnoringCase("authorization");
    }

    @Test
    void registrationAndLoginNeverLogEmailsPasswordsHashesOrTokens(CapturedOutput output) {
        String email = uniqueEmail();
        CartApiTestResponse registration = register("Dana Levi", email, PASSWORD, null);
        String registrationToken = registration.read("$.accessToken");
        register("Dana Levi", email, PASSWORD, null);
        login(LOGIN_PATH, email, "wrong-customer-password");
        String loginToken = login(LOGIN_PATH, email, PASSWORD).read("$.accessToken");
        getWithToken(ME_PATH, loginToken);
        deactivate(email);
        getWithToken(ME_PATH, loginToken);

        String captured = output.getAll();
        assertThat(captured).contains("Customer account registered", "Customer registration rejected",
                "Customer login failed", "Customer login succeeded");
        for (String secret : List.of(email, PASSWORD, "wrong-customer-password", storedUser(email).getString("passwordHash"),
                registrationToken, loginToken, loginToken.split("\\.")[2])) {
            assertThat(captured).as("log output").doesNotContainIgnoringCase(secret.toLowerCase(Locale.ROOT));
        }
    }

    @Test
    void longestAllowedAsciiAndMultibytePasswordsCanRegisterAndSignIn() {
        for (String password : List.of("p".repeat(128), "סיסמה".repeat(12))) {
            String email = uniqueEmail();

            CartApiTestResponse registration = register("Dana Levi", email, password, null);

            assertThat(registration.status()).as("register with %d chars", password.length()).isEqualTo(201);
            assertThat(login(LOGIN_PATH, email, password).status()).as("login").isEqualTo(200);
        }
    }

    @Test
    void loginWithAPasswordLongerThan72BytesIsTheGenericInvalidCredentialsResponse() {
        String email = uniqueEmail();
        registerAndGetToken(email);
        CartApiTestResponse reference = login(LOGIN_PATH, email, "wrong-customer-password");

        CartApiTestResponse knownEmail = login(LOGIN_PATH, email, "p".repeat(100));
        CartApiTestResponse unknownEmail = login(LOGIN_PATH, uniqueEmail(), "p".repeat(100));

        for (CartApiTestResponse rejected : List.of(knownEmail, unknownEmail)) {
            assertThat(rejected.status()).isEqualTo(401);
            assertThat(rejected.body()).isEqualTo(reference.body());
        }
    }

    @Test
    void authResponsesCarryOnlyTheTokenAndTheTokenIdentifiesTheCustomerWithoutSecrets() {
        String email = uniqueEmail();
        CartApiTestResponse registration = register("Dana Levi", email, PASSWORD, "+972 50-123-4567");
        CartApiTestResponse loggedIn = login(LOGIN_PATH, email, PASSWORD);

        for (CartApiTestResponse response : List.of(registration, loggedIn)) {
            assertThat(response.<Map<String, Object>>read("$").keySet())
                    .containsExactlyInAnyOrder("accessToken", "tokenType", "expiresAt");
            String payload = new String(Base64.getUrlDecoder()
                    .decode(response.<String>read("$.accessToken").split("\\.")[1]), StandardCharsets.UTF_8);
            assertThat(JsonPath.<String>read(payload, "$.sub")).isEqualTo(customerIdOf(email));
            assertThat(JsonPath.<List<String>>read(payload, "$.roles")).containsExactly("CUSTOMER");
            assertThat(payload).doesNotContain("passwordHash", PASSWORD, "Dana Levi", "+972");
        }
    }

    @Test
    void loginIgnoresAStaleOrMalformedBearerToken() {
        String email = uniqueEmail();
        registerAndGetToken(email);

        CartApiTestResponse loggedIn = api().sendWithHeaders("POST", LOGIN_PATH,
                "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}", AUTHORIZATION, BEARER + "not.a.token");

        assertThat(loggedIn.status()).isEqualTo(200);
    }

    @Test
    void concurrentRegistrationsOfOneEmailCreateExactlyOneAccount() throws Exception {
        String email = uniqueEmail();
        List<String> casings = List.of(email, email.toUpperCase(Locale.ROOT), email, email.toUpperCase(Locale.ROOT),
                email, email.toUpperCase(Locale.ROOT));
        CountDownLatch start = new CountDownLatch(1);
        List<Integer> statuses = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(casings.size())) {
            List<Future<Integer>> results = new ArrayList<>();
            for (String casing : casings) {
                results.add(executor.submit(() -> {
                    start.await();
                    return register("Dana Levi", casing, PASSWORD, null).status();
                }));
            }
            start.countDown();
            for (Future<Integer> result : results) {
                statuses.add(result.get(30, TimeUnit.SECONDS));
            }
        }

        assertThat(statuses).containsOnly(201, 409);
        assertThat(statuses).filteredOn(status -> status == 201).hasSize(1);
        assertThat(mongoTemplate.getCollection("users").countDocuments(new Document("email", email))).isEqualTo(1);
    }

    @Test
    void forgedCustomerRolesClaimDoesNotLetAnAdminAccountActAsACustomer() {
        AdminApiTestFixtures adminFixtures = new AdminApiTestFixtures(port, userRepository, jwtEncoder);
        User admin = adminFixtures.saveUser(adminFixtures.uniqueEmail(), UserRole.ADMIN, true);
        String forgedCustomerToken = adminFixtures.validToken(admin.id(), List.of("CUSTOMER"));

        for (String path : List.of(ME_PATH, ORDERS_PATH)) {
            CartApiTestResponse denied = getWithToken(path, forgedCustomerToken);
            assertThat(denied.status()).as(path).isEqualTo(403);
            assertThat(denied.<String>read("$.code")).isEqualTo("ACCESS_DENIED");
        }
        CartApiTestResponse checkout = startPayment(cartWithTwoShirts(), AUTHORIZATION, BEARER + forgedCustomerToken);
        assertThat(checkout.status()).isEqualTo(403);
        assertThat(mongoTemplate.getCollection("checkout_payments").countDocuments()).isZero();
    }

    @Test
    void expiredTamperedAndOrphanedCustomerTokensAreRejectedOnAccountEndpoints() {
        String email = uniqueEmail();
        String validToken = registerAndGetToken(email);
        String otherToken = registerAndGetToken(uniqueEmail());
        AdminApiTestFixtures adminFixtures = new AdminApiTestFixtures(port, userRepository, jwtEncoder);
        Instant now = AdminApiTestFixtures.nowInSeconds();
        String expired = adminFixtures.encode(adminFixtures.claims(customerIdOf(email), List.of("CUSTOMER"))
                .issuedAt(now.minus(Duration.ofHours(2))).expiresAt(now.minus(Duration.ofHours(1))).build());
        String[] validParts = validToken.split("\\.");
        String tampered = validParts[0] + "." + otherToken.split("\\.")[1] + "." + validParts[2];
        String orphaned = adminFixtures.validToken(new ObjectId().toHexString(), List.of("CUSTOMER"));

        for (String token : List.of(expired, tampered, orphaned)) {
            for (String path : List.of(ME_PATH, ORDERS_PATH, ORDERS_PATH + "/CS-20261204-ABCDEF")) {
                CartApiTestResponse rejected = getWithToken(path, token);
                assertThat(rejected.status()).as(path).isEqualTo(401);
                assertThat(rejected.<String>read("$.code")).isEqualTo("AUTHENTICATION_REQUIRED");
                assertThat(rejected.header("Cache-Control")).contains("no-store");
            }
        }
        assertThat(getWithToken(ME_PATH, validToken).status()).isEqualTo(200);
    }

    @Test
    void accountAndAuthErrorResponsesAreNotCacheable() {
        String email = uniqueEmail();
        String token = registerAndGetToken(email);
        AdminApiTestFixtures adminFixtures = new AdminApiTestFixtures(port, userRepository, jwtEncoder);
        User admin = adminFixtures.saveUser(adminFixtures.uniqueEmail(), UserRole.ADMIN, true);
        String adminToken = adminFixtures.login(admin.email(), AdminApiTestFixtures.ADMIN_PASSWORD).read("$.accessToken");

        Map<String, CartApiTestResponse> responses = Map.of(
                "anonymous account", api().sendWithHeaders("GET", ME_PATH, null),
                "admin on account", getWithToken(ORDERS_PATH, adminToken),
                "bad page size", getWithToken(ORDERS_PATH + "?size=0", token),
                "unknown order", getWithToken(ORDERS_PATH + "/CS-20261204-ZZZZZZ", token),
                "duplicate registration", register("Dana Levi", email, PASSWORD, null),
                "invalid registration", register("D", uniqueEmail(), PASSWORD, null),
                "wrong password", login(LOGIN_PATH, email, "wrong-customer-password"));

        responses.forEach((name, response) -> {
            assertThat(response.status()).as(name).isBetween(400, 499);
            assertThat(response.header("Cache-Control")).as(name).contains("no-store");
        });
    }

    @Test
    void customerIdInTheCheckoutBodyCannotLinkAnOrderToSomeoneElse() {
        String victimEmail = uniqueEmail();
        String victimToken = registerAndGetToken(victimEmail);
        String victimId = customerIdOf(victimEmail);
        String attackerEmail = uniqueEmail();
        String attackerToken = registerAndGetToken(attackerEmail);
        String body = """
                {"customerId":"%s",
                 "contact":{"fullName":"Dana Levi","email":"dana@example.com","phone":"0501234567"},
                 "fulfillmentMethod":"PICKUP","expectedTotal":{"amount":"80.00","currency":"ILS"}}
                """.formatted(victimId);

        CartApiTestResponse asGuest = api().sendWithHeaders("POST", "/api/v1/checkout/payments", body,
                "X-Cart-Id", cartWithTwoShirts());
        CartApiTestResponse asAttacker = api().sendWithHeaders("POST", "/api/v1/checkout/payments", body,
                "X-Cart-Id", cartWithTwoShirts(), AUTHORIZATION, BEARER + attackerToken);

        assertThat(asGuest.status()).isEqualTo(201);
        assertThat(asAttacker.status()).isEqualTo(201);
        Document guestPayment = mongoTemplate.getCollection("checkout_payments")
                .find(new Document("_id", asGuest.<String>read("$.paymentId"))).first();
        Document attackerPayment = mongoTemplate.getCollection("checkout_payments")
                .find(new Document("_id", asAttacker.<String>read("$.paymentId"))).first();
        assertThat(guestPayment.containsKey("customerId")).isFalse();
        assertThat(attackerPayment.get("customerId")).isEqualTo(new ObjectId(customerIdOf(attackerEmail)));
        assertThat(mongoTemplate.getCollection("checkout_payments")
                .countDocuments(new Document("customerId", new ObjectId(victimId)))).isZero();
        assertThat(getWithToken(ORDERS_PATH, victimToken).<List<String>>read("$.items")).isEmpty();
    }

    @Test
    void orderHistoryResponsesNeverExposeContactOrOwnershipFields() {
        String email = uniqueEmail();
        String token = registerAndGetToken(email);
        String orderNumber = placePaidOrder(AUTHORIZATION, BEARER + token);

        CartApiTestResponse list = getWithToken(ORDERS_PATH, token);
        CartApiTestResponse detail = getWithToken(ORDERS_PATH + "/" + orderNumber, token);

        assertThat(list.<Map<String, Object>>read("$").keySet())
                .containsExactlyInAnyOrder("items", "page", "size", "totalItems", "totalPages");
        assertThat(list.<Map<String, Object>>read("$.items[0]").keySet()).containsExactlyInAnyOrder(
                "orderNumber", "createdAt", "total", "itemCount", "paymentStatus", "fulfillmentStatus");
        for (CartApiTestResponse response : List.of(list, detail)) {
            assertThat(response.status()).isEqualTo(200);
            assertThat(response.body()).doesNotContain(customerIdOf(email), "customerId", "accessTokenHash",
                    "checkoutPaymentId", "providerPaymentId", "dana@example.com", "0501234567", "passwordHash");
        }
    }

    @Test
    void orderDetailFollowsAcceptLanguageAndFallsBackToEnglish() {
        String token = registerAndGetToken(uniqueEmail());
        String orderPath = ORDERS_PATH + "/" + placePaidOrder(AUTHORIZATION, BEARER + token);

        CartApiTestResponse arabic = getWithToken(orderPath, token, "Accept-Language", "ar");
        CartApiTestResponse unsupported = getWithToken(orderPath, token, "Accept-Language", "fr-FR");
        CartApiTestResponse noHeader = getWithToken(orderPath, token);

        assertThat(arabic.<String>read("$.items[0].productName")).isEqualTo("قميص أكسفورد");
        assertThat(unsupported.<String>read("$.items[0].productName")).isEqualTo("Oxford Shirt");
        assertThat(noHeader.<String>read("$.items[0].productName")).isEqualTo("Oxford Shirt");
    }

    @Test
    void failedCustomerLoginsWithAnAdminEmailDoNotLockTheAdminOut() {
        AdminApiTestFixtures adminFixtures = new AdminApiTestFixtures(port, userRepository, jwtEncoder);
        User admin = adminFixtures.saveUser(adminFixtures.uniqueEmail(), UserRole.ADMIN, true);
        for (int attempt = 0; attempt < AdminApiTestFixtures.MAX_FAILED_ATTEMPTS; attempt++) {
            assertThat(login(LOGIN_PATH, admin.email(), "wrong-customer-password").status()).isEqualTo(401);
        }
        assertThat(login(LOGIN_PATH, admin.email(), "wrong-customer-password").status()).isEqualTo(429);

        CartApiTestResponse adminLogin = adminFixtures.login(admin.email(), AdminApiTestFixtures.ADMIN_PASSWORD);

        assertThat(adminLogin.status()).isEqualTo(200);
        assertThat(adminFixtures.getMeWithToken(adminLogin.read("$.accessToken")).status()).isEqualTo(200);
    }

    @Test
    void registeredCustomersGetPbkdf2HashesWhileExistingBcryptAdminHashesStillSignIn() {
        String email = uniqueEmail();
        registerAndGetToken(email);
        AdminApiTestFixtures adminFixtures = new AdminApiTestFixtures(port, userRepository, jwtEncoder);
        User admin = adminFixtures.saveUser(adminFixtures.uniqueEmail(), UserRole.ADMIN, true);

        assertThat(storedUser(email).getString("passwordHash")).startsWith("{pbkdf2@SpringSecurity_v5_8}");
        assertThat(admin.passwordHash()).startsWith("$2a$");
        assertThat(adminFixtures.login(admin.email(), AdminApiTestFixtures.ADMIN_PASSWORD).status()).isEqualTo(200);
    }
}
