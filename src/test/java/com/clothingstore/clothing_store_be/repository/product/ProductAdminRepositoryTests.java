package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.TestcontainersConfiguration;
import com.clothingstore.clothing_store_be.model.category.CategoryProductCount;
import com.clothingstore.clothing_store_be.model.product.Product;
import com.clothingstore.clothing_store_be.model.product.ProductDetailsUpdate;
import com.clothingstore.clothing_store_be.model.product.ProductImage;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataMongoTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class ProductAdminRepositoryTests {

    private static final String COLLECTION = "products";
    private static final Instant CREATED = Instant.parse("2026-01-10T00:00:00Z");
    private static final Instant EDITED = Instant.parse("2026-12-19T10:00:00Z");

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private ProductRepository productRepository;

    private final ObjectId topsId = new ObjectId();
    private final ObjectId archiveId = new ObjectId();
    private final ObjectId shirtId = new ObjectId();

    @BeforeEach
    void seed() {
        mongoTemplate.getCollection(COLLECTION).deleteMany(new Document());
        mongoTemplate.getCollection(COLLECTION).insertMany(List.of(
                product(shirtId, "oxford-shirt", topsId, true),
                product(new ObjectId(), "linen-shirt", topsId, false),
                product(new ObjectId(), "old-shirt", archiveId, false)));
    }

    private static Document product(ObjectId id, String slug, ObjectId categoryId, boolean active) {
        return new Document("_id", id).append("slug", slug).append("name", new Document("en", slug))
                .append("categoryId", categoryId).append("images", List.of())
                .append("basePrice", new Decimal128(new BigDecimal("100.00"))).append("active", active)
                .append("featured", false).append("createdAt", Date.from(CREATED))
                .append("updatedAt", Date.from(CREATED));
    }

    private Document stored() {
        return mongoTemplate.getCollection(COLLECTION).find(new Document("_id", shirtId)).first();
    }

    private ProductDetailsUpdate detailsUpdate(ObjectId categoryId, String salePrice) {
        return new ProductDetailsUpdate(Map.of("en", "Renamed"), null, categoryId.toHexString(), null,
                List.of(new ProductImage("/images/catalog/renamed.svg", null, "navy")), new BigDecimal("150.00"),
                salePrice == null ? null : new BigDecimal(salePrice), true, EDITED);
    }

    @Test
    void updateProductDetailsSetsTheEditedFieldsAndKeepsSlugStatusAndCreation() {
        Optional<Product> updated = productRepository.updateProductDetails(shirtId.toHexString(),
                detailsUpdate(archiveId, "99.90"));

        assertThat(updated).hasValueSatisfying(product -> {
            assertThat(product.slug()).isEqualTo("oxford-shirt");
            assertThat(product.active()).isTrue();
            assertThat(product.featured()).isTrue();
            assertThat(product.name()).containsExactlyEntriesOf(Map.of("en", "Renamed"));
            assertThat(product.categoryId()).isEqualTo(archiveId.toHexString());
            assertThat(product.basePrice()).isEqualByComparingTo("150.00");
            assertThat(product.salePrice()).isEqualByComparingTo("99.90");
            assertThat(product.images()).extracting(ProductImage::url).containsExactly("/images/catalog/renamed.svg");
        });
        Document stored = stored();
        assertThat(stored.get("categoryId")).isEqualTo(archiveId);
        assertThat(stored.get("basePrice")).isInstanceOf(Decimal128.class);
        assertThat(stored.get("salePrice")).isInstanceOf(Decimal128.class);
        assertThat(stored.getDate("createdAt")).isEqualTo(Date.from(CREATED));
        assertThat(stored.getDate("updatedAt")).isEqualTo(Date.from(EDITED));
    }

    @Test
    void updateProductDetailsClearsAnOmittedSalePrice() {
        productRepository.updateProductDetails(shirtId.toHexString(), detailsUpdate(topsId, "99.90"));

        productRepository.updateProductDetails(shirtId.toHexString(), detailsUpdate(topsId, null));

        assertThat(stored().get("salePrice")).isNull();
    }

    @Test
    void updatesOfAnUnknownProductReturnEmptyAndCreateNothing() {
        String unknownId = new ObjectId().toHexString();

        assertThat(productRepository.updateProductDetails(unknownId, detailsUpdate(topsId, null))).isEmpty();
        assertThat(productRepository.updateProductActive(unknownId, true, EDITED)).isEmpty();
        assertThat(mongoTemplate.getCollection(COLLECTION).countDocuments()).isEqualTo(3);
    }

    @Test
    void updateProductActiveFlipsOnlyTheStatus() {
        Optional<Product> updated = productRepository.updateProductActive(shirtId.toHexString(), false, EDITED);

        assertThat(updated).hasValueSatisfying(product -> {
            assertThat(product.active()).isFalse();
            assertThat(product.name()).containsExactlyEntriesOf(Map.of("en", "oxford-shirt"));
            assertThat(product.updatedAt()).isEqualTo(EDITED);
        });
    }

    @Test
    void countProductsByCategoryCountsAllAndActiveProducts() {
        List<CategoryProductCount> counts = productRepository.countProductsByCategory();

        assertThat(counts).containsExactlyInAnyOrder(
                new CategoryProductCount(topsId.toHexString(), 2, 1),
                new CategoryProductCount(archiveId.toHexString(), 1, 0));
        assertThat(productRepository.existsByCategoryIdAndActiveTrue(topsId.toHexString())).isTrue();
        assertThat(productRepository.existsByCategoryIdAndActiveTrue(archiveId.toHexString())).isFalse();
    }
}
