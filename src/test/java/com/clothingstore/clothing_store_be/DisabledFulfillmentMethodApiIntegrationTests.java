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

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static com.clothingstore.clothing_store_be.LocalizedTestDocuments.color;
import static com.clothingstore.clothing_store_be.LocalizedTestDocuments.localized;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.payment.provider=mock",
        "app.checkout.fulfillment.delivery.enabled=false"})
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class DisabledFulfillmentMethodApiIntegrationTests {

    private static final Date CREATED = Date.from(Instant.parse("2026-01-10T00:00:00Z"));
    private static final ObjectId CATEGORY = new ObjectId("680000000000000000000a31");
    private static final ObjectId SHIRT = new ObjectId("680000000000000000000b31");
    private static final ObjectId SHIRT_BLUE_M = new ObjectId("680000000000000000000c31");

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

    private String cartWithOneShirt() {
        String cartId = api().createCart();
        assertThat(api().addItem(cartId, SHIRT_BLUE_M.toHexString(), 1).status()).isEqualTo(200);
        return cartId;
    }

    @Test
    void onlyEnabledMethodsAreOffered() {
        CartApiTestResponse options = api().sendWithHeaders("GET", "/api/v1/checkout/options", null);

        assertThat(options.status()).isEqualTo(200);
        assertThat(options.<List<String>>read("$.fulfillmentMethods[*].method")).containsExactly("PICKUP");
    }

    @Test
    void disabledMethodIsRejectedOnQuoteAndPaymentStart() {
        String cartId = cartWithOneShirt();

        CartApiTestResponse quote = api().sendWithHeaders("POST", "/api/v1/checkout/quote",
                "{\"fulfillmentMethod\":\"DELIVERY\"}", "X-Cart-Id", cartId);
        CartApiTestResponse started = api().sendWithHeaders("POST", "/api/v1/checkout/payments", """
                {"contact":{"fullName":"Dana Levi","email":"dana@example.com","phone":"0501234567"},
                 "fulfillmentMethod":"DELIVERY","address":{"city":"Haifa","street":"Herzl","houseNumber":"12"},
                 "expectedTotal":{"amount":"50.00","currency":"ILS"}}
                """, "X-Cart-Id", cartId);

        assertThat(quote.status()).isEqualTo(400);
        assertThat(quote.<String>read("$.code")).isEqualTo("VALIDATION_ERROR");
        assertThat(quote.<List<String>>read("$.errors[*].field")).containsExactly("fulfillmentMethod");
        assertThat(started.status()).isEqualTo(400);
        assertThat(started.<List<String>>read("$.errors[*].field")).contains("fulfillmentMethod");
        assertThat(mongoTemplate.getCollection("checkout_payments").countDocuments()).isZero();
    }

    @Test
    void enabledMethodStillWorks() {
        String cartId = cartWithOneShirt();

        CartApiTestResponse quote = api().sendWithHeaders("POST", "/api/v1/checkout/quote",
                "{\"fulfillmentMethod\":\"PICKUP\"}", "X-Cart-Id", cartId);

        assertThat(quote.status()).isEqualTo(200);
        assertThat(quote.<String>read("$.total.amount")).isEqualTo("50.00");
        assertThat(quote.<Boolean>read("$.canPay")).isTrue();
    }
}
