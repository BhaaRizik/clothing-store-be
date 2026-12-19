package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.TestcontainersConfiguration;
import com.clothingstore.clothing_store_be.config.I18nPropertiesTestConfiguration;
import com.clothingstore.clothing_store_be.constants.CartConstants;
import com.clothingstore.clothing_store_be.model.product.Product;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DataMongoTest
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, I18nPropertiesTestConfiguration.class})
class ProductAvailabilityRepositoryTests {

    private static final Date CREATED = Date.from(Instant.parse("2026-01-10T00:00:00Z"));

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    private final ObjectId activeProductId = new ObjectId();
    private final ObjectId inactiveProductId = new ObjectId();
    private final ObjectId availableVariantId = new ObjectId();
    private final ObjectId lastUnitVariantId = new ObjectId();
    private final ObjectId inactiveVariantId = new ObjectId();
    private final ObjectId soldOutVariantId = new ObjectId();
    private final ObjectId negativeStockVariantId = new ObjectId();
    private final ObjectId nullStockVariantId = new ObjectId();
    private final ObjectId nullActiveVariantId = new ObjectId();
    private final ObjectId missingFieldsVariantId = new ObjectId();

    @BeforeEach
    void seed() {
        mongoTemplate.getCollection("products").deleteMany(new Document());
        mongoTemplate.getCollection("product_variants").deleteMany(new Document());
        mongoTemplate.getCollection("products").insertMany(List.of(
                product(activeProductId, "active-shirt", true),
                product(inactiveProductId, "retired-shirt", false)));
        mongoTemplate.getCollection("product_variants").insertMany(List.of(
                variant(availableVariantId, "AVAILABLE", 4, true),
                variant(lastUnitVariantId, "LAST-UNIT", 1, true),
                variant(inactiveVariantId, "INACTIVE", 4, false),
                variant(soldOutVariantId, "SOLD-OUT", 0, true),
                variant(negativeStockVariantId, "NEGATIVE", -2, true),
                variant(nullStockVariantId, "NULL-STOCK", null, true),
                variant(nullActiveVariantId, "NULL-ACTIVE", 4, null),
                new Document("_id", missingFieldsVariantId).append("productId", activeProductId)
                        .append("sku", "MISSING-FIELDS")));
    }

    private static Document product(ObjectId id, String slug, boolean active) {
        return new Document("_id", id).append("slug", slug).append("name", new Document("en", slug))
                .append("active", active).append("featured", false)
                .append("createdAt", CREATED).append("updatedAt", CREATED);
    }

    private Document variant(ObjectId id, String sku, Integer stockQuantity, Boolean active) {
        return new Document("_id", id).append("productId", activeProductId).append("sku", sku)
                .append("stockQuantity", stockQuantity).append("active", active).append("displayOrder", 0)
                .append("createdAt", CREATED).append("updatedAt", CREATED);
    }

    private boolean isFoundAsAvailable(ObjectId variantId) {
        return productVariantRepository.findByIdAndActiveTrueAndStockQuantityGreaterThan(variantId.toHexString(),
                CartConstants.AVAILABLE_STOCK_EXCLUSIVE_MINIMUM).isPresent();
    }

    @Test
    void findsActiveVariantsWithPositiveStock() {
        assertThat(productVariantRepository.findByIdAndActiveTrueAndStockQuantityGreaterThan(
                availableVariantId.toHexString(), CartConstants.AVAILABLE_STOCK_EXCLUSIVE_MINIMUM))
                .map(ProductVariant::sku)
                .contains("AVAILABLE");
        assertThat(isFoundAsAvailable(lastUnitVariantId)).isTrue();
    }

    @Test
    void doesNotFindUnavailableVariants() {
        Map<String, ObjectId> unavailableVariants = Map.of(
                "inactive", inactiveVariantId,
                "stock 0", soldOutVariantId,
                "negative stock", negativeStockVariantId,
                "null stock", nullStockVariantId,
                "null active", nullActiveVariantId,
                "missing stock and active", missingFieldsVariantId,
                "unknown id", new ObjectId());

        unavailableVariants.forEach((description, variantId) ->
                assertThat(isFoundAsAvailable(variantId)).as(description).isFalse());
    }

    @Test
    void findsActiveProductById() {
        assertThat(productRepository.findByIdAndActiveTrue(activeProductId.toHexString()))
                .map(Product::slug)
                .contains("active-shirt");
    }

    @Test
    void doesNotFindInactiveOrUnknownProductsById() {
        assertThat(productRepository.findByIdAndActiveTrue(inactiveProductId.toHexString())).isEmpty();
        assertThat(productRepository.findByIdAndActiveTrue(new ObjectId().toHexString())).isEmpty();
    }
}
