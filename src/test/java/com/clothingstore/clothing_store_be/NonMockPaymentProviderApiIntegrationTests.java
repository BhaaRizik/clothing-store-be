package com.clothingstore.clothing_store_be;

import com.clothingstore.clothing_store_be.service.payment.MockPaymentService;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static com.clothingstore.clothing_store_be.LocalizedTestDocuments.color;
import static com.clothingstore.clothing_store_be.LocalizedTestDocuments.localized;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.payment.provider=" + StubPaymentGateway.PROVIDER_NAME)
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, StubPaymentGatewayConfiguration.class})
class NonMockPaymentProviderApiIntegrationTests {

    private static final Date CREATED = Date.from(Instant.parse("2026-01-10T00:00:00Z"));
    private static final ObjectId CATEGORY = new ObjectId("680000000000000000000a21");
    private static final ObjectId SHIRT = new ObjectId("680000000000000000000b21");
    private static final ObjectId SHIRT_BLUE_M = new ObjectId("680000000000000000000c21");

    @LocalServerPort
    private int port;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private ApplicationContext applicationContext;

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
                .append("basePrice", Decimal128.parse("50.00")).append("images", List.of())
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

    @Test
    void mockProviderEndpointsDoNotExist() {
        CartApiTestResponse details = api().sendWithHeaders("GET", "/api/v1/payments/mock/mock_abc", null);
        CartApiTestResponse completion = api().sendWithHeaders("POST", "/api/v1/payments/mock/mock_abc/complete",
                "{\"outcome\":\"SUCCEEDED\"}");

        assertThat(details.status()).isEqualTo(404);
        assertThat(details.<String>read("$.code")).isEqualTo("ROUTE_NOT_FOUND");
        assertThat(completion.status()).isEqualTo(404);
        assertThat(completion.<String>read("$.code")).isEqualTo("ROUTE_NOT_FOUND");
        assertThat(applicationContext.getBeanNamesForType(
                MockPaymentService.class)).isEmpty();
    }

    @Test
    void checkoutUsesTheActiveProviderAndWebhooksGoThroughItsVerification() {
        String cartId = api().createCart();
        assertThat(api().addItem(cartId, SHIRT_BLUE_M.toHexString(), 1).status()).isEqualTo(200);

        CartApiTestResponse options = api().sendWithHeaders("GET", "/api/v1/checkout/options", null);
        CartApiTestResponse started = api().sendWithHeaders("POST", "/api/v1/checkout/payments", """
                {"contact":{"fullName":"Dana Levi","email":"dana@example.com","phone":"0501234567"},
                 "fulfillmentMethod":"PICKUP","expectedTotal":{"amount":"50.00","currency":"ILS"}}
                """, "X-Cart-Id", cartId);
        CartApiTestResponse webhook = api().sendWithHeaders("POST", "/api/v1/payments/webhooks",
                "{\"providerPaymentId\":\"x\",\"outcome\":\"SUCCEEDED\"}");

        assertThat(options.<String>read("$.paymentProvider")).isEqualTo(StubPaymentGateway.PROVIDER_NAME);
        assertThat(started.status()).isEqualTo(201);
        assertThat(started.<String>read("$.redirectUrl")).startsWith(StubPaymentGateway.REDIRECT_URL_PREFIX);
        assertThat(webhook.status()).isEqualTo(401);
        assertThat(mongoTemplate.getCollection("mock_provider_payments").countDocuments()).isZero();
        assertThat(mongoTemplate.getCollection("orders").countDocuments()).isZero();
    }
}
