package com.clothingstore.clothing_store_be;

import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import com.clothingstore.clothing_store_be.model.order.Order;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import com.clothingstore.clothing_store_be.model.order.OrderPaymentStatus;
import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.order.OrderRepository;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexInfo;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AdminOrderApiIntegrationTests {

    private static final String ORDERS_PATH = "/api/v1/admin/orders";
    private static final String JSON = "application/json";
    private static final Instant DEC_1 = Instant.parse("2026-12-01T09:00:00Z");
    private static final Instant DEC_2 = Instant.parse("2026-12-02T09:00:00Z");
    private static final Instant DEC_3 = Instant.parse("2026-12-03T09:00:00Z");
    private static final Instant DEC_4 = Instant.parse("2026-12-04T09:00:00Z");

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
    private String adminToken;

    @BeforeEach
    void resetOrdersAndSignInAdmin() {
        mongoTemplate.getCollection("orders").deleteMany(new Document());
        mongoTemplate.getCollection("users").deleteMany(new Document());
        fixtures = new AdminApiTestFixtures(port, userRepository, jwtEncoder);
        String adminId = fixtures.saveUser(fixtures.uniqueEmail(), UserRole.ADMIN, true).id();
        adminToken = fixtures.validToken(adminId, List.of(AdminApiTestFixtures.ADMIN_ROLE));
    }

    private Order saveOrder(String orderNumber, FulfillmentMethod method, OrderFulfillmentStatus status,
            Instant createdAt, String total) {
        return orderRepository.insert(AdminOrderTestDocuments.order(orderNumber, method, status, createdAt, total, null));
    }

    private void saveFourOrders() {
        saveOrder("CS-20261201-AAAAAA", FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1, "130.00");
        saveOrder("CS-20261202-BBBBBB", FulfillmentMethod.PICKUP, OrderFulfillmentStatus.NEW, DEC_2, "100.00");
        saveOrder("CS-20261203-CCCCCC", FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.SHIPPED, DEC_3, "230.00");
        saveOrder("CS-20261204-DDDDDD", FulfillmentMethod.PICKUP, OrderFulfillmentStatus.READY_FOR_PICKUP, DEC_4, "90.00");
    }

    private CartApiTestResponse getAsAdmin(String pathAndQuery, String... extraHeaders) {
        String[] headers = new String[extraHeaders.length + 2];
        headers[0] = AdminApiTestFixtures.AUTHORIZATION;
        headers[1] = AdminApiTestFixtures.BEARER + adminToken;
        System.arraycopy(extraHeaders, 0, headers, 2, extraHeaders.length);
        return fixtures.send("GET", pathAndQuery, null, null, headers);
    }

    private CartApiTestResponse updateStatus(String orderNumber, String status, long version) {
        return fixtures.send("PATCH", ORDERS_PATH + "/" + orderNumber + "/fulfillment-status", JSON,
                "{\"status\":\"" + status + "\",\"version\":" + version + "}",
                AdminApiTestFixtures.AUTHORIZATION, AdminApiTestFixtures.BEARER + adminToken);
    }

    private static List<String> orderNumbers(CartApiTestResponse response) {
        return response.read("$.items[*].orderNumber");
    }

    @Test
    void listIsPaginatedNewestFirstByDefault() {
        saveFourOrders();

        CartApiTestResponse firstPage = getAsAdmin(ORDERS_PATH + "?size=3");
        CartApiTestResponse secondPage = getAsAdmin(ORDERS_PATH + "?size=3&page=1");

        assertThat(firstPage.status()).isEqualTo(200);
        assertThat(firstPage.header("Cache-Control")).contains("no-store");
        assertThat(orderNumbers(firstPage))
                .containsExactly("CS-20261204-DDDDDD", "CS-20261203-CCCCCC", "CS-20261202-BBBBBB");
        assertThat(firstPage.<Integer>read("$.page")).isZero();
        assertThat(firstPage.<Integer>read("$.size")).isEqualTo(3);
        assertThat(firstPage.<Integer>read("$.totalItems")).isEqualTo(4);
        assertThat(firstPage.<Integer>read("$.totalPages")).isEqualTo(2);
        assertThat(orderNumbers(secondPage)).containsExactly("CS-20261201-AAAAAA");
        assertThat(getAsAdmin(ORDERS_PATH).<Integer>read("$.size")).isEqualTo(20);
    }

    @Test
    void summaryShowsTheContactNameOnlyWithItemCountAndTotal() {
        saveOrder("CS-20261201-AAAAAA", FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1, "130.00");

        CartApiTestResponse response = getAsAdmin(ORDERS_PATH);

        assertThat(response.<String>read("$.items[0].orderNumber")).isEqualTo("CS-20261201-AAAAAA");
        assertThat(response.<String>read("$.items[0].createdAt")).isEqualTo("2026-12-01T09:00:00Z");
        assertThat(response.<String>read("$.items[0].contactName")).isEqualTo("Dana Levi");
        assertThat(response.<String>read("$.items[0].fulfillmentMethod")).isEqualTo("DELIVERY");
        assertThat(response.<Integer>read("$.items[0].itemCount")).isEqualTo(3);
        assertThat(response.<String>read("$.items[0].total.amount")).isEqualTo("130.00");
        assertThat(response.<String>read("$.items[0].total.currency")).isEqualTo("ILS");
        assertThat(response.<String>read("$.items[0].paymentStatus")).isEqualTo("PAID");
        assertThat(response.<String>read("$.items[0].fulfillmentStatus")).isEqualTo("NEW");
        assertThat(response.body()).doesNotContain("dana@example.test").doesNotContain("+972501234567")
                .doesNotContain("Dizengoff").doesNotContain("accessTokenHash").doesNotContain("checkout-");
    }

    @Test
    void listSortsByDateAndTotalInBothDirections() {
        saveFourOrders();

        assertThat(orderNumbers(getAsAdmin(ORDERS_PATH + "?sort=oldest"))).containsExactly(
                "CS-20261201-AAAAAA", "CS-20261202-BBBBBB", "CS-20261203-CCCCCC", "CS-20261204-DDDDDD");
        assertThat(orderNumbers(getAsAdmin(ORDERS_PATH + "?sort=total_desc"))).containsExactly(
                "CS-20261203-CCCCCC", "CS-20261201-AAAAAA", "CS-20261202-BBBBBB", "CS-20261204-DDDDDD");
        assertThat(orderNumbers(getAsAdmin(ORDERS_PATH + "?sort=total_asc"))).containsExactly(
                "CS-20261204-DDDDDD", "CS-20261202-BBBBBB", "CS-20261201-AAAAAA", "CS-20261203-CCCCCC");
    }

    @Test
    void ordersCreatedAtTheSameInstantKeepAStableOrderAcrossPages() {
        Order first = saveOrder("CS-20261201-AAAAAA", FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1, "10.00");
        Order second = saveOrder("CS-20261201-BBBBBB", FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1, "10.00");
        Order third = saveOrder("CS-20261201-CCCCCC", FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1, "10.00");
        List<String> newestFirstById = Stream.of(first, second, third)
                .sorted(Comparator.comparing(Order::id).reversed())
                .map(Order::orderNumber)
                .toList();

        List<String> pagedOrderNumbers = Stream.of(0, 1, 2)
                .flatMap(page -> orderNumbers(getAsAdmin(ORDERS_PATH + "?size=1&page=" + page)).stream())
                .toList();

        assertThat(pagedOrderNumbers).isEqualTo(newestFirstById);
    }

    @Test
    void listFiltersByStatusMethodOrderNumberAndCreatedRange() {
        saveFourOrders();

        assertThat(orderNumbers(getAsAdmin(ORDERS_PATH + "?fulfillmentStatus=NEW")))
                .containsExactly("CS-20261202-BBBBBB", "CS-20261201-AAAAAA");
        assertThat(orderNumbers(getAsAdmin(ORDERS_PATH + "?fulfillmentMethod=PICKUP")))
                .containsExactly("CS-20261204-DDDDDD", "CS-20261202-BBBBBB");
        assertThat(orderNumbers(getAsAdmin(ORDERS_PATH + "?fulfillmentStatus=NEW&fulfillmentMethod=DELIVERY")))
                .containsExactly("CS-20261201-AAAAAA");
        assertThat(orderNumbers(getAsAdmin(ORDERS_PATH + "?orderNumber=CS-20261203-CCCCCC")))
                .containsExactly("CS-20261203-CCCCCC");
        assertThat(orderNumbers(getAsAdmin(ORDERS_PATH
                + "?createdFrom=2026-12-02T09:00:00Z&createdTo=2026-12-04T09:00:00Z")))
                .containsExactly("CS-20261203-CCCCCC", "CS-20261202-BBBBBB");
        assertThat(orderNumbers(getAsAdmin(ORDERS_PATH + "?createdFrom=2026-12-03T00:00:00Z")))
                .containsExactly("CS-20261204-DDDDDD", "CS-20261203-CCCCCC");
        assertThat(orderNumbers(getAsAdmin(ORDERS_PATH + "?createdTo=2026-12-02T09:00:00Z")))
                .containsExactly("CS-20261201-AAAAAA");
    }

    @Test
    void listWithoutMatchesIsAnEmptyPage() {
        saveFourOrders();

        CartApiTestResponse filtered = getAsAdmin(ORDERS_PATH + "?fulfillmentStatus=DELIVERED");
        mongoTemplate.getCollection("orders").deleteMany(new Document());
        CartApiTestResponse empty = getAsAdmin(ORDERS_PATH);

        for (CartApiTestResponse response : List.of(filtered, empty)) {
            assertThat(response.status()).isEqualTo(200);
            assertThat(response.<List<Object>>read("$.items")).isEmpty();
            assertThat(response.<Integer>read("$.totalItems")).isZero();
            assertThat(response.<Integer>read("$.totalPages")).isZero();
        }
    }

    @Test
    void invalidListParametersAreValidationErrors() {
        for (String query : List.of("?sort=price_asc", "?fulfillmentStatus=CANCELLED", "?size=101", "?page=10001",
                "?createdFrom=2026-12-02T00:00:00Z&createdTo=2026-12-01T00:00:00Z", "?orderNumber=123",
                "?createdTo=tomorrow")) {
            CartApiTestResponse response = getAsAdmin(ORDERS_PATH + query);
            assertThat(response.status()).as(query).isEqualTo(400);
            assertThat(response.header("Content-Type")).startsWith(AdminApiTestFixtures.PROBLEM_JSON);
            assertThat(response.<String>read("$.code")).isEqualTo("VALIDATION_ERROR");
        }
    }

    @Test
    void detailsShowTheSnapshotsInTheRequestedLanguageWithoutInternalFields() {
        saveOrder("CS-20261201-AAAAAA", FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1, "130.00");

        CartApiTestResponse response = getAsAdmin(ORDERS_PATH + "/CS-20261201-AAAAAA", "Accept-Language", "he");

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.header("Cache-Control")).contains("no-store");
        assertThat(response.<String>read("$.orderNumber")).isEqualTo("CS-20261201-AAAAAA");
        assertThat(response.<String>read("$.createdAt")).isEqualTo("2026-12-01T09:00:00Z");
        assertThat(response.<String>read("$.updatedAt")).isEqualTo("2026-12-01T09:00:00Z");
        assertThat(response.<Integer>read("$.version")).isZero();
        assertThat(response.<String>read("$.contact.fullName")).isEqualTo("Dana Levi");
        assertThat(response.<String>read("$.contact.email")).isEqualTo("dana@example.test");
        assertThat(response.<String>read("$.contact.phone")).isEqualTo("+972501234567");
        assertThat(response.<String>read("$.fulfillment.method")).isEqualTo("DELIVERY");
        assertThat(response.<String>read("$.fulfillment.address.street")).isEqualTo("Dizengoff");
        assertThat(response.<String>read("$.items[0].variantId")).isEqualTo(AdminOrderTestDocuments.SHIRT_VARIANT_ID);
        assertThat(response.<String>read("$.items[0].productId")).isEqualTo(AdminOrderTestDocuments.SHIRT_PRODUCT_ID);
        assertThat(response.<String>read("$.items[0].productSlug")).isEqualTo("oxford-shirt");
        assertThat(response.<String>read("$.items[0].productName")).isEqualTo("חולצת אוקספורד");
        assertThat(response.<String>read("$.items[0].sku")).isEqualTo("SHIRT-M-BLUE");
        assertThat(response.<String>read("$.items[0].image.url")).isEqualTo("/img/shirt-blue.svg");
        assertThat(response.<String>read("$.items[0].size")).isEqualTo("M");
        assertThat(response.<String>read("$.items[0].color.name")).isEqualTo("כחול");
        assertThat(response.<Integer>read("$.items[0].quantity")).isEqualTo(2);
        assertThat(response.<String>read("$.items[0].unitPrice.amount")).isEqualTo("40.00");
        assertThat(response.<String>read("$.items[0].lineTotal.amount")).isEqualTo("80.00");
        assertThat(response.<String>read("$.items[1].productName")).isEqualTo("Wool Scarf");
        assertThat(response.<String>read("$.subtotal.amount")).isEqualTo("100.00");
        assertThat(response.<String>read("$.discountTotal.amount")).isEqualTo("0.00");
        assertThat(response.<String>read("$.deliveryFee.amount")).isEqualTo("30.00");
        assertThat(response.<String>read("$.total.amount")).isEqualTo("130.00");
        assertThat(response.<String>read("$.paymentStatus")).isEqualTo("PAID");
        assertThat(response.<String>read("$.fulfillmentStatus")).isEqualTo("NEW");
        assertThat(response.<String>read("$.payment.provider")).isEqualTo("mock");
        assertThat(response.<String>read("$.payment.providerPaymentId")).isEqualTo("mock-payment-CS-20261201-AAAAAA");
        assertThat(response.<List<String>>read("$.allowedNextStatuses")).containsExactly("PROCESSING");
        assertThat(response.body()).doesNotContain("\"id\"").doesNotContain("checkoutPaymentId")
                .doesNotContain("checkout-").doesNotContain("accessTokenHash").doesNotContain("secret-access-token-hash");
    }

    @Test
    void unknownOrderIsNotFoundAndMalformedNumberIsAValidationError() {
        CartApiTestResponse unknown = getAsAdmin(ORDERS_PATH + "/CS-20261201-ZZZZZZ");
        CartApiTestResponse malformed = getAsAdmin(ORDERS_PATH + "/CS-2026-1");

        assertThat(unknown.status()).isEqualTo(404);
        assertThat(unknown.<String>read("$.code")).isEqualTo("ORDER_NOT_FOUND");
        assertThat(malformed.status()).isEqualTo(400);
        assertThat(malformed.<String>read("$.code")).isEqualTo("VALIDATION_ERROR");
        assertThat(updateStatus("CS-20261201-ZZZZZZ", "PROCESSING", 0).<String>read("$.code"))
                .isEqualTo("ORDER_NOT_FOUND");
    }

    @Test
    void deliveryOrderMovesThroughEveryStatusToDeliveredAndThenStops() {
        saveOrder("CS-20261201-AAAAAA", FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1, "130.00");

        CartApiTestResponse processing = updateStatus("CS-20261201-AAAAAA", "PROCESSING", 0);
        CartApiTestResponse shipped = updateStatus("CS-20261201-AAAAAA", "SHIPPED", 1);
        CartApiTestResponse delivered = updateStatus("CS-20261201-AAAAAA", "DELIVERED", 2);

        assertThat(processing.status()).isEqualTo(200);
        assertThat(processing.<List<String>>read("$.allowedNextStatuses")).containsExactly("SHIPPED");
        assertThat(shipped.<List<String>>read("$.allowedNextStatuses")).containsExactly("DELIVERED");
        assertThat(delivered.status()).isEqualTo(200);
        assertThat(delivered.<String>read("$.fulfillmentStatus")).isEqualTo("DELIVERED");
        assertThat(delivered.<Integer>read("$.version")).isEqualTo(3);
        assertThat(Instant.parse(delivered.read("$.updatedAt"))).isAfter(DEC_1);
        assertThat(delivered.<List<String>>read("$.allowedNextStatuses")).isEmpty();
        assertThat(getAsAdmin(ORDERS_PATH + "/CS-20261201-AAAAAA").<String>read("$.fulfillmentStatus"))
                .isEqualTo("DELIVERED");

        CartApiTestResponse afterFinal = updateStatus("CS-20261201-AAAAAA", "SHIPPED", 3);
        assertThat(afterFinal.status()).isEqualTo(409);
        assertThat(afterFinal.<String>read("$.code")).isEqualTo("ORDER_STATUS_TRANSITION_NOT_ALLOWED");
    }

    @Test
    void pickupOrderMovesThroughEveryStatusToPickedUp() {
        saveOrder("CS-20261202-BBBBBB", FulfillmentMethod.PICKUP, OrderFulfillmentStatus.NEW, DEC_2, "100.00");

        assertThat(updateStatus("CS-20261202-BBBBBB", "PROCESSING", 0).status()).isEqualTo(200);
        assertThat(updateStatus("CS-20261202-BBBBBB", "READY_FOR_PICKUP", 1).status()).isEqualTo(200);
        CartApiTestResponse pickedUp = updateStatus("CS-20261202-BBBBBB", "PICKED_UP", 2);

        assertThat(pickedUp.status()).isEqualTo(200);
        assertThat(pickedUp.<String>read("$.fulfillmentStatus")).isEqualTo("PICKED_UP");
        assertThat(pickedUp.<List<String>>read("$.allowedNextStatuses")).isEmpty();
        assertThat(orderRepository.findByOrderNumber("CS-20261202-BBBBBB").orElseThrow().fulfillmentStatus())
                .isEqualTo(OrderFulfillmentStatus.PICKED_UP);
    }

    @Test
    void statusUpdateNeverChangesPaymentStatusItemsOrTotals() {
        Order before = saveOrder("CS-20261201-AAAAAA", FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1,
                "130.00");

        assertThat(updateStatus("CS-20261201-AAAAAA", "PROCESSING", 0).status()).isEqualTo(200);

        Order after = orderRepository.findByOrderNumber("CS-20261201-AAAAAA").orElseThrow();
        assertThat(after.paymentStatus()).isEqualTo(OrderPaymentStatus.PAID);
        assertThat(after.total()).isEqualByComparingTo(new BigDecimal("130.00"));
        assertThat(after.subtotal()).isEqualByComparingTo(before.subtotal());
        assertThat(after.deliveryFee()).isEqualByComparingTo(before.deliveryFee());
        assertThat(after.items()).isEqualTo(before.items());
        assertThat(after.contact()).isEqualTo(before.contact());
        assertThat(after.accessTokenHash()).isEqualTo(before.accessTokenHash());
        assertThat(after.checkoutPaymentId()).isEqualTo(before.checkoutPaymentId());
        assertThat(after.createdAt()).isEqualTo(before.createdAt());
        assertThat(after.version()).isEqualTo(1L);
    }

    @Test
    void disallowedTransitionAndStaleVersionLeaveTheOrderUnchanged() {
        Order before = saveOrder("CS-20261201-AAAAAA", FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1,
                "130.00");

        CartApiTestResponse skipped = updateStatus("CS-20261201-AAAAAA", "SHIPPED", 0);
        CartApiTestResponse sameStatus = updateStatus("CS-20261201-AAAAAA", "NEW", 0);
        CartApiTestResponse pickupStatus = updateStatus("CS-20261201-AAAAAA", "READY_FOR_PICKUP", 0);
        CartApiTestResponse stale = updateStatus("CS-20261201-AAAAAA", "PROCESSING", 5);

        for (CartApiTestResponse response : List.of(skipped, sameStatus, pickupStatus)) {
            assertThat(response.status()).isEqualTo(409);
            assertThat(response.header("Content-Type")).startsWith(AdminApiTestFixtures.PROBLEM_JSON);
            assertThat(response.<String>read("$.code")).isEqualTo("ORDER_STATUS_TRANSITION_NOT_ALLOWED");
        }
        assertThat(stale.status()).isEqualTo(409);
        assertThat(stale.<String>read("$.code")).isEqualTo("ORDER_CONFLICT");
        Order after = orderRepository.findByOrderNumber("CS-20261201-AAAAAA").orElseThrow();
        assertThat(after.fulfillmentStatus()).isEqualTo(OrderFulfillmentStatus.NEW);
        assertThat(after.version()).isEqualTo(before.version());
        assertThat(after.updatedAt()).isEqualTo(before.updatedAt());
    }

    @Test
    void secondAdminWithTheSameVersionGetsAConflict() {
        saveOrder("CS-20261201-AAAAAA", FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1, "130.00");

        CartApiTestResponse first = updateStatus("CS-20261201-AAAAAA", "PROCESSING", 0);
        CartApiTestResponse second = updateStatus("CS-20261201-AAAAAA", "PROCESSING", 0);

        assertThat(first.status()).isEqualTo(200);
        assertThat(second.status()).isEqualTo(409);
        assertThat(second.<String>read("$.code")).isEqualTo("ORDER_CONFLICT");
        assertThat(orderRepository.findByOrderNumber("CS-20261201-AAAAAA").orElseThrow().version()).isEqualTo(1L);
    }

    @Test
    void requestsWithoutAnAdminTokenAreRejected() {
        saveOrder("CS-20261201-AAAAAA", FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, DEC_1, "130.00");
        String customerId = fixtures.saveUser(fixtures.uniqueEmail(), UserRole.CUSTOMER, true).id();
        String customerToken = fixtures.validToken(customerId, List.of(AdminApiTestFixtures.ADMIN_ROLE));

        List<CartApiTestResponse> responses = List.of(
                fixtures.send("GET", ORDERS_PATH, null, null),
                fixtures.send("GET", ORDERS_PATH + "/CS-20261201-AAAAAA", null, null),
                fixtures.send("PATCH", ORDERS_PATH + "/CS-20261201-AAAAAA/fulfillment-status", JSON,
                        "{\"status\":\"PROCESSING\",\"version\":0}"),
                fixtures.send("GET", ORDERS_PATH, null, null,
                        AdminApiTestFixtures.AUTHORIZATION, AdminApiTestFixtures.BEARER + customerToken),
                fixtures.send("PATCH", ORDERS_PATH + "/CS-20261201-AAAAAA/fulfillment-status", JSON,
                        "{\"status\":\"PROCESSING\",\"version\":0}",
                        AdminApiTestFixtures.AUTHORIZATION, AdminApiTestFixtures.BEARER + customerToken));

        assertThat(responses).allSatisfy(response -> {
            assertThat(response.status()).isEqualTo(401);
            assertThat(response.header("Content-Type")).startsWith(AdminApiTestFixtures.PROBLEM_JSON);
            assertThat(response.<String>read("$.code")).isEqualTo("AUTHENTICATION_REQUIRED");
            assertThat(response.body()).doesNotContain("Dana Levi");
        });
        assertThat(orderRepository.findByOrderNumber("CS-20261201-AAAAAA").orElseThrow().fulfillmentStatus())
                .isEqualTo(OrderFulfillmentStatus.NEW);
    }

    @Test
    void listIndexesExist() {
        assertThat(mongoTemplate.indexOps(Order.class).getIndexInfo()).extracting(IndexInfo::getName)
                .contains("ix_orders_created_at_id", "ix_orders_fulfillment_status_created_at");
    }
}
