package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.TestcontainersConfiguration;
import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.I18nPropertiesTestConfiguration;
import com.clothingstore.clothing_store_be.mapper.product.ProductSortMapper;
import com.clothingstore.clothing_store_be.mapper.product.ProductSortMapperImpl;
import com.clothingstore.clothing_store_be.model.product.Product;
import com.clothingstore.clothing_store_be.model.product.ProductFilter;
import com.clothingstore.clothing_store_be.model.product.ProductPriceRange;
import com.clothingstore.clothing_store_be.model.product.ProductSort;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataMongoTest
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, I18nPropertiesTestConfiguration.class})
class ProductDiscoveryRepositoryTests {

    private static final Date CREATED = Date.from(Instant.parse("2026-06-01T00:00:00Z"));
    private static final I18nProperties I18N = new I18nProperties(
            List.of(Locale.of("he"), Locale.ENGLISH, Locale.of("ar")), Locale.ENGLISH);
    private static final ProductFilter NO_FILTER = new ProductFilter(null, null, null, List.of(), List.of());
    private static final int PAGE_SIZE = 20;

    private static final ObjectId TOPS = new ObjectId("6a0000000000000000000a01");
    private static final ObjectId BOTTOMS = new ObjectId("6a0000000000000000000a02");
    private static final ObjectId SALE_SHIRT = new ObjectId("6a0000000000000000000b01");
    private static final ObjectId REGULAR_SHIRT = new ObjectId("6a0000000000000000000b02");
    private static final ObjectId CHEAP_TEE = new ObjectId("6a0000000000000000000b03");
    private static final ObjectId DEEP_SALE_TEE = new ObjectId("6a0000000000000000000b04");
    private static final ObjectId JEANS = new ObjectId("6a0000000000000000000b05");
    private static final ObjectId PANTS_WITHOUT_SALE_FIELD = new ObjectId("6a0000000000000000000b06");
    private static final ObjectId INACTIVE_SHIRT = new ObjectId("6a0000000000000000000b07");

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private ProductRepository productRepository;

    private final ProductSortMapper productSortMapper = new ProductSortMapperImpl();

    @BeforeEach
    void seed() {
        mongoTemplate.getCollection("products").deleteMany(new Document());
        mongoTemplate.getCollection("products").insertMany(List.of(
                product(SALE_SHIRT, "sale-shirt", TOPS, "Oxford Shirt", "חולצת אוקספורד", "قميص أكسفورد",
                        "Northline", "120.00", "80.00", true),
                product(REGULAR_SHIRT, "regular-shirt", TOPS, "Linen Shirt", "חולצת פשתן", "قميص كتان",
                        "Coastal", "90.00", null, true),
                product(CHEAP_TEE, "cheap-tee", TOPS, "Basic Tee", "טישרט בסיסי", "تيشيرت أساسي",
                        "Northline", "40.00", null, true),
                product(DEEP_SALE_TEE, "deep-sale-tee", TOPS, "Graphic Tee", "טישרט מודפס", "تيشيرت مطبوع",
                        "Urban", "100.00", "35.00", true),
                product(JEANS, "jeans", BOTTOMS, "Slim Jeans", "גינס צר", "جينز ضيق",
                        "Denim (Co.)", "150.00", null, true),
                product(INACTIVE_SHIRT, "inactive-shirt", TOPS, "Retired Shirt", "חולצה ישנה", "قميص قديم",
                        "Northline", "10.00", null, false)));
        Document pantsWithoutSaleField = product(PANTS_WITHOUT_SALE_FIELD, "chino-pants", BOTTOMS, "Chino Pants",
                "מכנסי צינו", "بنطال تشينو", "Coastal", "90.00", null, true);
        pantsWithoutSaleField.remove("salePrice");
        mongoTemplate.getCollection("products").insertOne(pantsWithoutSaleField);
    }

