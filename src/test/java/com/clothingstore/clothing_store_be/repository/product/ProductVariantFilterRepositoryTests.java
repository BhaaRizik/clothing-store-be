package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.TestcontainersConfiguration;
import com.clothingstore.clothing_store_be.config.I18nPropertiesTestConfiguration;
import com.clothingstore.clothing_store_be.model.product.ProductColor;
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
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataMongoTest
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, I18nPropertiesTestConfiguration.class})
class ProductVariantFilterRepositoryTests {

    private static final Date CREATED = Date.from(Instant.parse("2026-06-01T00:00:00Z"));

    private static final ObjectId SHIRT = new ObjectId("6b0000000000000000000b01");
    private static final ObjectId TEE = new ObjectId("6b0000000000000000000b02");
    private static final ObjectId SCARF = new ObjectId("6b0000000000000000000b03");
    private static final ObjectId SOLD_OUT_JACKET = new ObjectId("6b0000000000000000000b04");

    private static final ProductColor WHITE = new ProductColor("white",
            Map.of("en", "White", "he", "לבן", "ar", "أبيض"), "#FFFFFF");
    private static final ProductColor NAVY = new ProductColor("navy", Map.of("en", "Navy", "he", "כחול כהה"),
            "#1F2A44");
    private static final ProductColor RED = new ProductColor("red", Map.of("en", "Red"), "#C0392B");
    private static final ProductColor BLUE = new ProductColor("blue", Map.of("en", "Blue"), "#2E86C1");
    private static final ProductColor MULTICOLOR = new ProductColor("multicolor", Map.of("en", "Multicolor"), null);
    private static final ProductColor YELLOW = new ProductColor("yellow", Map.of("en", "Yellow"), "#F1C40F");
    private static final ProductColor GREY = new ProductColor("grey", Map.of("en", "Grey"), "#808080");

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @BeforeEach
    void seed() {
        mongoTemplate.getCollection("product_variants").deleteMany(new Document());
        mongoTemplate.getCollection("product_variants").insertMany(List.of(
                variant(SHIRT, "SHIRT-M-WHT", "M", WHITE, 5, true),
                variant(SHIRT, "SHIRT-L-NVY", "L", NAVY, 3, true),
                variant(SHIRT, "SHIRT-S-WHT", "S", WHITE, 0, true),
                variant(SHIRT, "SHIRT-XL-YLW", "XL", YELLOW, 4, false),
                variant(TEE, "TEE-M-RED", "M", RED, 1, true),
                variant(TEE, "TEE-L-BLU", "L", BLUE, 2, true),
                variant(TEE, "TEE-XS-GRY", "XS", GREY, -1, true),
                variant(SCARF, "SCARF-NOSIZE-MULTI", null, MULTICOLOR, 7, true),
                variant(SCARF, "SCARF-NOSIZE-NOCOLOR", null, null, 7, true),
                variant(SOLD_OUT_JACKET, "JACKET-M-WHT", "M", WHITE, 0, true),
                new Document("_id", new ObjectId()).append("productId", SOLD_OUT_JACKET).append("sku", "JACKET-BARE")
                        .append("size", "L").append("active", true)));
    }

    private static Document variant(ObjectId productId, String sku, String size, ProductColor color,
            int stockQuantity, boolean active) {
        Document colorDocument = Optional.ofNullable(color)
                .map(productColor -> new Document("code", productColor.code())
                        .append("name", new Document(Map.<String, Object>copyOf(productColor.name())))
                        .append("hexCode", productColor.hexCode()))
                .orElse(null);
        return new Document("_id", new ObjectId()).append("productId", productId).append("sku", sku)
                .append("size", size).append("color", colorDocument).append("stockQuantity", stockQuantity)
                .append("active", active).append("displayOrder", 0)
                .append("createdAt", CREATED).append("updatedAt", CREATED);
    }

    private static List<String> ids(ObjectId... productIds) {
        return Arrays.stream(productIds).map(ObjectId::toHexString).toList();
    }

