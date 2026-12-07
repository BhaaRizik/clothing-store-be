package com.clothingstore.clothing_store_be;

import org.bson.Document;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import static com.clothingstore.clothing_store_be.LocalizedTestDocuments.color;
import static com.clothingstore.clothing_store_be.LocalizedTestDocuments.localized;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.cors.allowed-origins=" + CheckoutPaymentApiIntegrationTests.ALLOWED_ORIGIN,
        "app.payment.provider=mock",
        "app.payment.mock.webhook-secret=" + CheckoutPaymentApiIntegrationTests.WEBHOOK_SECRET,
        "app.checkout.fulfillment.delivery.fee=30.00"})
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class CheckoutPaymentEdgeCaseApiIntegrationTests {

    private static final Date CREATED = Date.from(Instant.parse("2026-01-10T00:00:00Z"));
    private static final ObjectId CATEGORY = new ObjectId("680000000000000000000a11");
    private static final ObjectId SHIRT = new ObjectId("680000000000000000000b11");
    private static final ObjectId SHIRT_BLUE_M = new ObjectId("680000000000000000000c11");
    private static final ObjectId SHIRT_BLUE_L = new ObjectId("680000000000000000000c12");
    private static final String CARD_NUMBER = "4111111111111111";
    private static final int PARALLEL_CALLS = 8;

    @LocalServerPort
    private int port;

    @Autowired
    private MongoTemplate mongoTemplate;

    @BeforeEach
    void seed() {
        for (String collection : List.of("carts", "categories", "products", "product_variants", "checkout_payments",
                "orders", "mock_provider_payments")) {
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
        insertVariant(SHIRT_BLUE_M, "SHIRT-BLU-M", "M", 5, 1);
        insertVariant(SHIRT_BLUE_L, "SHIRT-BLU-L", "L", 5, 2);
    }

    private void insertVariant(ObjectId variantId, String sku, String size, int stock, int displayOrder) {
        mongoTemplate.getCollection("product_variants").insertOne(new Document("_id", variantId)
                .append("productId", SHIRT).append("sku", sku).append("size", size)
                .append("color", color("blue", "Blue", "#0000FF")).append("stockQuantity", stock).append("active", true)
                .append("displayOrder", displayOrder).append("createdAt", CREATED).append("updatedAt", CREATED));
    }

    private CartApiTestClient api() {
        return new CartApiTestClient(port);
    }

    private String cartWith(ObjectId variantId, int quantity) {
        String cartId = api().createCart();
        assertThat(api().addItem(cartId, variantId.toHexString(), quantity).status()).isEqualTo(200);
        return cartId;
    }

    private CartApiTestResponse quote(String cartId, String fulfillmentMethod) {
        return api().sendWithHeaders("POST", "/api/v1/checkout/quote",
                "{\"fulfillmentMethod\":\"" + fulfillmentMethod + "\"}", "X-Cart-Id", cartId);
    }

    private CartApiTestResponse startPayment(String cartId, String body) {
        return api().sendWithHeaders("POST", "/api/v1/checkout/payments", body, "X-Cart-Id", cartId);
    }

    private CartApiTestResponse startPickup(String cartId, String expectedAmount) {
        return startPayment(cartId, """
                {"contact":{"fullName":"Dana Levi","email":"dana@example.com","phone":"0501234567"},
                 "fulfillmentMethod":"PICKUP","expectedTotal":{"amount":"%s","currency":"ILS"}}
                """.formatted(expectedAmount));
    }

    private static String providerPaymentIdOf(CartApiTestResponse startedPayment) {
        String redirectUrl = startedPayment.read("$.redirectUrl");
        return redirectUrl.substring(redirectUrl.lastIndexOf('/') + 1);
    }

    private CartApiTestResponse completeMockPayment(String providerPaymentId, String outcome) {
        return api().sendWithHeaders("POST", "/api/v1/payments/mock/" + providerPaymentId + "/complete",
                "{\"outcome\":\"" + outcome + "\"}");
    }

    private CartApiTestResponse paymentStatus(CartApiTestResponse startedPayment) {
        return api().sendWithHeaders("GET", "/api/v1/checkout/payments/" + startedPayment.<String>read("$.paymentId"),
                null, "X-Checkout-Token", startedPayment.read("$.accessToken"));
    }

    private CartApiTestResponse webhook(String providerPaymentId, String eventId, String outcome) {
        String payload = "{\"eventId\":\"" + eventId + "\",\"providerPaymentId\":\"" + providerPaymentId
                + "\",\"outcome\":\"" + outcome + "\",\"occurredAt\":\"2026-12-04T10:00:00Z\"}";
        return api().sendWithHeaders("POST", "/api/v1/payments/webhooks", payload, "X-Mock-Signature", sign(payload));
    }

    private void setProviderStatus(String providerPaymentId, String status) {
        mongoTemplate.getCollection("mock_provider_payments").updateOne(new Document("_id", providerPaymentId),
                new Document("$set", new Document("status", status)));
    }

    private int stockOf(ObjectId variantId) {
        return mongoTemplate.getCollection("product_variants").find(new Document("_id", variantId)).first()
                .getInteger("stockQuantity");
    }

    private long orderCount() {
        return mongoTemplate.getCollection("orders").countDocuments();
    }

    private String allPaymentDocumentsAsJson() {
        StringBuilder json = new StringBuilder();
        for (String collection : List.of("checkout_payments", "orders", "mock_provider_payments")) {
            mongoTemplate.getCollection(collection).find().forEach(document -> json.append(document.toJson()));
        }
        return json.toString();
    }

    private static String sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(CheckoutPaymentApiIntegrationTests.WEBHOOK_SECRET.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static List<CartApiTestResponse> inParallel(List<Supplier<CartApiTestResponse>> calls) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(calls.size());
        CountDownLatch startGate = new CountDownLatch(1);
        try {
            List<Future<CartApiTestResponse>> futures = new ArrayList<>();
            for (Supplier<CartApiTestResponse> call : calls) {
                futures.add(executor.submit(() -> {
                    startGate.await();
                    return call.get();
                }));
            }
            startGate.countDown();
            List<CartApiTestResponse> responses = new ArrayList<>();
            for (Future<CartApiTestResponse> future : futures) {
                responses.add(future.get(30, TimeUnit.SECONDS));
            }
            return responses;
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void pickupQuoteHasNoDeliveryFeeAndTotalEqualsSubtotal() {
        String cartId = cartWith(SHIRT_BLUE_M, 3);

        CartApiTestResponse pickup = quote(cartId, "PICKUP");
        CartApiTestResponse delivery = quote(cartId, "DELIVERY");

        assertThat(pickup.status()).isEqualTo(200);
        assertThat(pickup.<String>read("$.subtotal.amount")).isEqualTo("120.00");
        assertThat(pickup.<String>read("$.deliveryFee.amount")).isEqualTo("0.00");
        assertThat(pickup.<String>read("$.total.amount")).isEqualTo("120.00");
        assertThat(pickup.<Integer>read("$.items[0].quantity")).isEqualTo(3);
        assertThat(delivery.<String>read("$.deliveryFee.amount")).isEqualTo("30.00");
        assertThat(delivery.<String>read("$.total.amount")).isEqualTo("150.00");
    }

    @Test
    void pickupOptionCarriesLocalizedInstructionsAndDeliveryDoesNot() {
        CartApiTestResponse options = api().sendWithHeaders("GET", "/api/v1/checkout/options", null,
                "Accept-Language", "en");

        assertThat(options.<List<String>>read("$.fulfillmentMethods[?(@.method=='PICKUP')].instructions"))
                .singleElement().asString().contains("Sarona Market, Aluf Kalman Magen St 3, Tel Aviv-Yafo");
        assertThat(options.<List<Object>>read("$.fulfillmentMethods[?(@.method=='DELIVERY')].instructions"))
                .containsOnlyNulls();
        assertThat(options.<List<String>>read("$.fulfillmentMethods[?(@.method=='PICKUP')].fee.amount"))
                .containsExactly("0.00");
    }

    @Test
    void quoteWithInsufficientOrInactiveLinesCannotPay() {
        String cartId = cartWith(SHIRT_BLUE_M, 2);
        assertThat(api().addItem(cartId, SHIRT_BLUE_L.toHexString(), 1).status()).isEqualTo(200);
        mongoTemplate.getCollection("product_variants").updateOne(new Document("_id", SHIRT_BLUE_M),
                new Document("$set", new Document("stockQuantity", 1)));

        CartApiTestResponse shortStock = quote(cartId, "PICKUP");
        mongoTemplate.getCollection("product_variants").updateOne(new Document("_id", SHIRT_BLUE_M),
                new Document("$set", new Document("stockQuantity", 5).append("active", false)));
        CartApiTestResponse inactive = quote(cartId, "PICKUP");

        assertThat(shortStock.status()).isEqualTo(200);
        assertThat(shortStock.<Boolean>read("$.canPay")).isFalse();
        assertThat(inactive.status()).isEqualTo(200);
        assertThat(inactive.<Boolean>read("$.canPay")).isFalse();
        CartApiTestResponse blocked = startPickup(cartId, inactive.read("$.total.amount"));
        assertThat(blocked.status()).isEqualTo(409);
        assertThat(blocked.<String>read("$.code")).isEqualTo("CHECKOUT_ITEMS_UNAVAILABLE");
        assertThat(blocked.<List<String>>read("$.items[*].variantId")).containsExactly(SHIRT_BLUE_M.toHexString());
        assertThat(mongoTemplate.getCollection("checkout_payments").countDocuments()).isZero();
    }

    @Test
    void emptyCartQuoteIsCartEmpty() {
        CartApiTestResponse response = quote(api().createCart(), "PICKUP");

        assertThat(response.status()).isEqualTo(409);
        assertThat(response.<String>read("$.code")).isEqualTo("CART_EMPTY");
    }

    @Test
    void pickupWithoutAddressIsAcceptedAndStoresNoAddress() {
        String cartId = cartWith(SHIRT_BLUE_M, 1);

        CartApiTestResponse started = startPickup(cartId, "40.00");

        assertThat(started.status()).isEqualTo(201);
        Document stored = mongoTemplate.getCollection("checkout_payments")
                .find(new Document("_id", started.<String>read("$.paymentId"))).first();
        assertThat(stored.get("fulfillment", Document.class).get("address")).isNull();
        assertThat(stored.get("deliveryFee", Decimal128.class).bigDecimalValue()).isEqualByComparingTo("0");
        assertThat(stored.get("total", Decimal128.class).bigDecimalValue()).isEqualByComparingTo("40.00");
    }

    @Test
    void deliveryWithoutAddressOrWithInvalidContactIsRejectedWithFieldErrors() {
        String cartId = cartWith(SHIRT_BLUE_M, 1);

        CartApiTestResponse noAddress = startPayment(cartId, """
                {"contact":{"fullName":"Dana Levi","email":"dana@example.com","phone":"0501234567"},
                 "fulfillmentMethod":"DELIVERY","expectedTotal":{"amount":"70.00","currency":"ILS"}}
                """);
        CartApiTestResponse badFields = startPayment(cartId, """
                {"contact":{"fullName":"","email":"not-an-email","phone":"abc"},
                 "fulfillmentMethod":"DELIVERY","address":{"city":"","street":"","houseNumber":""},
                 "expectedTotal":{"amount":"70.00","currency":"ILS"}}
                """);

        assertThat(noAddress.status()).isEqualTo(400);
        assertThat(noAddress.<String>read("$.code")).isEqualTo("VALIDATION_ERROR");
        assertThat(noAddress.<List<String>>read("$.errors[*].field")).contains("address");
        assertThat(badFields.status()).isEqualTo(400);
        assertThat(badFields.<List<String>>read("$.errors[*].field")).contains("contact.fullName", "contact.email",
                "contact.phone", "address.city", "address.street", "address.houseNumber");
        assertThat(mongoTemplate.getCollection("checkout_payments").countDocuments()).isZero();
    }

    @Test
    void priceChangeBetweenQuoteAndStartIsTotalChanged() {
        String cartId = cartWith(SHIRT_BLUE_M, 2);
        String quotedTotal = quote(cartId, "DELIVERY").read("$.total.amount");
        mongoTemplate.getCollection("products").updateOne(new Document("_id", SHIRT),
                new Document("$set", new Document("salePrice", Decimal128.parse("45.00"))));

        CartApiTestResponse started = startPayment(cartId, """
                {"contact":{"fullName":"Dana Levi","email":"dana@example.com","phone":"0501234567"},
                 "fulfillmentMethod":"DELIVERY","address":{"city":"Haifa","street":"Herzl","houseNumber":"12"},
                 "expectedTotal":{"amount":"%s","currency":"ILS"}}
                """.formatted(quotedTotal));

        assertThat(quotedTotal).isEqualTo("110.00");
        assertThat(started.status()).isEqualTo(409);
        assertThat(started.<String>read("$.code")).isEqualTo("CHECKOUT_TOTAL_CHANGED");
        assertThat(started.<Map<String, String>>read("$.total")).containsEntry("amount", "120.00");
        assertThat(mongoTemplate.getCollection("mock_provider_payments").countDocuments()).isZero();
    }

    @Test
    void concurrentDuplicateSucceededWebhooksCreateExactlyOneOrder() throws Exception {
        String cartId = cartWith(SHIRT_BLUE_M, 2);
        CartApiTestResponse started = startPickup(cartId, "80.00");
        String providerPaymentId = providerPaymentIdOf(started);
        setProviderStatus(providerPaymentId, "SUCCEEDED");

        List<Supplier<CartApiTestResponse>> calls = new ArrayList<>();
        for (int call = 0; call < PARALLEL_CALLS; call++) {
            String eventId = "evt_dup_" + call;
            calls.add(() -> webhook(providerPaymentId, eventId, "SUCCEEDED"));
        }
        List<CartApiTestResponse> responses = inParallel(calls);

        assertThat(responses).extracting(CartApiTestResponse::status).containsOnly(200);
        assertThat(orderCount()).isEqualTo(1);
        assertThat(stockOf(SHIRT_BLUE_M)).isEqualTo(3);
        CartApiTestResponse status = paymentStatus(started);
        assertThat(status.<String>read("$.status")).isEqualTo("SUCCEEDED");
        assertThat(status.<String>read("$.orderAccessToken")).isNotBlank();
        assertThat(api().getCart(cartId).status()).isEqualTo(404);
    }

    @Test
    void twoPaymentsRacingForTheLastUnitsYieldOneOrderAndOneRefund() throws Exception {
        mongoTemplate.getCollection("product_variants").updateOne(new Document("_id", SHIRT_BLUE_M),
                new Document("$set", new Document("stockQuantity", 2)));
        String firstCart = cartWith(SHIRT_BLUE_M, 2);
        String secondCart = cartWith(SHIRT_BLUE_M, 2);
        CartApiTestResponse first = startPickup(firstCart, "80.00");
        CartApiTestResponse second = startPickup(secondCart, "80.00");
        assertThat(first.status()).isEqualTo(201);
        assertThat(second.status()).isEqualTo(201);

        List<CartApiTestResponse> completions = inParallel(List.of(
                () -> completeMockPayment(providerPaymentIdOf(first), "SUCCEEDED"),
                () -> completeMockPayment(providerPaymentIdOf(second), "SUCCEEDED")));

        assertThat(completions).extracting(CartApiTestResponse::status).containsOnly(200);
        List<String> statuses = List.of(paymentStatus(first).read("$.status"), paymentStatus(second).read("$.status"));
        assertThat(statuses).containsExactlyInAnyOrder("SUCCEEDED", "REFUNDED");
        assertThat(orderCount()).isEqualTo(1);
        assertThat(stockOf(SHIRT_BLUE_M)).isZero();
        String refundedCart = "REFUNDED".equals(statuses.get(0)) ? firstCart : secondCart;
        String refundedProviderId = providerPaymentIdOf("REFUNDED".equals(statuses.get(0)) ? first : second);
        assertThat(api().getCart(refundedCart).status()).isEqualTo(200);
        assertThat(mongoTemplate.getCollection("mock_provider_payments").find(new Document("_id", refundedProviderId))
                .first().getString("status")).isEqualTo("REFUNDED");
        assertThat(paymentStatus("REFUNDED".equals(statuses.get(0)) ? first : second)
                .<String>read("$.orderNumber")).isNull();
    }

    @Test
    void cancelledPaymentCreatesNoOrderAndLeavesCartAndStock() {
        String cartId = cartWith(SHIRT_BLUE_M, 2);
        CartApiTestResponse started = startPickup(cartId, "80.00");

        CartApiTestResponse completion = completeMockPayment(providerPaymentIdOf(started), "CANCELLED");
        assertThat(paymentStatus(started).<String>read("$.status")).isEqualTo("CANCELLED");
        CartApiTestResponse lateSuccess = webhook(providerPaymentIdOf(started), "evt_late", "SUCCEEDED");

        assertThat(completion.status()).isEqualTo(200);
        assertThat(lateSuccess.status()).isEqualTo(200);
        CartApiTestResponse status = paymentStatus(started);
        assertThat(status.<String>read("$.status")).isIn("CANCELLED", "REFUNDED");
        assertThat(status.<String>read("$.orderNumber")).isNull();
        assertThat(status.<String>read("$.orderAccessToken")).isNull();
        assertThat(orderCount()).isZero();
        assertThat(stockOf(SHIRT_BLUE_M)).isEqualTo(5);
        assertThat(api().getCart(cartId).<Integer>read("$.items[0].quantity")).isEqualTo(2);
    }

    @Test
    void failedPaymentIsNotTurnedIntoAnOrderByALaterSuccessWebhook() {
        String cartId = cartWith(SHIRT_BLUE_M, 1);
        CartApiTestResponse started = startPickup(cartId, "40.00");

        completeMockPayment(providerPaymentIdOf(started), "FAILED");
        assertThat(paymentStatus(started).<String>read("$.status")).isEqualTo("FAILED");
        webhook(providerPaymentIdOf(started), "evt_after_fail", "SUCCEEDED");

        assertThat(paymentStatus(started).<String>read("$.status")).isIn("FAILED", "REFUNDED");
        assertThat(orderCount()).isZero();
        assertThat(stockOf(SHIRT_BLUE_M)).isEqualTo(5);
    }

    @Test
    void statusPollReconcilesAMissedSuccessWebhook() {
        String cartId = cartWith(SHIRT_BLUE_M, 2);
        CartApiTestResponse started = startPickup(cartId, "80.00");
        setProviderStatus(providerPaymentIdOf(started), "SUCCEEDED");

        CartApiTestResponse status = paymentStatus(started);
        CartApiTestResponse polledAgain = paymentStatus(started);

        assertThat(status.<String>read("$.status")).isEqualTo("SUCCEEDED");
        assertThat(status.<String>read("$.orderNumber")).isNotBlank();
        assertThat(polledAgain.<String>read("$.orderNumber")).isEqualTo(status.<String>read("$.orderNumber"));
        assertThat(orderCount()).isEqualTo(1);
        assertThat(stockOf(SHIRT_BLUE_M)).isEqualTo(3);
        assertThat(api().getCart(cartId).status()).isEqualTo(404);
        CartApiTestResponse order = api().sendWithHeaders("GET", "/api/v1/orders/" + status.<String>read("$.orderNumber"),
                null, "X-Order-Token", status.read("$.orderAccessToken"));
        assertThat(order.status()).isEqualTo(200);
    }

    @Test
    void statusPollReconcilesAMissedCancellation() {
        String cartId = cartWith(SHIRT_BLUE_M, 1);
        CartApiTestResponse started = startPickup(cartId, "40.00");
        setProviderStatus(providerPaymentIdOf(started), "CANCELLED");

        assertThat(paymentStatus(started).<String>read("$.status")).isEqualTo("CANCELLED");
        assertThat(orderCount()).isZero();
        assertThat(api().getCart(cartId).status()).isEqualTo(200);
    }

    @Test
    void successArrivingAfterThePaymentExpiredIsRefundedWithoutAnOrder() {
        String cartId = cartWith(SHIRT_BLUE_M, 2);
        CartApiTestResponse started = startPickup(cartId, "80.00");
        String providerPaymentId = providerPaymentIdOf(started);
        mongoTemplate.getCollection("checkout_payments").updateOne(
                new Document("_id", started.<String>read("$.paymentId")),
                new Document("$set", new Document("expiresAt", Date.from(Instant.parse("2026-01-01T00:00:00Z")))));
        assertThat(paymentStatus(started).<String>read("$.status")).isEqualTo("EXPIRED");
        setProviderStatus(providerPaymentId, "SUCCEEDED");

        CartApiTestResponse lateSuccess = webhook(providerPaymentId, "evt_after_expiry", "SUCCEEDED");

        assertThat(lateSuccess.status()).isEqualTo(200);
        CartApiTestResponse status = paymentStatus(started);
        assertThat(status.<String>read("$.status")).isEqualTo("REFUNDED");
        assertThat(status.<String>read("$.orderAccessToken")).isNull();
        assertThat(mongoTemplate.getCollection("mock_provider_payments").find(new Document("_id", providerPaymentId))
                .first().getString("status")).isEqualTo("REFUNDED");
        assertThat(orderCount()).isZero();
        assertThat(stockOf(SHIRT_BLUE_M)).isEqualTo(5);
        assertThat(api().getCart(cartId).status()).isEqualTo(200);
    }

    @Test
    void providerAmountDifferentFromTheCheckoutTotalNeverCreatesAnOrder() {
        String cartId = cartWith(SHIRT_BLUE_M, 2);
        CartApiTestResponse started = startPickup(cartId, "80.00");
        String providerPaymentId = providerPaymentIdOf(started);
        mongoTemplate.getCollection("mock_provider_payments").updateOne(new Document("_id", providerPaymentId),
                new Document("$set", new Document("amount", Decimal128.parse("1.00")).append("status", "SUCCEEDED")));

        CartApiTestResponse webhookResponse = webhook(providerPaymentId, "evt_tampered", "SUCCEEDED");

        assertThat(webhookResponse.status()).isEqualTo(200);
        assertThat(paymentStatus(started).<String>read("$.status")).isNotEqualTo("SUCCEEDED");
        assertThat(orderCount()).isZero();
        assertThat(stockOf(SHIRT_BLUE_M)).isEqualTo(5);
        assertThat(api().getCart(cartId).status()).isEqualTo(200);
    }

    @Test
    void webhookForAnUnknownProviderPaymentIsAcknowledgedWithoutEffect() {
        CartApiTestResponse response = webhook("mock_unknown", "evt_unknown", "SUCCEEDED");

        assertThat(response.status()).isEqualTo(200);
        assertThat(orderCount()).isZero();
    }

    @Test
    void unsignedWebhookIsRejected() {
        CartApiTestResponse response = api().sendWithHeaders("POST", "/api/v1/payments/webhooks",
                "{\"eventId\":\"e\",\"providerPaymentId\":\"mock_x\",\"outcome\":\"SUCCEEDED\"}");

        assertThat(response.status()).isEqualTo(401);
        assertThat(response.<String>read("$.code")).isEqualTo("INVALID_PAYMENT_SIGNATURE");
    }

    @Test
    void pickupOrderViewExposesOnlyTheContractFields() {
        String cartId = cartWith(SHIRT_BLUE_M, 1);
        CartApiTestResponse started = startPayment(cartId, """
                {"contact":{"fullName":"Dana Levi","email":"dana@example.com","phone":"0501234567"},
                 "fulfillmentMethod":"PICKUP","address":{"city":"Haifa","street":"Herzl","houseNumber":"12"},
                 "expectedTotal":{"amount":"40.00","currency":"ILS"}}
                """);
        completeMockPayment(providerPaymentIdOf(started), "SUCCEEDED");
        CartApiTestResponse status = paymentStatus(started);

        CartApiTestResponse order = api().sendWithHeaders("GET", "/api/v1/orders/" + status.<String>read("$.orderNumber"),
                null, "X-Order-Token", status.read("$.orderAccessToken"), "Accept-Language", "en");

        assertThat(order.status()).isEqualTo(200);
        assertThat(order.body()).doesNotContain("dana@example.com", "0501234567", "Herzl", "Haifa", "accessToken",
                "providerPaymentId", "SHIRT-BLU-M");
        assertThat(order.<String>read("$.fulfillment.method")).isEqualTo("PICKUP");
        assertThat(order.<Object>read("$.fulfillment.address")).isNull();
        assertThat(order.<String>read("$.fulfillment.pickupInstructions")).contains("Sarona Market, Aluf Kalman Magen St 3, Tel Aviv-Yafo");
        assertThat(order.<String>read("$.deliveryFee.amount")).isEqualTo("0.00");
        assertThat(order.<String>read("$.total.amount")).isEqualTo("40.00");
        assertThat(order.<String>read("$.subtotal.amount")).isEqualTo("40.00");
        assertThat(order.<Map<String, Object>>read("$")).containsOnlyKeys("orderNumber", "createdAt", "items",
                "subtotal", "deliveryFee", "total", "fulfillment", "contactName", "paymentStatus");
    }

    @Test
    void orderRequiresItsOwnTokenAndUnknownOrMalformedNumbersAreNotFound() {
        String cartId = cartWith(SHIRT_BLUE_M, 1);
        CartApiTestResponse started = startPickup(cartId, "40.00");
        completeMockPayment(providerPaymentIdOf(started), "SUCCEEDED");
        CartApiTestResponse status = paymentStatus(started);
        String orderNumber = status.read("$.orderNumber");

        CartApiTestResponse bare = api().sendWithHeaders("GET", "/api/v1/orders/" + orderNumber, null);
        CartApiTestResponse blank = api().sendWithHeaders("GET", "/api/v1/orders/" + orderNumber, null,
                "X-Order-Token", " ");
        CartApiTestResponse unknown = api().sendWithHeaders("GET", "/api/v1/orders/CS-20261204-ABCDEF", null,
                "X-Order-Token", status.read("$.orderAccessToken"));
        CartApiTestResponse malformed = api().sendWithHeaders("GET", "/api/v1/orders/not-an-order", null,
                "X-Order-Token", status.read("$.orderAccessToken"));

        assertThat(bare.status()).isIn(400, 404);
        assertThat(bare.body()).doesNotContain("contactName", "Dana Levi");
        assertThat(blank.status()).isIn(400, 404);
        assertThat(unknown.status()).isEqualTo(404);
        assertThat(unknown.<String>read("$.code")).isEqualTo("ORDER_NOT_FOUND");
        assertThat(malformed.status()).isEqualTo(404);
        assertThat(malformed.<String>read("$.code")).isEqualTo("ORDER_NOT_FOUND");
    }

    @Test
    void orderTokenIsStoredOnlyAsAHashOnTheOrder() {
        String cartId = cartWith(SHIRT_BLUE_M, 1);
        CartApiTestResponse started = startPickup(cartId, "40.00");
        completeMockPayment(providerPaymentIdOf(started), "SUCCEEDED");
        String orderToken = paymentStatus(started).read("$.orderAccessToken");

        Document order = mongoTemplate.getCollection("orders").find().first();

        assertThat(order.getString("accessTokenHash")).hasSize(64).isNotEqualTo(orderToken);
        assertThat(order.toJson()).doesNotContain(orderToken);
        assertThat(order.toJson()).doesNotContain(started.<String>read("$.accessToken"));
    }

    @Test
    void cardDataSentByAClientIsNeverPersisted() {
        String cartId = cartWith(SHIRT_BLUE_M, 1);
        CartApiTestResponse started = startPayment(cartId, """
                {"contact":{"fullName":"Dana Levi","email":"dana@example.com","phone":"0501234567"},
                 "fulfillmentMethod":"PICKUP","expectedTotal":{"amount":"40.00","currency":"ILS"},
                 "cardNumber":"%s","cvv":"123","card":{"number":"%s","expiry":"12/30"}}
                """.formatted(CARD_NUMBER, CARD_NUMBER));
        assertThat(started.status()).isEqualTo(201);

        api().sendWithHeaders("POST", "/api/v1/payments/mock/" + providerPaymentIdOf(started) + "/complete",
                "{\"outcome\":\"SUCCEEDED\",\"cardNumber\":\"" + CARD_NUMBER + "\",\"cvv\":\"123\"}");

        String persisted = allPaymentDocumentsAsJson();
        assertThat(orderCount()).isEqualTo(1);
        assertThat(persisted).doesNotContain(CARD_NUMBER).doesNotContainIgnoringCase("cvv")
                .doesNotContainIgnoringCase("cardNumber").doesNotContainIgnoringCase("\"card\"")
                .doesNotContainIgnoringCase("expiry");
    }
}