    private static Document product(ObjectId id, String slug, ObjectId categoryId, String english, String hebrew,
            String arabic, String brand, String basePrice, String salePrice, boolean active) {
        return new Document("_id", id).append("slug", slug)
                .append("name", new Document("en", english).append("he", hebrew).append("ar", arabic))
                .append("description", new Document("en", "About " + slug)).append("categoryId", categoryId)
                .append("brand", brand).append("images", List.of())
                .append("basePrice", Decimal128.parse(basePrice))
                .append("salePrice", Optional.ofNullable(salePrice).map(Decimal128::parse).orElse(null))
                .append("active", active).append("featured", false)
                .append("createdAt", CREATED).append("updatedAt", CREATED);
    }

    private Pageable pageSortedBy(ProductSort productSort) {
        return pageSortedBy(productSort, 0, PAGE_SIZE);
    }

    private Pageable pageSortedBy(ProductSort productSort, int page, int size) {
        return PageRequest.of(page, size, productSortMapper.toLocalizedSort(productSort, Locale.ENGLISH, I18N));
    }

    private static ProductFilter search(String searchTerm) {
        return new ProductFilter(searchTerm, null, null, List.of(), List.of());
    }

    private static ProductFilter priceRange(String minPrice, String maxPrice) {
        return new ProductFilter(null, Optional.ofNullable(minPrice).map(BigDecimal::new).orElse(null),
                Optional.ofNullable(maxPrice).map(BigDecimal::new).orElse(null), List.of(), List.of());
    }

    private Page<Product> find(ProductFilter productFilter, Pageable pageable) {
        return productRepository.findActiveProductsByFilters(Optional.empty(), Optional.empty(), productFilter,
                Optional.empty(), pageable);
    }

    private List<String> slugs(Page<Product> page) {
        return page.getContent().stream().map(Product::slug).toList();
    }

    @Test
    void priceAscendingOrdersByDisplayedPriceAcrossSaleAndRegularProducts() {
        Page<Product> page = find(NO_FILTER, pageSortedBy(ProductSort.PRICE_ASC));

        assertThat(slugs(page)).containsExactly("deep-sale-tee", "cheap-tee", "sale-shirt", "regular-shirt",
                "chino-pants", "jeans");
        assertThat(page.getTotalElements()).isEqualTo(6);
    }

    @Test
    void priceDescendingOrdersByDisplayedPriceAcrossSaleAndRegularProducts() {
        assertThat(slugs(find(NO_FILTER, pageSortedBy(ProductSort.PRICE_DESC))))
                .containsExactly("jeans", "regular-shirt", "chino-pants", "sale-shirt", "cheap-tee", "deep-sale-tee");
    }

    @Test
    void priceSortPaginatesWithoutDuplicatesOrGapsAcrossEqualPrices() {
        Page<Product> first = find(NO_FILTER, pageSortedBy(ProductSort.PRICE_ASC, 0, 4));
        Page<Product> second = find(NO_FILTER, pageSortedBy(ProductSort.PRICE_ASC, 1, 4));

        assertThat(slugs(first)).containsExactly("deep-sale-tee", "cheap-tee", "sale-shirt", "regular-shirt");
        assertThat(slugs(second)).containsExactly("chino-pants", "jeans");
        assertThat(first.getTotalElements()).isEqualTo(6);
        assertThat(first.getTotalPages()).isEqualTo(2);
    }

    @Test
    void priceRangeIncludesRegularProductsAndProductsWithoutSaleField() {
        assertThat(slugs(find(priceRange("40", "90"), pageSortedBy(ProductSort.PRICE_ASC))))
                .containsExactly("cheap-tee", "sale-shirt", "regular-shirt", "chino-pants");
    }

    @Test
    void priceRangeAppliesToSalePriceInsteadOfBasePrice() {
        assertThat(slugs(find(priceRange("85", "130"), pageSortedBy(ProductSort.PRICE_ASC))))
                .containsExactly("regular-shirt", "chino-pants");
    }