    @Test
    void sizesMatchAnyAvailableVariantOfTheSelectedSizes() {
        assertThat(productVariantRepository.findProductIdsWithAvailableVariants(List.of("M"), List.of()))
                .containsExactlyInAnyOrderElementsOf(ids(SHIRT, TEE));
        assertThat(productVariantRepository.findProductIdsWithAvailableVariants(List.of("S", "L"), List.of()))
                .containsExactlyInAnyOrderElementsOf(ids(SHIRT, TEE));
    }

    @Test
    void colorsMatchAnyAvailableVariantOfTheSelectedColors() {
        assertThat(productVariantRepository.findProductIdsWithAvailableVariants(List.of(),
                List.of("red", "multicolor"))).containsExactlyInAnyOrderElementsOf(ids(TEE, SCARF));
    }

    @Test
    void sizeAndColorMustMatchOnTheSameVariant() {
        assertThat(productVariantRepository.findProductIdsWithAvailableVariants(List.of("M"), List.of("blue")))
                .isEmpty();
        assertThat(productVariantRepository.findProductIdsWithAvailableVariants(List.of("M"), List.of("navy")))
                .isEmpty();
        assertThat(productVariantRepository.findProductIdsWithAvailableVariants(List.of("L"), List.of("blue")))
                .containsExactlyElementsOf(ids(TEE));
        assertThat(productVariantRepository.findProductIdsWithAvailableVariants(List.of("M", "L"),
                List.of("white", "blue"))).containsExactlyInAnyOrderElementsOf(ids(SHIRT, TEE));
    }

    @Test
    void outOfStockNegativeStockAndInactiveVariantsNeverMatch() {
        assertThat(productVariantRepository.findProductIdsWithAvailableVariants(List.of("S"), List.of())).isEmpty();
        assertThat(productVariantRepository.findProductIdsWithAvailableVariants(List.of("XS"), List.of())).isEmpty();
        assertThat(productVariantRepository.findProductIdsWithAvailableVariants(List.of("XL"), List.of())).isEmpty();
        assertThat(productVariantRepository.findProductIdsWithAvailableVariants(List.of(), List.of("yellow", "grey")))
                .isEmpty();
    }

    @Test
    void productWithSeveralMatchingVariantsIsReturnedOnce() {
        assertThat(productVariantRepository.findProductIdsWithAvailableVariants(List.of("M", "L"), List.of()))
                .containsExactlyInAnyOrderElementsOf(ids(SHIRT, TEE))
                .doesNotHaveDuplicates();
    }

    @Test
    void availableSizesExcludeNullOutOfStockAndInactiveVariants() {
        assertThat(productVariantRepository.findAvailableSizes(ids(SHIRT, TEE, SCARF, SOLD_OUT_JACKET)))
                .containsExactlyInAnyOrder("M", "L")
                .doesNotContainNull();
    }

    @Test
    void availableSizesAreScopedToTheGivenProducts() {
        assertThat(productVariantRepository.findAvailableSizes(ids(SHIRT))).containsExactlyInAnyOrder("M", "L");
        assertThat(productVariantRepository.findAvailableSizes(ids(SCARF))).isEmpty();
        assertThat(productVariantRepository.findAvailableSizes(ids(SOLD_OUT_JACKET))).isEmpty();
    }

    @Test
    void availableSizesIgnoreMalformedAndUnknownProductIds() {
        assertThat(productVariantRepository.findAvailableSizes(List.of("not-an-id", new ObjectId().toHexString())))
                .isEmpty();
        assertThat(productVariantRepository.findAvailableSizes(List.of())).isEmpty();
    }

    @Test
    void availableColorsAreDistinctByCodeWithLocalizedNamesAndHexCode() {
        assertThat(productVariantRepository.findAvailableColors(ids(SHIRT, TEE, SCARF, SOLD_OUT_JACKET)))
                .containsExactlyInAnyOrder(WHITE, NAVY, RED, BLUE, MULTICOLOR);
    }

    @Test
    void availableColorsAreScopedToTheGivenProducts() {
        assertThat(productVariantRepository.findAvailableColors(ids(TEE))).containsExactlyInAnyOrder(RED, BLUE);
        assertThat(productVariantRepository.findAvailableColors(ids(SOLD_OUT_JACKET))).isEmpty();
        assertThat(productVariantRepository.findAvailableColors(List.of())).isEmpty();
    }
}
