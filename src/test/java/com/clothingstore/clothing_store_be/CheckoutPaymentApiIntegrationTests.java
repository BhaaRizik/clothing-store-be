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
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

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
class CheckoutPaymentApiIntegrationTests {

    static final String ALLOWED_ORIGIN = "https://shop.example.test";
    static final String WEBHOOK_SECRET = "integration-test-webhook-secret-for-checkout";

    private static final Date CREATED = Date.from(Instant.parse("2026-01-10T00:00:00Z"));
    private static final ObjectId CATEGORY = new ObjectId("680000000000000000000a01");
    private static final ObjectId SHIRT = new ObjectId("680000000000000000000b01");
    private static final ObjectId SHIRT_BLUE_M = new ObjectId("680000000000000000000c01");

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
        mongoTemplate.getCollection("product_variants").insertOne(new Document("_id", SHIRT_BLUE_M)
                .append("productId", SHIRT).append("sku", "SHIRT-BLU-M").append("size", "M")
                .append("color", color("blue", "Blue", "#0000FF")).append("stockQuantity", 5).append("active", true)
                .append("displayOrder", 1).append("createdAt", CREATED).append("updatedAt", CREATED));
    }

    private CartApiTestClient api() {
        return new CartApiTestClient(port);
    }

    private String cartWithTwoShirts() {
        String cartId = api().createCart();
        assertThat(api().addItem(cartId, SHIRT_BLUE_M.toHexString(), 2).status()).isEqualTo(200);
        return cartId;
    }

    private CartApiTestResponse startPayment(String cartId, String fulfillmentMethod, String expectedAmount) {
        String address = "DELIVERY".equals(fulfillmentMethod)
                ? ",\"address\":{\"city\":\"Haifa\",\"street\":\"Herzl\",\"houseNumber\":\"12\"}"
                : "";
        return api().sendWithHeaders("POST", "/api/v1/checkout/payments", """
                {"contact":{"fullName":"Dana Levi","email":"dana@example.com","phone":"0501234567"},
                 "fulfillmentMethod":"%s"%s,"expectedTotal":{"amount":"%s","currency":"ILS"}}
                """.formatted(fulfillmentMethod, address, expectedAmount), "X-Cart-Id", cartId);
    }

    private static String providerPaymentIdOf(CartApiTestResponse startedPayment) {
        String redirectUrl = startedPayment.read("$.redirectUrl");
        return redirectUrl.substring(redirectUrl.lastIndexOf('/') + 1);
    }

    private CartApiTestResponse completeMockPayment(String providerPaymentId, String outcome) {
        return api().sendWithHeaders("POST", "/api/v1/payments/mock/" + providerPaymentId + "/complete",
                "{\"outcome\":\"" + outcome + "\"}");
    }

    private CartApiTestResponse paymentStatus(String paymentId, String accessToken) {
        return api().sendWithHeaders("GET", "/api/v1/checkout/payments/" + paymentId, null,
                "X-Checkout-Token", accessToken);
    }

    private int shirtStock() {
        return mongoTemplate.getCollection("product_variants").find(new Document("_id", SHIRT_BLUE_M)).first()
                .getInteger("stockQuantity");
    }

    private static String sign(String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(WEBHOOK_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void guestCanQuotePayAndReadTheOrder() {
        String cartId = cartWithTwoShirts();

        CartApiTestResponse options = api().sendWithHeaders("GET", "/api/v1/checkout/options", null);
        assertThat(options.status()).isEqualTo(200);
        assertThat(options.<List<String>>read("$.fulfillmentMethods[*].method")).containsExactly("DELIVERY", "PICKUP");
        assertThat(options.<String>read("$.paymentProvider")).isEqualTo("mock");

        CartApiTestResponse quote = api().sendWithHeaders("POST", "/api/v1/checkout/quote",
                "{\"fulfillmentMethod\":\"DELIVERY\"}", "X-Cart-Id", cartId);
        assertThat(quote.status()).isEqualTo(200);
        assertThat(quote.<String>read("$.subtotal.amount")).isEqualTo("80.00");
        assertThat(quote.<String>read("$.deliveryFee.amount")).isEqualTo("30.00");
        assertThat(quote.<String>read("$.total.amount")).isEqualTo("110.00");
        assertThat(quote.<Boolean>read("$.canPay")).isTrue();
        assertThat(quote.<String>read("$.items[0].productName")).isEqualTo("Oxford Shirt");

        CartApiTestResponse started = startPayment(cartId, "DELIVERY", "110.00");
        assertThat(started.status()).isEqualTo(201);
        assertThat(started.header("Cache-Control")).isEqualTo("no-store");
        String paymentId = started.read("$.paymentId");
        String accessToken = started.read("$.accessToken");
        String providerPaymentId = providerPaymentIdOf(started);
        assertThat(started.<String>read("$.status")).isEqualTo("PENDING");
        assertThat(started.<String>read("$.redirectUrl"))
                .isEqualTo("http://localhost:5173/checkout/mock-payment/" + providerPaymentId);
        Document storedPayment = mongoTemplate.getCollection("checkout_payments").find(new Document("_id", paymentId))
                .first();
        assertThat(storedPayment.getString("accessTokenHash")).isNotEqualTo(accessToken).hasSize(64);
        assertThat(storedPayment.toJson()).doesNotContain(accessToken);

        assertThat(paymentStatus(paymentId, accessToken).<String>read("$.status")).isEqualTo("PENDING");
        CartApiTestResponse mockPayment = api().sendWithHeaders("GET", "/api/v1/payments/mock/" + providerPaymentId, null);
        assertThat(mockPayment.<String>read("$.amount.amount")).isEqualTo("110.00");

        CartApiTestResponse completed = completeMockPayment(providerPaymentId, "SUCCEEDED");
        assertThat(completed.status()).isEqualTo(200);
        assertThat(completed.<String>read("$.returnUrl")).isEqualTo("http://localhost:5173/checkout/result/" + paymentId);
        CartApiTestResponse completedAgain = completeMockPayment(providerPaymentId, "SUCCEEDED");
        assertThat(completedAgain.<String>read("$.returnUrl")).isEqualTo(completed.<String>read("$.returnUrl"));

        CartApiTestResponse status = paymentStatus(paymentId, accessToken);
        assertThat(status.<String>read("$.status")).isEqualTo("SUCCEEDED");
        String orderNumber = status.read("$.orderNumber");
        String orderToken = status.read("$.orderAccessToken");
        assertThat(orderNumber).matches("CS-\\d{8}-[ABCDEFGHJKLMNPQRSTUVWXYZ23456789]{6}");
        assertThat(mongoTemplate.getCollection("orders").countDocuments()).isEqualTo(1);
        assertThat(shirtStock()).isEqualTo(3);
        assertThat(api().getCart(cartId).status()).isEqualTo(404);

        CartApiTestResponse order = api().sendWithHeaders("GET", "/api/v1/orders/" + orderNumber, null,
                "X-Order-Token", orderToken, "Accept-Language", "he");
        assertThat(order.status()).isEqualTo(200);
        assertThat(order.<String>read("$.orderNumber")).isEqualTo(orderNumber);
        assertThat(order.<String>read("$.items[0].productName")).isEqualTo("חולצת אוקספורד");
        assertThat(order.<String>read("$.items[0].productSlug")).isEqualTo("oxford-shirt");
        assertThat(order.<String>read("$.items[0].image.url")).isEqualTo("/img/blue.svg");
        assertThat(order.<String>read("$.items[0].color.code")).isEqualTo("blue");
        assertThat(order.<Integer>read("$.items[0].quantity")).isEqualTo(2);
        assertThat(order.<String>read("$.items[0].unitPrice.amount")).isEqualTo("40.00");
        assertThat(order.<String>read("$.total.amount")).isEqualTo("110.00");
        assertThat(order.<String>read("$.deliveryFee.amount")).isEqualTo("30.00");
        assertThat(order.<String>read("$.fulfillment.method")).isEqualTo("DELIVERY");
        assertThat(order.<String>read("$.fulfillment.address.city")).isEqualTo("Haifa");
        assertThat(order.<String>read("$.contactName")).isEqualTo("Dana Levi");
        assertThat(order.<String>read("$.paymentStatus")).isEqualTo("PAID");
        assertThat(order.header("Cache-Control")).isEqualTo("no-store");
        assertThat(api().sendWithHeaders("GET", "/api/v1/orders/" + orderNumber, null, "X-Order-Token", accessToken)
                .<String>read("$.code")).isEqualTo("ORDER_NOT_FOUND");
        assertThat(paymentStatus(paymentId, "wrong-token").<String>read("$.code")).isEqualTo("PAYMENT_NOT_FOUND");
    }

    @Test
    void replayedWebhookIsAcknowledgedWithoutSecondOrderAndForgedOneIsRejected() throws Exception {
        String cartId = cartWithTwoShirts();
        CartApiTestResponse started = startPayment(cartId, "PICKUP", "80.00");
        String providerPaymentId = providerPaymentIdOf(started);
        completeMockPayment(providerPaymentId, "SUCCEEDED");
        String payload = "{\"eventId\":\"evt_replay\",\"providerPaymentId\":\"" + providerPaymentId
                + "\",\"outcome\":\"SUCCEEDED\",\"occurredAt\":\"2026-12-04T10:00:00Z\"}";

        CartApiTestResponse replayed = api().sendWithHeaders("POST", "/api/v1/payments/webhooks", payload,
                "X-Mock-Signature", sign(payload));
        CartApiTestResponse forged = api().sendWithHeaders("POST", "/api/v1/payments/webhooks",
                payload.replace("evt_replay", "evt_forged"), "X-Mock-Signature", sign(payload));

        assertThat(replayed.status()).isEqualTo(200);
        assertThat(forged.status()).isEqualTo(401);
        assertThat(forged.<String>read("$.code")).isEqualTo("INVALID_PAYMENT_SIGNATURE");
        assertThat(mongoTemplate.getCollection("orders").countDocuments()).isEqualTo(1);
        assertThat(shirtStock()).isEqualTo(3);
    }

    @Test
    void failedPaymentLeavesCartAndStockUntouched() {
        String cartId = cartWithTwoShirts();
        CartApiTestResponse started = startPayment(cartId, "PICKUP", "80.00");

        completeMockPayment(providerPaymentIdOf(started), "FAILED");

        CartApiTestResponse status = paymentStatus(started.read("$.paymentId"), started.read("$.accessToken"));
        assertThat(status.<String>read("$.status")).isEqualTo("FAILED");
        assertThat(status.<String>read("$.orderAccessToken")).isNull();
        assertThat(api().getCart(cartId).status()).isEqualTo(200);
        assertThat(shirtStock()).isEqualTo(5);
        assertThat(mongoTemplate.getCollection("orders").countDocuments()).isZero();
    }

    @Test
    void stockSoldOutDuringPaymentIsRefunded() {
        String cartId = cartWithTwoShirts();
        CartApiTestResponse started = startPayment(cartId, "PICKUP", "80.00");
        String providerPaymentId = providerPaymentIdOf(started);
        mongoTemplate.getCollection("product_variants").updateOne(new Document("_id", SHIRT_BLUE_M),
                new Document("$set", new Document("stockQuantity", 1)));

        completeMockPayment(providerPaymentId, "SUCCEEDED");

        assertThat(paymentStatus(started.read("$.paymentId"), started.read("$.accessToken")).<String>read("$.status"))
                .isEqualTo("REFUNDED");
        assertThat(mongoTemplate.getCollection("mock_provider_payments").find(new Document("_id", providerPaymentId))
                .first().getString("status")).isEqualTo("REFUNDED");
        assertThat(shirtStock()).isEqualTo(1);
        assertThat(mongoTemplate.getCollection("orders").countDocuments()).isZero();
        assertThat(api().getCart(cartId).status()).isEqualTo(200);
    }

    @Test
    void changedTotalAndEmptyCartAreConflicts() {
        String cartId = cartWithTwoShirts();

        CartApiTestResponse changed = startPayment(cartId, "DELIVERY", "80.00");
        assertThat(changed.status()).isEqualTo(409);
        assertThat(changed.<String>read("$.code")).isEqualTo("CHECKOUT_TOTAL_CHANGED");
        assertThat(changed.<Map<String, String>>read("$.total")).containsEntry("amount", "110.00");

        String emptyCartId = api().createCart();
        assertThat(startPayment(emptyCartId, "PICKUP", "0.00").<String>read("$.code")).isEqualTo("CART_EMPTY");
        assertThat(mongoTemplate.getCollection("checkout_payments").countDocuments()).isZero();
    }

    @Test
    void insufficientStockBlocksPaymentWithItemDetails() {
        String cartId = cartWithTwoShirts();
        mongoTemplate.getCollection("product_variants").updateOne(new Document("_id", SHIRT_BLUE_M),
                new Document("$set", new Document("stockQuantity", 1)));

        CartApiTestResponse blocked = startPayment(cartId, "PICKUP", "80.00");

        assertThat(blocked.status()).isEqualTo(409);
        assertThat(blocked.<String>read("$.code")).isEqualTo("CHECKOUT_ITEMS_UNAVAILABLE");
        assertThat(blocked.<String>read("$.items[0].variantId")).isEqualTo(SHIRT_BLUE_M.toHexString());
        assertThat(blocked.<String>read("$.items[0].status")).isEqualTo("INSUFFICIENT_STOCK");
    }

    @Test
    void expiredPaymentCannotBeCompletedAndPollsAsExpired() {
        String cartId = cartWithTwoShirts();
        CartApiTestResponse started = startPayment(cartId, "PICKUP", "80.00");
        String providerPaymentId = providerPaymentIdOf(started);
        Date past = Date.from(Instant.parse("2026-01-01T00:00:00Z"));
        mongoTemplate.getCollection("mock_provider_payments").updateOne(new Document("_id", providerPaymentId),
                new Document("$set", new Document("expiresAt", past)));
        mongoTemplate.getCollection("checkout_payments").updateOne(new Document("_id", started.<String>read("$.paymentId")),
                new Document("$set", new Document("expiresAt", past)));

        CartApiTestResponse completion = completeMockPayment(providerPaymentId, "SUCCEEDED");

        assertThat(completion.status()).isEqualTo(409);
        assertThat(completion.<String>read("$.code")).isEqualTo("PAYMENT_EXPIRED");
        assertThat(paymentStatus(started.read("$.paymentId"), started.read("$.accessToken")).<String>read("$.status"))
                .isEqualTo("EXPIRED");
    }

    @Test
    void preflightAllowsCheckoutAndOrderTokenHeaders() {
        CartApiTestResponse checkout = api().sendWithHeaders("OPTIONS", "/api/v1/checkout/payments/x", null,
                "Origin", ALLOWED_ORIGIN, "Access-Control-Request-Method", "GET",
                "Access-Control-Request-Headers", "x-checkout-token");
        CartApiTestResponse payment = api().sendWithHeaders("OPTIONS", "/api/v1/checkout/payments", null,
                "Origin", ALLOWED_ORIGIN, "Access-Control-Request-Method", "POST",
                "Access-Control-Request-Headers", "content-type,x-cart-id");
        CartApiTestResponse order = api().sendWithHeaders("OPTIONS", "/api/v1/orders/CS-20261204-ABCDEF", null,
                "Origin", ALLOWED_ORIGIN, "Access-Control-Request-Method", "GET",
                "Access-Control-Request-Headers", "x-order-token");

        assertThat(checkout.status()).isEqualTo(200);
        assertThat(checkout.header("Access-Control-Allow-Headers")).containsIgnoringCase("x-checkout-token");
        assertThat(payment.status()).isEqualTo(200);
        assertThat(payment.header("Access-Control-Allow-Methods")).contains("POST");
        assertThat(order.status()).isEqualTo(200);
        assertThat(order.header("Access-Control-Allow-Headers")).containsIgnoringCase("x-order-token");
    }
}