    @Test
    void priceRangeWithOnlyOneBound() {
        assertThat(slugs(find(priceRange("90", null), pageSortedBy(ProductSort.PRICE_ASC))))
                .containsExactly("regular-shirt", "chino-pants", "jeans");
        assertThat(slugs(find(priceRange(null, "40.00"), pageSortedBy(ProductSort.PRICE_ASC))))
                .containsExactly("deep-sale-tee", "cheap-tee");
    }

    @Test
    void totalElementsCountsTheFilteredProductsNotThePage() {
        Page<Product> page = find(priceRange("40", "90"), pageSortedBy(ProductSort.PRICE_ASC, 0, 1));

        assertThat(slugs(page)).containsExactly("cheap-tee");
        assertThat(page.getTotalElements()).isEqualTo(4);
    }

    @Test
    void filteredPageBeyondTheResultsReportsTheTotal() {
        Page<Product> page = find(priceRange("40", "90"), pageSortedBy(ProductSort.PRICE_ASC, 5, 2));

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isEqualTo(4);
    }

    @Test
    void searchMatchesEveryLanguageAndBrandCaseInsensitively() {
        assertThat(slugs(find(search("SHIRT"), pageSortedBy(ProductSort.PRICE_ASC))))
                .containsExactly("sale-shirt", "regular-shirt");
        assertThat(slugs(find(search("חולצת"), pageSortedBy(ProductSort.PRICE_ASC))))
                .containsExactly("sale-shirt", "regular-shirt");
        assertThat(slugs(find(search("تيشيرت"), pageSortedBy(ProductSort.PRICE_ASC))))
                .containsExactly("deep-sale-tee", "cheap-tee");
        assertThat(slugs(find(search("northLINE"), pageSortedBy(ProductSort.PRICE_ASC))))
                .containsExactly("cheap-tee", "sale-shirt");
    }

    @ParameterizedTest(name = "searchTerm={0}")
    @ValueSource(strings = {".*", "[a-z]+", "\\", "|", "^", "$", "\\E", "\\Q", "a{0}", "(?i)x"})
    void regexMetacharactersInSearchTermAreLiteral(String searchTerm) {
        assertThat(find(search(searchTerm), pageSortedBy(ProductSort.NEWEST)).getContent()).isEmpty();
    }

    @Test
    void literalPunctuationInSearchTermMatchesOnlyItsOwnText() {
        assertThat(slugs(find(search("Co."), pageSortedBy(ProductSort.NEWEST)))).containsExactly("jeans");
        assertThat(slugs(find(search("(co.)"), pageSortedBy(ProductSort.NEWEST)))).containsExactly("jeans");
    }

    @Test
    void searchCombinesWithCategoryPriceAndVariantMatchedIds() {
        Page<Product> page = productRepository.findActiveProductsByFilters(Optional.of(TOPS.toHexString()),
                Optional.empty(), new ProductFilter("northline", new BigDecimal("50"), null, List.of(), List.of()),
                Optional.of(List.of(SALE_SHIRT.toHexString(), CHEAP_TEE.toHexString(), JEANS.toHexString())),
                pageSortedBy(ProductSort.PRICE_ASC));

        assertThat(slugs(page)).containsExactly("sale-shirt");
        assertThat(page.getTotalElements()).isEqualTo(1);
    }

    @Test
    void emptyVariantMatchedIdsReturnNoProducts() {
        Page<Product> page = productRepository.findActiveProductsByFilters(Optional.empty(), Optional.empty(),
                NO_FILTER, Optional.of(List.of()), pageSortedBy(ProductSort.NEWEST));

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
    }

