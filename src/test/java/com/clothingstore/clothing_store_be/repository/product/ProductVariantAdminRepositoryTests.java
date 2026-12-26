package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.TestcontainersConfiguration;
import com.clothingstore.clothing_store_be.model.product.ProductColor;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import com.clothingstore.clothing_store_be.model.product.ProductVariantDetailsUpdate;
import com.clothingstore.clothing_store_be.model.product.ProductVariantStats;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataMongoTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class ProductVariantAdminRepositoryTests {

    private static final String COLLECTION = "product_variants";
    private static final String OPTIONS_INDEX = "uk_product_variants_product_size_color";
    private static final Instant CREATED = Instant.parse("2026-01-10T00:00:00Z");
    private static final Instant EDITED = Instant.parse("2026-12-19T10:00:00Z");

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    private final ObjectId shirtId = new ObjectId();
    private final ObjectId dressId = new ObjectId();
    private final ObjectId shirtMediumId = new ObjectId();
    private final ObjectId shirtOneSizeId = new ObjectId();
    private final ObjectId dressMediumId = new ObjectId();

    @BeforeEach
    void seed() {
        mongoTemplate.getCollection(COLLECTION).deleteMany(new Document());
        mongoTemplate.getCollection(COLLECTION).insertMany(List.of(
                variant(shirtMediumId, shirtId, "SHIRT-NVY-M", "M", "navy", 10, true),
                variant(new ObjectId(), shirtId, "SHIRT-NVY-L", "L", "navy", 4, false),
                variant(shirtOneSizeId, shirtId, "SHIRT-WHT", null, "white", 2, true),
                variant(dressMediumId, dressId, "DRESS-NVY-M", "M", "navy", 1, true)));
    }

    private static Document variant(ObjectId id, ObjectId productId, String sku, String size, String colorCode,
            int stockQuantity, boolean active) {
        Document variant = new Document("_id", id).append("productId", productId).append("sku", sku)
                .append("color", new Document("code", colorCode).append("name", new Document("en", colorCode)))
                .append("stockQuantity", stockQuantity).append("active", active).append("displayOrder", 0)
                .append("createdAt", Date.from(CREATED)).append("updatedAt", Date.from(CREATED));
        return size == null ? variant : variant.append("size", size);
    }

    private Document stored(ObjectId id) {
        return mongoTemplate.getCollection(COLLECTION).find(new Document("_id", id)).first();
    }

    private static ProductVariantDetailsUpdate detailsUpdate(String sku, String size, String colorCode,
            int displayOrder) {
        return new ProductVariantDetailsUpdate(sku, size, new ProductColor(colorCode, Map.of("en", colorCode), "#FFFFFF"),
                displayOrder, EDITED);
    }

    @Test
    void setStockIfUnchangedWritesTheNewStockWhenTheExpectedValueMatches() {
        Optional<ProductVariant> updated = productVariantRepository.setStockIfUnchanged(shirtId.toHexString(),
                shirtMediumId.toHexString(), 10, 25, EDITED);

        assertThat(updated).hasValueSatisfying(variant -> {
            assertThat(variant.stockQuantity()).isEqualTo(25);
            assertThat(variant.updatedAt()).isEqualTo(EDITED);
            assertThat(variant.sku()).isEqualTo("SHIRT-NVY-M");
            assertThat(variant.active()).isTrue();
        });
        assertThat(stored(shirtMediumId).getInteger("stockQuantity")).isEqualTo(25);
    }

    @Test
    void setStockIfUnchangedDoesNothingWhenTheStockChangedMeanwhile() {
        assertThat(productVariantRepository.decrementStockIfAvailable(shirtMediumId.toHexString(), 3, EDITED)).isTrue();

        Optional<ProductVariant> updated = productVariantRepository.setStockIfUnchanged(shirtId.toHexString(),
                shirtMediumId.toHexString(), 10, 25, EDITED);

        assertThat(updated).isEmpty();
        assertThat(stored(shirtMediumId).getInteger("stockQuantity")).isEqualTo(7);
    }

    @Test
    void setStockIfUnchangedIgnoresAVariantOfAnotherProduct() {
        Optional<ProductVariant> updated = productVariantRepository.setStockIfUnchanged(shirtId.toHexString(),
                dressMediumId.toHexString(), 1, 50, EDITED);

        assertThat(updated).isEmpty();
        assertThat(stored(dressMediumId).getInteger("stockQuantity")).isEqualTo(1);
    }

    @Test
    void checkoutDecrementStillWorksAfterAnAdminStockSet() {
        productVariantRepository.setStockIfUnchanged(shirtId.toHexString(), shirtMediumId.toHexString(), 10, 3, EDITED);

        assertThat(productVariantRepository.decrementStockIfAvailable(shirtMediumId.toHexString(), 3, EDITED)).isTrue();
        assertThat(productVariantRepository.decrementStockIfAvailable(shirtMediumId.toHexString(), 1, EDITED)).isFalse();
        assertThat(stored(shirtMediumId).getInteger("stockQuantity")).isZero();
    }

    @Test
    void setStockToZeroKeepsTheVariantActive() {
        productVariantRepository.setStockIfUnchanged(shirtId.toHexString(), shirtMediumId.toHexString(), 10, 0, EDITED);

        assertThat(stored(shirtMediumId).getBoolean("active")).isTrue();
        assertThat(productVariantRepository.existsByProductIdAndActiveTrue(shirtId.toHexString())).isTrue();
    }

    @Test
    void updateVariantDetailsSetsOnlyTheEditedFieldsAndKeepsAConcurrentStockChange() {
        ProductVariant loadedBeforeSale = productVariantRepository.findById(shirtMediumId.toHexString()).orElseThrow();
        productVariantRepository.decrementStockIfAvailable(shirtMediumId.toHexString(), 4, EDITED);

        Optional<ProductVariant> updated = productVariantRepository.updateVariantDetails(shirtId.toHexString(),
                shirtMediumId.toHexString(), detailsUpdate("SHIRT-WHT-XL", "XL", "white", 9));

        assertThat(loadedBeforeSale.stockQuantity()).isEqualTo(10);
        assertThat(updated).hasValueSatisfying(variant -> {
            assertThat(variant.sku()).isEqualTo("SHIRT-WHT-XL");
            assertThat(variant.size()).isEqualTo("XL");
            assertThat(variant.color().code()).isEqualTo("white");
            assertThat(variant.displayOrder()).isEqualTo(9);
            assertThat(variant.stockQuantity()).isEqualTo(6);
            assertThat(variant.active()).isTrue();
        });
        Document stored = stored(shirtMediumId);
        assertThat(stored.getInteger("stockQuantity")).isEqualTo(6);
        assertThat(stored.get("productId")).isEqualTo(shirtId);
        assertThat(stored.getDate("createdAt")).isEqualTo(Date.from(CREATED));
        assertThat(stored.getDate("updatedAt")).isEqualTo(Date.from(EDITED));
    }

    @Test
    void updateVariantDetailsCanClearTheSize() {
        productVariantRepository.updateVariantDetails(shirtId.toHexString(), shirtMediumId.toHexString(),
                detailsUpdate("SHIRT-NVY", null, "navy", 0));

        assertThat(stored(shirtMediumId).get("size")).isNull();
        assertThat(productVariantRepository.existsVariantWithOptions(shirtId.toHexString(), Optional.empty(), "navy",
                Optional.empty())).isTrue();
    }

    @Test
    void updateVariantDetailsIgnoresAVariantOfAnotherProduct() {
        Optional<ProductVariant> updated = productVariantRepository.updateVariantDetails(shirtId.toHexString(),
                dressMediumId.toHexString(), detailsUpdate("HIJACKED", "S", "red", 1));

        assertThat(updated).isEmpty();
        assertThat(stored(dressMediumId).getString("sku")).isEqualTo("DRESS-NVY-M");
    }

    @Test
    void updateVariantDetailsToAnExistingSkuIsRejectedByTheUniqueIndex() {
        assertThatThrownBy(() -> productVariantRepository.updateVariantDetails(shirtId.toHexString(),
                shirtMediumId.toHexString(), detailsUpdate("DRESS-NVY-M", "M", "navy", 0)))
                .isInstanceOf(DuplicateKeyException.class);
        assertThat(stored(shirtMediumId).getString("sku")).isEqualTo("SHIRT-NVY-M");
    }

    @Test
    void updateVariantActiveFlipsOnlyTheStatus() {
        Optional<ProductVariant> updated = productVariantRepository.updateVariantActive(shirtId.toHexString(),
                shirtMediumId.toHexString(), false, EDITED);

        assertThat(updated).hasValueSatisfying(variant -> assertThat(variant.active()).isFalse());
        Document stored = stored(shirtMediumId);
        assertThat(stored.getInteger("stockQuantity")).isEqualTo(10);
        assertThat(stored.getString("sku")).isEqualTo("SHIRT-NVY-M");
        assertThat(productVariantRepository.updateVariantActive(dressId.toHexString(), shirtMediumId.toHexString(),
                true, EDITED)).isEmpty();
    }

    @Test
    void existsVariantWithOptionsMatchesSizeAndColorWithinTheProduct() {
        String shirt = shirtId.toHexString();

        assertThat(productVariantRepository.existsVariantWithOptions(shirt, Optional.of("M"), "navy", Optional.empty()))
                .isTrue();
        assertThat(productVariantRepository.existsVariantWithOptions(shirt, Optional.of("L"), "navy", Optional.empty()))
                .isTrue();
        assertThat(productVariantRepository.existsVariantWithOptions(shirt, Optional.of("M"), "white", Optional.empty()))
                .isFalse();
        assertThat(productVariantRepository.existsVariantWithOptions(shirt, Optional.of("S"), "navy", Optional.empty()))
                .isFalse();
        assertThat(productVariantRepository.existsVariantWithOptions(new ObjectId().toHexString(), Optional.of("M"),
                "navy", Optional.empty())).isFalse();
    }

    @Test
    void existsVariantWithOptionsTreatsAMissingSizeAsOneSize() {
        String shirt = shirtId.toHexString();

        assertThat(productVariantRepository.existsVariantWithOptions(shirt, Optional.empty(), "white", Optional.empty()))
                .isTrue();
        assertThat(productVariantRepository.existsVariantWithOptions(shirt, Optional.empty(), "navy", Optional.empty()))
                .isFalse();
    }

    @Test
    void existsVariantWithOptionsExcludesTheEditedVariant() {
        String shirt = shirtId.toHexString();

        assertThat(productVariantRepository.existsVariantWithOptions(shirt, Optional.of("M"), "navy",
                Optional.of(shirtMediumId.toHexString()))).isFalse();
        assertThat(productVariantRepository.existsVariantWithOptions(shirt, Optional.empty(), "white",
                Optional.of(shirtMediumId.toHexString()))).isTrue();
    }

    @Test
    void findVariantStatsCountsEveryVariantAndSumsTheStock() {
        List<ProductVariantStats> stats = productVariantRepository.findVariantStats(
                List.of(shirtId.toHexString(), dressId.toHexString(), "not-an-object-id"));

        assertThat(stats).containsExactlyInAnyOrder(
                new ProductVariantStats(shirtId.toHexString(), 3, 16),
                new ProductVariantStats(dressId.toHexString(), 1, 1));
    }

    @Test
    void existsBySkuAndIdNotIgnoresTheVariantItself() {
        assertThat(productVariantRepository.existsBySkuAndIdNot("SHIRT-NVY-M", shirtMediumId.toHexString())).isFalse();
        assertThat(productVariantRepository.existsBySkuAndIdNot("SHIRT-NVY-M", dressMediumId.toHexString())).isTrue();
        assertThat(productVariantRepository.findByIdAndProductId(dressMediumId.toHexString(), shirtId.toHexString()))
                .isEmpty();
    }

    @Test
    void secondVariantWithTheSameProductSizeAndColorViolatesTheOptionsIndex() {
        assertThatThrownBy(() -> mongoTemplate.getCollection(COLLECTION)
                .insertOne(variant(new ObjectId(), shirtId, "SHIRT-NVY-M-COPY", "M", "navy", 1, false)))
                .hasMessageContaining(OPTIONS_INDEX);
        assertThatThrownBy(() -> productVariantRepository.insert(new ProductVariant(null, shirtId.toHexString(),
                "SHIRT-NVY-M-COPY", "M", new ProductColor("navy", Map.of("en", "Navy"), null), 1, true, 1, EDITED,
                EDITED)))
                .isInstanceOf(DuplicateKeyException.class)
                .hasMessageContaining(OPTIONS_INDEX);
        assertThat(mongoTemplate.getCollection(COLLECTION).countDocuments()).isEqualTo(4);
    }

    @Test
    void twoVariantsWithoutASizeAndTheSameColorViolateTheOptionsIndex() {
        assertThatThrownBy(() -> productVariantRepository.insert(new ProductVariant(null, shirtId.toHexString(),
                "SHIRT-WHT-COPY", null, new ProductColor("white", Map.of("en", "White"), null), 1, true, 1, EDITED,
                EDITED)))
                .isInstanceOf(DuplicateKeyException.class)
                .hasMessageContaining(OPTIONS_INDEX);
    }

    @Test
    void editingAVariantOntoAnotherVariantsOptionsViolatesTheOptionsIndex() {
        assertThatThrownBy(() -> productVariantRepository.updateVariantDetails(shirtId.toHexString(),
                shirtOneSizeId.toHexString(), detailsUpdate("SHIRT-WHT", "M", "navy", 0)))
                .isInstanceOf(DuplicateKeyException.class)
                .hasMessageContaining(OPTIONS_INDEX);
        assertThat(stored(shirtOneSizeId).get("color", Document.class).getString("code")).isEqualTo("white");
    }

    @Test
    void sameSizeAndColorOnAnotherProductOrAnotherColorIsAllowedByTheOptionsIndex() {
        productVariantRepository.insert(new ProductVariant(null, new ObjectId().toHexString(), "OTHER-NVY-M", "M",
                new ProductColor("navy", Map.of("en", "Navy"), null), 1, true, 0, EDITED, EDITED));
        productVariantRepository.insert(new ProductVariant(null, shirtId.toHexString(), "SHIRT-RED-M", "M",
                new ProductColor("red", Map.of("en", "Red"), null), 1, true, 0, EDITED, EDITED));

        assertThat(mongoTemplate.getCollection(COLLECTION).countDocuments()).isEqualTo(6);
    }

    @Test
    void declaresTheUniqueOptionsIndex() {
        assertThat(mongoTemplate.indexOps(ProductVariant.class).getIndexInfo())
                .filteredOn(index -> index.getName().equals(OPTIONS_INDEX))
                .singleElement()
                .satisfies(index -> {
                    assertThat(index.isUnique()).isTrue();
                    assertThat(index.getIndexFields()).extracting(field -> field.getKey())
                            .containsExactly("productId", "size", "color.code");
                });
    }

    @Test
    void setStockIfUnchangedWithExpectedZeroMatchesAMissingOrNullStock() {
        ObjectId missingStockId = new ObjectId();
        ObjectId nullStockId = new ObjectId();
        Document missingStock = variant(missingStockId, dressId, "DRESS-RED-M", "M", "red", 0, true);
        missingStock.remove("stockQuantity");
        Document nullStock = variant(nullStockId, dressId, "DRESS-RED-L", "L", "red", 0, true);
        nullStock.put("stockQuantity", null);
        mongoTemplate.getCollection(COLLECTION).insertMany(List.of(missingStock, nullStock));

        assertThat(productVariantRepository.setStockIfUnchanged(dressId.toHexString(), missingStockId.toHexString(), 5,
                9, EDITED)).isEmpty();
        assertThat(productVariantRepository.setStockIfUnchanged(dressId.toHexString(), missingStockId.toHexString(), 0,
                9, EDITED)).hasValueSatisfying(variant -> assertThat(variant.stockQuantity()).isEqualTo(9));
        assertThat(productVariantRepository.setStockIfUnchanged(dressId.toHexString(), nullStockId.toHexString(), 0,
                4, EDITED)).hasValueSatisfying(variant -> assertThat(variant.stockQuantity()).isEqualTo(4));
        assertThat(productVariantRepository.setStockIfUnchanged(dressId.toHexString(), dressMediumId.toHexString(), 0,
                7, EDITED)).isEmpty();
        assertThat(stored(dressMediumId).getInteger("stockQuantity")).isEqualTo(1);
    }
}
