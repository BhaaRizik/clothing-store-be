package com.clothingstore.clothing_store_be;

import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import com.clothingstore.clothing_store_be.model.order.Order;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import com.clothingstore.clothing_store_be.model.order.OrderPaymentStatus;
import com.clothingstore.clothing_store_be.model.user.User;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.order.OrderRepository;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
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
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AdminOrderEdgeCaseApiIntegrationTests {

    private static final String ORDERS_PATH = "/api/v1/admin/orders";
    private static final String JSON = "application/json";
    private static final String DELIVERY_ORDER = "CS-20261201-AAAAAA";
    private static final String PICKUP_ORDER = "CS-20261202-BBBBBB";
    private static final Instant DEC_1 = Instant.parse("2026-12-01T09:00:00Z");
    private static final Instant DEC_2 = Instant.parse("2026-12-02T09:00:00Z");
    private static final Instant DEC_3 = Instant.parse("2026-12-03T09:00:00Z");
    private static final int PARALLEL_REQUESTS = 8;

    @LocalServerPort
    private int port;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

    private AdminApiTestFixtures fixtures;
    private User admin;
    private String adminToken;

    @BeforeEach
    void resetOrdersAndSignInAdmin() {
        mongoTemplate.getCollection("orders").deleteMany(new Document());
        mongoTemplate.getCollection("users").deleteMany(new Document());
        fixtures = new AdminApiTestFixtures(port, userRepository, jwtEncoder);
        admin = fixtures.saveUser(fixtures.uniqueEmail(), UserRole.ADMIN, true);
        adminToken = fixtures.validToken(admin.id(), List.of(AdminApiTestFixtures.ADMIN_ROLE));
    }

    private Order saveOrder(String orderNumber, FulfillmentMethod method, OrderFulfillmentStatus status,
            Instant createdAt) {
        return orderRepository.insert(AdminOrderTestDocuments.order(orderNumber, method, status, createdAt, "130.00",
                null));
    }

    private CartApiTestResponse getAsAdmin(String pathAndQuery, String... extraHeaders) {
        String[] headers = new String[extraHeaders.length + 2];
        headers[0] = AdminApiTestFixtures.AUTHORIZATION;
        headers[1] = AdminApiTestFixtures.BEARER + adminToken;
        System.arraycopy(extraHeaders, 0, headers, 2, extraHeaders.length);
        return fixtures.send("GET", pathAndQuery, null, null, headers);
    }

    private CartApiTestResponse patchAsAdmin(String orderNumber, String body) {
        return fixtures.send("PATCH", ORDERS_PATH + "/" + orderNumber + "/fulfillment-status", JSON, body,
                AdminApiTestFixtures.AUTHORIZATION, AdminApiTestFixtures.BEARER + adminToken);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static void assertAuthenticationRequired(CartApiTestResponse response) {
        assertThat(response.status()).isEqualTo(401);
        assertThat(response.header("Content-Type")).startsWith(AdminApiTestFixtures.PROBLEM_JSON);
        assertThat(response.<String>read("$.code")).isEqualTo("AUTHENTICATION_REQUIRED");
        assertThat(response.body()).doesNotContain("Dana Levi");
    }

    private List<CartApiTestResponse> callEveryOrderEndpoint() {
        return List.of(
                getAsAdmin(ORDERS_PATH),
                getAsAdmin(ORDERS_PATH + "/" + DELIVERY_ORDER),
                patchAsAdmin(DELIVERY_ORDER, "{\"status\":\"PROCESSING\",\"version\":0}"));
    }

    private void saveAdminWith(UserRole role, boolean active) {
        userRepository.save(new User(admin.id(), admin.email(), admin.fullName(), admin.phone(), admin.passwordHash(),
                role, active, admin.createdAt(), Instant.now()));
    }

    @Test
    void deactivatedAdminTokenGets401OnEveryOrderEndpointAndChangesNothing() {
        saveOrder(DELIVERY_ORDER, FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1);
        assertThat(getAsAdmin(ORDERS_PATH).status()).isEqualTo(200);

        saveAdminWith(UserRole.ADMIN, false);

        assertThat(callEveryOrderEndpoint()).allSatisfy(AdminOrderEdgeCaseApiIntegrationTests::assertAuthenticationRequired);
        Order order = orderRepository.findByOrderNumber(DELIVERY_ORDER).orElseThrow();
        assertThat(order.fulfillmentStatus()).isEqualTo(OrderFulfillmentStatus.NEW);
        assertThat(order.version()).isZero();
    }

    @Test
    void demotedAdminTokenGets401OnEveryOrderEndpoint() {
        saveOrder(DELIVERY_ORDER, FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1);

        saveAdminWith(UserRole.CUSTOMER, true);

        assertThat(callEveryOrderEndpoint()).allSatisfy(AdminOrderEdgeCaseApiIntegrationTests::assertAuthenticationRequired);
        assertThat(orderRepository.findByOrderNumber(DELIVERY_ORDER).orElseThrow().fulfillmentStatus())
                .isEqualTo(OrderFulfillmentStatus.NEW);
    }

    @Test
    void parallelUpdatesWithTheSameVersionLetExactlyOneWin() throws Exception {
        saveOrder(DELIVERY_ORDER, FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1);
        CountDownLatch start = new CountDownLatch(1);

        List<CartApiTestResponse> responses;
        try (ExecutorService executor = Executors.newFixedThreadPool(PARALLEL_REQUESTS)) {
            List<CompletableFuture<CartApiTestResponse>> futures = IntStream.range(0, PARALLEL_REQUESTS)
                    .mapToObj(index -> CompletableFuture.supplyAsync(() -> {
                        try {
                            start.await();
                        } catch (InterruptedException exception) {
                            Thread.currentThread().interrupt();
                            throw new IllegalStateException(exception);
                        }
                        return patchAsAdmin(DELIVERY_ORDER, "{\"status\":\"PROCESSING\",\"version\":0}");
                    }, executor))
                    .toList();
            start.countDown();
            responses = futures.stream().map(CompletableFuture::join).toList();
        }

        assertThat(responses).filteredOn(response -> response.status() == 200).hasSize(1);
        assertThat(responses).filteredOn(response -> response.status() != 200).hasSize(PARALLEL_REQUESTS - 1)
                .allSatisfy(response -> {
                    assertThat(response.status()).isEqualTo(409);
                    assertThat(response.<String>read("$.code")).isEqualTo("ORDER_CONFLICT");
                });
        Order order = orderRepository.findByOrderNumber(DELIVERY_ORDER).orElseThrow();
        assertThat(order.fulfillmentStatus()).isEqualTo(OrderFulfillmentStatus.PROCESSING);
        assertThat(order.version()).isEqualTo(1L);
    }

    @Test
    void parallelUpdatesToDifferentNextStatusesNeverSkipAStep() throws Exception {
        saveOrder(DELIVERY_ORDER, FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.PROCESSING, DEC_1);
        CountDownLatch start = new CountDownLatch(1);
        List<String> bodies = List.of("{\"status\":\"SHIPPED\",\"version\":0}",
                "{\"status\":\"DELIVERED\",\"version\":0}", "{\"status\":\"SHIPPED\",\"version\":0}",
                "{\"status\":\"DELIVERED\",\"version\":0}");

        List<CartApiTestResponse> responses;
        try (ExecutorService executor = Executors.newFixedThreadPool(bodies.size())) {
            List<CompletableFuture<CartApiTestResponse>> futures = bodies.stream()
                    .map(body -> CompletableFuture.supplyAsync(() -> {
                        try {
                            start.await();
                        } catch (InterruptedException exception) {
                            Thread.currentThread().interrupt();
                            throw new IllegalStateException(exception);
                        }
                        return patchAsAdmin(DELIVERY_ORDER, body);
                    }, executor))
                    .toList();
            start.countDown();
            responses = futures.stream().map(CompletableFuture::join).toList();
        }

        assertThat(responses).filteredOn(response -> response.status() == 200).hasSize(1)
                .allSatisfy(response -> assertThat(response.<String>read("$.fulfillmentStatus")).isEqualTo("SHIPPED"));
        assertThat(responses).filteredOn(response -> response.status() != 200)
                .allSatisfy(response -> assertThat(response.status()).isEqualTo(409));
        Order order = orderRepository.findByOrderNumber(DELIVERY_ORDER).orElseThrow();
        assertThat(order.fulfillmentStatus()).isEqualTo(OrderFulfillmentStatus.SHIPPED);
        assertThat(order.version()).isEqualTo(1L);
    }

    @Test
    void operatorLookingListParametersAreValidationErrorsNotServerErrors() {
        saveOrder(DELIVERY_ORDER, FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1);

        for (String query : List.of(
                "orderNumber=" + encode("{\"$ne\":null}"),
                "orderNumber=" + encode("{\"$regex\":\".*\"}"),
                "orderNumber=" + encode("CS-20261201-.*"),
                "orderNumber=" + encode("CS-20261201-AAAAAA' || '1'=='1"),
                "orderNumber=" + encode("CS-20261201-AAAAAA\n"),
                "sort=" + encode("{\"$natural\":1}"),
                "sort=" + encode("createdAt,desc"),
                "fulfillmentStatus=" + encode("{\"$ne\":\"NEW\"}"),
                "fulfillmentStatus=" + encode("$ne"),
                "fulfillmentMethod=" + encode("{\"$gt\":\"\"}"),
                "createdFrom=" + encode("{\"$gt\":\"\"}"),
                "createdTo=" + encode("2026-12-01"),
                "page=" + encode("{\"$gt\":0}"),
                "size=" + encode("1e2"))) {
            CartApiTestResponse response = getAsAdmin(ORDERS_PATH + "?" + query);
            assertThat(response.status()).as(query).isEqualTo(400);
            assertThat(response.header("Content-Type")).as(query).startsWith(AdminApiTestFixtures.PROBLEM_JSON);
            assertThat(response.<String>read("$.code")).as(query).isEqualTo("VALIDATION_ERROR");
            assertThat(response.body()).as(query).doesNotContain("Dana Levi");
        }
    }

    @Test
    void bracketOperatorParametersAreNotBoundAsQueryOperators() {
        saveOrder(DELIVERY_ORDER, FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1);
        saveOrder(PICKUP_ORDER, FulfillmentMethod.PICKUP, OrderFulfillmentStatus.PROCESSING, DEC_2);

        CartApiTestResponse response = getAsAdmin(ORDERS_PATH + "?" + encode("orderNumber[$ne]") + "=x&"
                + encode("fulfillmentStatus[$ne]") + "=NEW&fulfillmentStatus=NEW");

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.<List<String>>read("$.items[*].orderNumber")).containsExactly(DELIVERY_ORDER);
    }

    @Test
    void operatorLookingPathAndBodyValuesAreValidationErrorsAndChangeNothing() {
        saveOrder(DELIVERY_ORDER, FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1);

        List<CartApiTestResponse> responses = List.of(
                getAsAdmin(ORDERS_PATH + "/" + encode("{\"$ne\":null}")),
                getAsAdmin(ORDERS_PATH + "/" + encode("CS-20261201-.*")),
                patchAsAdmin(encode("{\"$ne\":null}"), "{\"status\":\"PROCESSING\",\"version\":0}"),
                patchAsAdmin(DELIVERY_ORDER, "{\"status\":{\"$ne\":\"NEW\"},\"version\":0}"),
                patchAsAdmin(DELIVERY_ORDER, "{\"status\":\"PROCESSING\",\"version\":{\"$gte\":0}}"),
                patchAsAdmin(DELIVERY_ORDER, "[{\"status\":\"PROCESSING\",\"version\":0}]"));

        assertThat(responses).allSatisfy(response -> {
            assertThat(response.status()).isEqualTo(400);
            assertThat(response.header("Content-Type")).startsWith(AdminApiTestFixtures.PROBLEM_JSON);
            assertThat(response.<String>read("$.code")).isEqualTo("VALIDATION_ERROR");
        });
        Order order = orderRepository.findByOrderNumber(DELIVERY_ORDER).orElseThrow();
        assertThat(order.fulfillmentStatus()).isEqualTo(OrderFulfillmentStatus.NEW);
        assertThat(order.version()).isZero();
    }

    @Test
    void pageBeyondTheLastIsEmptyButKeepsTheTotalsAndSizeBoundsAreAccepted() {
        saveOrder(DELIVERY_ORDER, FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1);
        saveOrder(PICKUP_ORDER, FulfillmentMethod.PICKUP, OrderFulfillmentStatus.NEW, DEC_2);
        saveOrder("CS-20261203-CCCCCC", FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_3);

        CartApiTestResponse beyond = getAsAdmin(ORDERS_PATH + "?size=2&page=5");
        CartApiTestResponse smallest = getAsAdmin(ORDERS_PATH + "?size=1&page=2");
        CartApiTestResponse largest = getAsAdmin(ORDERS_PATH + "?size=100&page=10000");
        CartApiTestResponse filteredBeyond = getAsAdmin(ORDERS_PATH + "?fulfillmentMethod=PICKUP&size=1&page=1");

        assertThat(beyond.status()).isEqualTo(200);
        assertThat(beyond.<List<Object>>read("$.items")).isEmpty();
        assertThat(beyond.<Integer>read("$.page")).isEqualTo(5);
        assertThat(beyond.<Integer>read("$.size")).isEqualTo(2);
        assertThat(beyond.<Integer>read("$.totalItems")).isEqualTo(3);
        assertThat(beyond.<Integer>read("$.totalPages")).isEqualTo(2);
        assertThat(smallest.<List<String>>read("$.items[*].orderNumber")).containsExactly(DELIVERY_ORDER);
        assertThat(smallest.<Integer>read("$.totalPages")).isEqualTo(3);
        assertThat(largest.status()).isEqualTo(200);
        assertThat(largest.<List<Object>>read("$.items")).isEmpty();
        assertThat(largest.<Integer>read("$.totalItems")).isEqualTo(3);
        assertThat(largest.<Integer>read("$.totalPages")).isEqualTo(1);
        assertThat(filteredBeyond.<List<Object>>read("$.items")).isEmpty();
        assertThat(filteredBeyond.<Integer>read("$.totalItems")).isEqualTo(1);
    }

    @Test
    void outOfRangePageAndSizeAndAnEmptyCreatedRangeAreValidationErrors() {
        for (String query : List.of("?size=0", "?size=-1", "?page=-1", "?size=101",
                "?createdFrom=2026-12-01T09:00:00Z&createdTo=2026-12-01T09:00:00Z")) {
            CartApiTestResponse response = getAsAdmin(ORDERS_PATH + query);
            assertThat(response.status()).as(query).isEqualTo(400);
            assertThat(response.<String>read("$.code")).as(query).isEqualTo("VALIDATION_ERROR");
        }
    }

    @Test
    void createdRangeBoundariesAreInclusiveAtTheStartAndExclusiveAtTheEnd() {
        saveOrder(DELIVERY_ORDER, FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1);

        assertThat(getAsAdmin(ORDERS_PATH + "?createdFrom=2026-12-01T09:00:00Z&createdTo=2026-12-01T09:00:00.001Z")
                .<List<String>>read("$.items[*].orderNumber")).containsExactly(DELIVERY_ORDER);
        assertThat(getAsAdmin(ORDERS_PATH + "?createdFrom=2026-12-01T08:00:00Z&createdTo=2026-12-01T09:00:00Z")
                .<List<String>>read("$.items[*].orderNumber")).isEmpty();
        assertThat(getAsAdmin(ORDERS_PATH + "?createdFrom=" + encode("2026-12-01T11:00:00+02:00"))
                .<List<String>>read("$.items[*].orderNumber")).containsExactly(DELIVERY_ORDER);
    }

    @Test
    void detailsFollowTheRequestedLanguageAndFallBackToEnglish() {
        saveOrder(PICKUP_ORDER, FulfillmentMethod.PICKUP, OrderFulfillmentStatus.NEW, DEC_2);
        String path = ORDERS_PATH + "/" + PICKUP_ORDER;

        CartApiTestResponse english = getAsAdmin(path, "Accept-Language", "en");
        CartApiTestResponse hebrew = getAsAdmin(path, "Accept-Language", "he-IL,he;q=0.9");
        CartApiTestResponse arabic = getAsAdmin(path, "Accept-Language", "ar");
        CartApiTestResponse unsupported = getAsAdmin(path, "Accept-Language", "fr");
        CartApiTestResponse none = getAsAdmin(path);

        assertThat(english.<String>read("$.items[0].productName")).isEqualTo("Oxford Shirt");
        assertThat(english.<String>read("$.items[0].color.name")).isEqualTo("Blue");
        assertThat(hebrew.<String>read("$.items[0].productName")).isEqualTo("חולצת אוקספורד");
        assertThat(hebrew.<String>read("$.items[1].productName")).isEqualTo("Wool Scarf");
        for (CartApiTestResponse response : List.of(arabic, unsupported, none)) {
            assertThat(response.status()).isEqualTo(200);
            assertThat(response.<String>read("$.items[0].productName")).isEqualTo("Oxford Shirt");
            assertThat(response.<String>read("$.items[0].color.name")).isEqualTo("Blue");
            assertThat(response.<String>read("$.orderNumber")).isEqualTo(PICKUP_ORDER);
            assertThat(response.<String>read("$.total.amount")).isEqualTo("130.00");
            assertThat(response.<List<String>>read("$.allowedNextStatuses")).containsExactly("PROCESSING");
        }
    }

    @Test
    void unknownFieldsInTheUpdateBodyAreIgnoredAndNeverApplied() {
        Order before = saveOrder(DELIVERY_ORDER, FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1);

        CartApiTestResponse response = patchAsAdmin(DELIVERY_ORDER, "{\"status\":\"PROCESSING\",\"version\":0,"
                + "\"paymentStatus\":\"REFUNDED\",\"total\":\"1.00\",\"subtotal\":1,\"items\":[],"
                + "\"orderNumber\":\"CS-20991231-ZZZZZZ\",\"fulfillmentStatus\":\"DELIVERED\","
                + "\"fulfillment\":{\"method\":\"PICKUP\"},\"contact\":{\"email\":\"attacker@example.test\"},"
                + "\"createdAt\":\"2000-01-01T00:00:00Z\",\"id\":\"000000000000000000000000\"}");

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.<String>read("$.fulfillmentStatus")).isEqualTo("PROCESSING");
        assertThat(response.<String>read("$.paymentStatus")).isEqualTo("PAID");
        assertThat(response.<String>read("$.total.amount")).isEqualTo("130.00");
        Order after = orderRepository.findByOrderNumber(DELIVERY_ORDER).orElseThrow();
        assertThat(after.id()).isEqualTo(before.id());
        assertThat(after.fulfillmentStatus()).isEqualTo(OrderFulfillmentStatus.PROCESSING);
        assertThat(after.paymentStatus()).isEqualTo(OrderPaymentStatus.PAID);
        assertThat(after.total()).isEqualByComparingTo(before.total());
        assertThat(after.subtotal()).isEqualByComparingTo(before.subtotal());
        assertThat(after.items()).isEqualTo(before.items());
        assertThat(after.contact()).isEqualTo(before.contact());
        assertThat(after.fulfillment()).isEqualTo(before.fulfillment());
        assertThat(after.createdAt()).isEqualTo(before.createdAt());
        assertThat(after.version()).isEqualTo(1L);
        assertThat(orderRepository.findByOrderNumber("CS-20991231-ZZZZZZ")).isEmpty();
        assertThat(orderRepository.count()).isEqualTo(1);
    }

    @Test
    void listDetailsAndUpdatesNeverLogCustomerDataOrSecrets(CapturedOutput output) {
        saveOrder(DELIVERY_ORDER, FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1);
        saveOrder(PICKUP_ORDER, FulfillmentMethod.PICKUP, OrderFulfillmentStatus.NEW, DEC_2);

        assertThat(getAsAdmin(ORDERS_PATH).status()).isEqualTo(200);
        assertThat(getAsAdmin(ORDERS_PATH + "/" + DELIVERY_ORDER).status()).isEqualTo(200);
        assertThat(patchAsAdmin(DELIVERY_ORDER, "{\"status\":\"PROCESSING\",\"version\":0}").status()).isEqualTo(200);
        assertThat(patchAsAdmin(DELIVERY_ORDER, "{\"status\":\"PROCESSING\",\"version\":0}").status()).isEqualTo(409);
        assertThat(patchAsAdmin(PICKUP_ORDER, "{\"status\":\"PICKED_UP\",\"version\":0}").status()).isEqualTo(409);
        assertThat(getAsAdmin(ORDERS_PATH + "/CS-20261209-ZZZZZZ").status()).isEqualTo(404);

        assertThat(output.getAll())
                .contains("Order " + DELIVERY_ORDER + " fulfillment status changed from NEW to PROCESSING by admin "
                        + admin.id())
                .contains("Fulfillment status update of order " + DELIVERY_ORDER + " by admin " + admin.id()
                        + " rejected: the order was changed concurrently")
                .contains("Fulfillment status update of order " + PICKUP_ORDER + " by admin " + admin.id()
                        + " rejected: NEW to PICKED_UP is not allowed")
                .doesNotContain("Dana Levi")
                .doesNotContain("dana@example.test")
                .doesNotContain("+972501234567")
                .doesNotContain("Dizengoff")
                .doesNotContain("secret-access-token-hash")
                .doesNotContain("mock-payment-" + DELIVERY_ORDER)
                .doesNotContain(admin.email())
                .doesNotContain(adminToken);
    }

    @Test
    void ordersStoredBeforeTheNewStatusesExistedAreListedShownAndUpdatable() {
        mongoTemplate.getCollection("orders").insertOne(legacyOrderDocument());

        CartApiTestResponse list = getAsAdmin(ORDERS_PATH);
        CartApiTestResponse details = getAsAdmin(ORDERS_PATH + "/" + DELIVERY_ORDER);
        CartApiTestResponse update = patchAsAdmin(DELIVERY_ORDER, "{\"status\":\"PROCESSING\",\"version\":0}");

        assertThat(list.status()).isEqualTo(200);
        assertThat(list.<List<String>>read("$.items[*].orderNumber")).containsExactly(DELIVERY_ORDER);
        assertThat(list.<String>read("$.items[0].fulfillmentStatus")).isEqualTo("NEW");
        assertThat(list.<Integer>read("$.items[0].itemCount")).isEqualTo(2);
        assertThat(details.status()).isEqualTo(200);
        assertThat(details.<Integer>read("$.version")).isZero();
        assertThat(details.<List<String>>read("$.allowedNextStatuses")).containsExactly("PROCESSING");
        assertThat(details.<String>read("$.items[0].productName")).isEqualTo("Oxford Shirt");
        assertThat(update.status()).isEqualTo(200);
        assertThat(update.<String>read("$.fulfillmentStatus")).isEqualTo("PROCESSING");
        Document stored = mongoTemplate.getCollection("orders").find(new Document("orderNumber", DELIVERY_ORDER)).first();
        assertThat(stored).isNotNull();
        assertThat(stored.getString("fulfillmentStatus")).isEqualTo("PROCESSING");
        assertThat(stored.getString("paymentStatus")).isEqualTo("PAID");
        assertThat(stored.get("total")).isEqualTo(new Decimal128(new BigDecimal("130.00")));
        assertThat(stored.getString("accessTokenHash")).isEqualTo("legacy-access-token-hash");
    }

    private static Document legacyOrderDocument() {
        Date createdAt = Date.from(DEC_1);
        Document item = new Document("productId", new ObjectId(AdminOrderTestDocuments.SHIRT_PRODUCT_ID))
                .append("variantId", new ObjectId(AdminOrderTestDocuments.SHIRT_VARIANT_ID))
                .append("sku", "SHIRT-M-BLUE")
                .append("productName", new Document("en", "Oxford Shirt"))
                .append("productSlug", "oxford-shirt")
                .append("image", new Document("url", "/img/shirt-blue.svg").append("alt", new Document("en", "Blue shirt"))
                        .append("color", "blue"))
                .append("size", "M")
                .append("color", new Document("code", "blue").append("name", new Document("en", "Blue"))
                        .append("hexCode", "#0000FF"))
                .append("quantity", 2)
                .append("unitPrice", new Decimal128(new BigDecimal("50.00")))
                .append("lineTotal", new Decimal128(new BigDecimal("100.00")));
        Document address = new Document("city", "Tel Aviv").append("street", "Dizengoff").append("houseNumber", "10")
                .append("postalCode", "6100000");
        return new Document("orderNumber", DELIVERY_ORDER)
                .append("checkoutPaymentId", "legacy-checkout-payment")
                .append("contact", new Document("fullName", "Dana Levi").append("email", "dana@example.test")
                        .append("phone", "+972501234567"))
                .append("fulfillment", new Document("method", "DELIVERY").append("address", address)
                        .append("fee", new Decimal128(new BigDecimal("30.00"))))
                .append("items", List.of(item))
                .append("subtotal", new Decimal128(new BigDecimal("100.00")))
                .append("discountTotal", new Decimal128(new BigDecimal("0.00")))
                .append("deliveryFee", new Decimal128(new BigDecimal("30.00")))
                .append("total", new Decimal128(new BigDecimal("130.00")))
                .append("currency", "ILS")
                .append("paymentStatus", "PAID")
                .append("fulfillmentStatus", "NEW")
                .append("provider", "mock")
                .append("providerPaymentId", "mock-legacy")
                .append("accessTokenHash", "legacy-access-token-hash")
                .append("createdAt", createdAt)
                .append("updatedAt", createdAt)
                .append("version", 0L)
                .append("_class", Order.class.getName());
    }
}