    @Test
    void variantMatchedIdsNeverResurrectInactiveProductsAndIgnoreMalformedIds() {
        Page<Product> page = productRepository.findActiveProductsByFilters(Optional.empty(), Optional.empty(),
                NO_FILTER, Optional.of(List.of(INACTIVE_SHIRT.toHexString(), JEANS.toHexString(), "not-an-id")),
                pageSortedBy(ProductSort.NEWEST));

        assertThat(slugs(page)).containsExactly("jeans");
    }

    @Test
    void mappedProductsKeepTheirStoredPrices() {
        Product deepSaleTee = find(search("graphic"), pageSortedBy(ProductSort.PRICE_ASC)).getContent().getFirst();

        assertThat(deepSaleTee.basePrice()).isEqualByComparingTo("100.00");
        assertThat(deepSaleTee.salePrice()).isEqualByComparingTo("35.00");
        assertThat(deepSaleTee.categoryId()).isEqualTo(TOPS.toHexString());
    }

    @Test
    void findActiveProductIdsReturnsHexIdsOfActiveMatchingProducts() {
        assertThat(productRepository.findActiveProductIds(Optional.empty(), Optional.empty()))
                .containsExactlyInAnyOrder(SALE_SHIRT.toHexString(), REGULAR_SHIRT.toHexString(),
                        CHEAP_TEE.toHexString(), DEEP_SALE_TEE.toHexString(), JEANS.toHexString(),
                        PANTS_WITHOUT_SALE_FIELD.toHexString());
    }

    @Test
    void findActiveProductIdsFiltersByCategoryAndSearch() {
        assertThat(productRepository.findActiveProductIds(Optional.of(BOTTOMS.toHexString()), Optional.empty()))
                .containsExactlyInAnyOrder(JEANS.toHexString(), PANTS_WITHOUT_SALE_FIELD.toHexString());
        assertThat(productRepository.findActiveProductIds(Optional.empty(), Optional.of("shirt")))
                .containsExactlyInAnyOrder(SALE_SHIRT.toHexString(), REGULAR_SHIRT.toHexString());
        assertThat(productRepository.findActiveProductIds(Optional.of(BOTTOMS.toHexString()), Optional.of("coastal")))
                .containsExactly(PANTS_WITHOUT_SALE_FIELD.toHexString());
    }

    @Test
    void findActiveProductIdsReturnsEmptyListWhenNothingMatches() {
        assertThat(productRepository.findActiveProductIds(Optional.empty(), Optional.of("retired"))).isEmpty();
        assertThat(productRepository.findActiveProductIds(Optional.of(new ObjectId().toHexString()),
                Optional.empty())).isEmpty();
    }

    @Test
    void findEffectivePriceRangeUsesDisplayedPricesOfActiveProducts() {
        Optional<ProductPriceRange> range = productRepository.findEffectivePriceRange(Optional.empty(),
                Optional.empty());

        assertThat(range).hasValueSatisfying(priceRange -> {
            assertThat(priceRange.min()).isEqualByComparingTo("35.00");
            assertThat(priceRange.max()).isEqualByComparingTo("150.00");
        });
    }

    @Test
    void findEffectivePriceRangeHonoursCategoryAndSearch() {
        assertThat(productRepository.findEffectivePriceRange(Optional.of(TOPS.toHexString()), Optional.of("shirt")))
                .hasValueSatisfying(priceRange -> {
                    assertThat(priceRange.min()).isEqualByComparingTo("80.00");
                    assertThat(priceRange.max()).isEqualByComparingTo("90.00");
                });
        assertThat(productRepository.findEffectivePriceRange(Optional.of(BOTTOMS.toHexString()), Optional.empty()))
                .hasValueSatisfying(priceRange -> {
                    assertThat(priceRange.min()).isEqualByComparingTo("90.00");
                    assertThat(priceRange.max()).isEqualByComparingTo("150.00");
                });
    }

    @Test
    void findEffectivePriceRangeIsEmptyWhenNothingMatches() {
        assertThat(productRepository.findEffectivePriceRange(Optional.empty(), Optional.of("retired"))).isEmpty();
    }
}
