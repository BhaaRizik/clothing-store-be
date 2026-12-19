package com.clothingstore.clothing_store_be;

import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class ProductDiscoveryApiIntegrationTests {

    private static final String PRODUCTS = "/api/v1/products";
    private static final String FILTERS = "/api/v1/products/filters";
    private static final String ACCEPT_LANGUAGE = "Accept-Language";
    private static final String ENGLISH = "en";
    private static final String HEBREW = "he";
    private static final String ARABIC = "ar";
    private static final String VALIDATION_ERROR = "VALIDATION_ERROR";
    private static final String CATEGORY_NOT_FOUND = "CATEGORY_NOT_FOUND";
    private static final String CURRENCY = "ILS";
    private static final int MAX_QUERY_LENGTH = 100;
    private static final int MAX_SELECTED_VALUES = 20;

    private static final List<String> ALL_ACTIVE_BY_PRICE_ASC =
            List.of("graphic-tee", "basic-tee", "oxford-shirt", "linen-shirt", "chino-pants", "slim-jeans");
    private static final List<String> ALL_ACTIVE_BY_PRICE_DESC =
            List.of("slim-jeans", "linen-shirt", "chino-pants", "oxford-shirt", "basic-tee", "graphic-tee");
    private static final List<String> DISPLAYED_PRICES_ASC =
            List.of("35.00", "40.00", "80.00", "90.00", "90.00", "150.00");
    private static final List<String> ALL_SIZES_IN_DISPLAY_ORDER =
            List.of("S", "M", "L", "8", "30", "32", "One Size", "tall");

    @LocalServerPort
    private int port;

    @Autowired
    private MongoTemplate mongoTemplate;

    private CartApiTestClient client;

    @BeforeEach
    void seedDiscoveryCatalog() {
        client = new CartApiTestClient(port);
        List.of("categories", "products", "product_variants")
                .forEach(collection -> mongoTemplate.getCollection(collection).deleteMany(new Document()));
        mongoTemplate.getCollection("categories").insertMany(ProductDiscoveryTestDocuments.categories());
        mongoTemplate.getCollection("products").insertMany(ProductDiscoveryTestDocuments.products());
        mongoTemplate.getCollection("product_variants").insertMany(ProductDiscoveryTestDocuments.variants());
    }

    private CartApiTestResponse get(String pathAndQuery) {
        return get(pathAndQuery, ENGLISH);
    }

    private CartApiTestResponse get(String pathAndQuery, String language) {
        return client.sendWithHeaders("GET", pathAndQuery, null, ACCEPT_LANGUAGE, language);
    }

    private CartApiTestResponse products(String query) {
        return get(PRODUCTS + "?" + query);
    }

    private CartApiTestResponse filters(String query, String language) {
        return get(FILTERS + "?" + query, language);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static String repeated(String parameter, List<String> values) {
        return values.stream().map(value -> parameter + "=" + encode(value)).collect(Collectors.joining("&"));
    }

    private static List<String> slugs(CartApiTestResponse response) {
        return response.read("$.items[*].slug");
    }

    private static long totalItems(CartApiTestResponse response) {
        return response.<Number>read("$.totalItems").longValue();
    }

    private static void assertOk(CartApiTestResponse response) {
        assertThat(response.status()).as(response.body()).isEqualTo(200);
    }

    private static void assertSlugs(CartApiTestResponse response, List<String> expectedSlugs) {
        assertOk(response);
        assertThat(slugs(response)).containsExactlyElementsOf(expectedSlugs);
        assertThat(totalItems(response)).isEqualTo(expectedSlugs.size());
    }

    private static void assertSlugsInAnyOrder(CartApiTestResponse response, String... expectedSlugs) {
        assertOk(response);
        assertThat(slugs(response)).containsExactlyInAnyOrder(expectedSlugs);
        assertThat(totalItems(response)).isEqualTo(expectedSlugs.length);
    }

    private static void assertEmptyPage(CartApiTestResponse response) {
        assertOk(response);
        assertThat(slugs(response)).isEmpty();
        assertThat(totalItems(response)).isZero();
    }

    private static void assertProblem(CartApiTestResponse response, int status, String code) {
        assertThat(response.status()).as(response.body()).isEqualTo(status);
        assertThat(response.header("Content-Type")).startsWith("application/problem+json");
        assertThat(response.<String>read("$.code")).isEqualTo(code);
        assertThat(response.body()).doesNotContain("Exception");
    }

    private static void assertValidationErrorOn(CartApiTestResponse response, String field) {
        assertProblem(response, 400, VALIDATION_ERROR);
        assertThat(response.<List<String>>read("$.errors[*].field")).containsExactly(field);
    }

    private static Map<String, String> money(String amount) {
        return Map.of("amount", amount, "currency", CURRENCY);
    }

    @Nested
    @DisplayName("GET /api/v1/products?q= (SCRUM-17)")
    class KeywordSearch {

        @Test
        void englishNameMatchReturnsOnlyActiveMatchingProducts() {
            assertSlugsInAnyOrder(products("q=oxford"), "oxford-shirt");
        }

        @ParameterizedTest(name = "q={0}")
        @ValueSource(strings = {"OXFORD", "Oxford", "oXfOrD"})
        void searchIsCaseInsensitive(String term) {
            assertSlugsInAnyOrder(products("q=" + term), "oxford-shirt");
        }

        @Test
        void partialWordMatchesAsContains() {
            assertSlugsInAnyOrder(products("q=xfor"), "oxford-shirt");
        }

        @Test
        void surroundingWhitespaceIsTrimmed() {
            assertSlugsInAnyOrder(products("q=" + encode("   oxford  ")), "oxford-shirt");
        }

        @ParameterizedTest(name = "q={0} Accept-Language={1}")
        @CsvSource({
                "חולצת, en", "חולצת, he", "חולצת, ar",
                "قميص, en", "قميص, he", "قميص, ar",
                "shirt, he", "shirt, ar"})
        void nameMatchesInAnyLanguageRegardlessOfRequestedLanguage(String term, String language) {
            assertSlugsInAnyOrder(get(PRODUCTS + "?q=" + encode(term), language), "oxford-shirt", "linen-shirt");
        }

        @Test
        void arabicTermMatchesArabicNames() {
            assertSlugsInAnyOrder(products("q=" + encode("تيشيرت")), "basic-tee", "graphic-tee");
        }

        @Test
        void hebrewTermMatchesHebrewNames() {
            assertSlugsInAnyOrder(products("q=" + encode("טישרט")), "basic-tee", "graphic-tee");
        }

        @Test
        void matchingProductIsReturnedWithNameInTheRequestedLanguage() {
            CartApiTestResponse response = get(PRODUCTS + "?q=jeans", HEBREW);

            assertSlugsInAnyOrder(response, "slim-jeans");
            assertThat(response.<String>read("$.items[0].name")).isEqualTo("גינס צר");
        }

        @Test
        void brandMatchesCaseInsensitively() {
            assertSlugsInAnyOrder(products("q=NORTHLINE"), "oxford-shirt", "basic-tee");
        }

        @Test
        void inactiveProductIsNeverReturnedEvenWhenItsNameMatches() {
            assertSlugsInAnyOrder(products("q=retired"));
            assertThat(slugs(products("q=northline"))).doesNotContain("retired-shirt");
        }

        @Test
        void searchWithoutMatchesReturns200WithEmptyPage() {
            CartApiTestResponse response = products("q=zzzz-no-such-product");

            assertEmptyPage(response);
            assertThat(response.<Integer>read("$.page")).isZero();
        }

        @ParameterizedTest(name = "q=[{0}]")
        @ValueSource(strings = {" ", "   ", "\t"})
        void blankQueryMeansNoSearch(String blank) {
            assertSlugsInAnyOrder(products("q=" + encode(blank)),
                    ALL_ACTIVE_BY_PRICE_ASC.toArray(String[]::new));
        }

        @ParameterizedTest(name = "q={0}")
        @ValueSource(strings = {".*", ".+", "[a-z]+", "\\", "|", "^", "$", "*", "?", "a|b", "\\E", "\\Q", "{1}",
                "(?i)", "[", "x{2,}"})
        void regexMetacharactersAreMatchedLiterallyAndNeverFail(String term) {
            assertEmptyPage(products("q=" + encode(term)));
        }

        @ParameterizedTest(name = "q={0}")
        @ValueSource(strings = {"(", ")", "Co.", "(co.)", "Denim (Co.)"})
        void literalPunctuationMatchesOnlyProductsContainingIt(String term) {
            assertSlugsInAnyOrder(products("q=" + encode(term)), "slim-jeans");
        }

        @Test
        void queryOfExactlyTheMaximumLengthIsAccepted() {
            assertEmptyPage(products("q=" + "a".repeat(MAX_QUERY_LENGTH)));
        }

        @Test
        void queryLongerThanTheMaximumIsRejectedOnQ() {
            assertValidationErrorOn(products("q=" + "a".repeat(MAX_QUERY_LENGTH + 1)), "q");
        }

        @Test
        void searchCombinesWithCategory() {
            assertSlugsInAnyOrder(products("category=bottoms&q=coastal"), "chino-pants");
            assertSlugsInAnyOrder(products("category=tops&q=coastal"), "linen-shirt");
        }
    }

    @Nested
    @DisplayName("GET /api/v1/products price range (SCRUM-18)")
    class PriceRangeFilter {

        @Test
        void rangeIncludesProductsWithAndWithoutSalePriceOnInclusiveBounds() {
            assertSlugs(products("minPrice=40&maxPrice=90&sort=price_asc"),
                    List.of("basic-tee", "oxford-shirt", "linen-shirt", "chino-pants"));
        }

        @Test
        void rangeUsesDisplayedSalePriceAndNotBasePrice() {
            assertSlugs(products("minPrice=85&maxPrice=130&sort=price_asc"), List.of("linen-shirt", "chino-pants"));
        }

        @Test
        void saleItemIsIncludedByItsSalePriceEvenWhenItsBasePriceIsOutsideTheRange() {
            assertSlugs(products("minPrice=30&maxPrice=36"), List.of("graphic-tee"));
        }

        @Test
        void minimumOnlyIsInclusive() {
            assertSlugs(products("minPrice=90&sort=price_asc"), List.of("linen-shirt", "chino-pants", "slim-jeans"));
        }

        @Test
        void maximumOnlyIsInclusive() {
            assertSlugs(products("maxPrice=40&sort=price_asc"), List.of("graphic-tee", "basic-tee"));
        }

        @Test
        void equalBoundsReturnProductsAtExactlyThatPrice() {
            assertSlugs(products("minPrice=90&maxPrice=90&sort=price_asc"), List.of("linen-shirt", "chino-pants"));
        }

        @Test
        void fractionalBoundsBeyondCentsAreRoundedInward() {
            assertSlugs(products("maxPrice=39.999&sort=price_asc"), List.of("graphic-tee"));
            assertSlugs(products("minPrice=35.001&maxPrice=40&sort=price_asc"), List.of("basic-tee"));
        }

        @Test
        void rangeWithoutMatchesReturnsEmptyPage() {
            assertEmptyPage(products("minPrice=1000"));
        }

        @Test
        void totalItemsCountsAllFilteredProductsAcrossPages() {
            CartApiTestResponse response = products("minPrice=40&maxPrice=90&sort=price_asc&size=1");

            assertOk(response);
            assertThat(slugs(response)).containsExactly("basic-tee");
            assertThat(totalItems(response)).isEqualTo(4);
            assertThat(response.<Integer>read("$.totalPages")).isEqualTo(4);
        }

        @Test
        void minimumAboveMaximumIsRejectedOnMinPrice() {
            assertValidationErrorOn(products("minPrice=100&maxPrice=50"), "minPrice");
        }

        @ParameterizedTest(name = "{0}={1}")
        @CsvSource({"minPrice, -1", "maxPrice, -0.01", "minPrice, abc", "maxPrice, 100000000"})
        void invalidPriceBoundIsRejectedOnItsField(String parameter, String value) {
            assertValidationErrorOn(products(parameter + "=" + encode(value)), parameter);
        }
    }

    @Nested
    @DisplayName("GET /api/v1/products sizes and colors (SCRUM-18)")
    class VariantAttributeFilters {

        @Test
        void singleSizeMatchesProductsWithAnAvailableVariantOfThatSize() {
            assertSlugsInAnyOrder(products("sizes=L"), "oxford-shirt", "linen-shirt", "basic-tee");
        }

        @Test
        void severalSizesMatchAnyOfThem() {
            assertSlugsInAnyOrder(products("sizes=M&sizes=8"), "oxford-shirt", "basic-tee", "chino-pants");
        }

        @Test
        void severalColorsMatchAnyOfThem() {
            assertSlugsInAnyOrder(products("colors=red&colors=black"), "basic-tee", "graphic-tee", "chino-pants");
        }

        @Test
        void colorOfAVariantWithoutSizeStillMatches() {
            assertSlugsInAnyOrder(products("colors=green"), "graphic-tee");
        }

        @Test
        void outOfStockVariantDoesNotMatch() {
            assertSlugsInAnyOrder(products("sizes=S"), "linen-shirt");
            assertEmptyPage(products("sizes=34"));
            assertEmptyPage(products("colors=grey"));
        }

        @Test
        void inactiveVariantDoesNotMatch() {
            assertEmptyPage(products("sizes=XL"));
            assertEmptyPage(products("colors=yellow"));
        }

        @Test
        void variantOfAnInactiveProductDoesNotMatch() {
            assertEmptyPage(products("sizes=XS"));
            assertEmptyPage(products("colors=purple"));
        }

        @Test
        void sizeAndColorMustBelongToTheSameVariant() {
            assertEmptyPage(products("sizes=M&colors=blue"));
            assertEmptyPage(products("sizes=S&colors=white"));
            assertSlugsInAnyOrder(products("sizes=M&colors=red"), "basic-tee");
            assertSlugsInAnyOrder(products("sizes=L&colors=navy"), "oxford-shirt");
        }

        @Test
        void sameVariantRuleAppliesAcrossSeveralSizesAndColors() {
            assertSlugsInAnyOrder(products("sizes=M&colors=red&colors=white"), "oxford-shirt", "basic-tee");
            assertSlugsInAnyOrder(products("sizes=M&sizes=L&colors=blue"), "basic-tee");
        }

        @Test
        void sizesAreMatchedExactly() {
            assertEmptyPage(products("sizes=m"));
            assertEmptyPage(products("sizes=One"));
            assertSlugsInAnyOrder(products("sizes=" + encode("One Size")), "graphic-tee");
        }

        @Test
        void duplicateSelectedValuesBehaveLikeOne() {
            assertSlugsInAnyOrder(products("sizes=S&sizes=S&colors=navy&colors=navy"), "linen-shirt");
        }

        @Test
        void attributeFiltersCombineWithCategorySearchAndPrice() {
            assertSlugsInAnyOrder(products("category=tops&sizes=L&colors=white&colors=blue"), "linen-shirt",
                    "basic-tee");
            assertSlugsInAnyOrder(products("q=tee&colors=red"), "basic-tee", "graphic-tee");
            assertSlugsInAnyOrder(products("q=tee&colors=red&maxPrice=38"), "graphic-tee");
            assertSlugsInAnyOrder(products("category=bottoms&colors=blue&minPrice=100"), "slim-jeans");
            assertEmptyPage(products("category=bottoms&sizes=M"));
        }

        @Test
        void totalItemsReflectsAttributeFiltersAcrossPages() {
            CartApiTestResponse response = products("sizes=L&sort=price_asc&size=2&page=1");

            assertOk(response);
            assertThat(slugs(response)).containsExactly("linen-shirt");
            assertThat(totalItems(response)).isEqualTo(3);
            assertThat(response.<Integer>read("$.totalPages")).isEqualTo(2);
        }

        @Test
        void exactlyTheMaximumNumberOfValuesIsAccepted() {
            List<String> sizes = IntStream.range(0, MAX_SELECTED_VALUES).mapToObj(index -> "Z" + index).toList();

            assertEmptyPage(products(repeated("sizes", sizes)));
        }

        @Test
        void moreThanTheMaximumNumberOfSizesIsRejectedOnSizes() {
            List<String> sizes = IntStream.rangeClosed(0, MAX_SELECTED_VALUES).mapToObj(index -> "Z" + index).toList();

            assertValidationErrorOn(products(repeated("sizes", sizes)), "sizes");
        }

        @Test
        void moreThanTheMaximumNumberOfColorsIsRejectedOnColors() {
            List<String> colors = IntStream.rangeClosed(0, MAX_SELECTED_VALUES).mapToObj(index -> "c" + index)
                    .toList();

            assertValidationErrorOn(products(repeated("colors", colors)), "colors");
        }

        @ParameterizedTest(name = "colors={0}")
        @ValueSource(strings = {"Navy", "navy_blue", "-navy", "navy-", "light--blue", "{\"$ne\":null}", ".*"})
        void malformedColorCodeIsRejectedOnColors(String color) {
            assertValidationErrorOn(products("colors=" + encode(color)), "colors");
        }

        @Test
        void colorCodeLongerThanFiftyCharactersIsRejected() {
            assertValidationErrorOn(products("colors=" + "a".repeat(51)), "colors");
        }

        @ParameterizedTest(name = "sizes=[{0}]")
        @ValueSource(strings = {" ", "ABCDEFGHIJKLMNOPQRSTU"})
        void blankOrTooLongSizeIsRejectedOnSizes(String size) {
            assertValidationErrorOn(products("sizes=" + encode(size)), "sizes");
        }

        @Test
        void sizeWithRegexOrOperatorSyntaxIsMatchedExactly() {
            assertEmptyPage(products("sizes=" + encode(".*")));
            assertEmptyPage(products("sizes=" + encode("{\"$ne\":null}")));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/products price sort (SCRUM-19)")
    class PriceSort {

        @Test
        void ascendingSortsByDisplayedPriceMixingSaleAndRegularProducts() {
            CartApiTestResponse response = products("sort=price_asc");

            assertSlugs(response, ALL_ACTIVE_BY_PRICE_ASC);
        }

        @Test
        void descendingSortsByDisplayedPriceMixingSaleAndRegularProducts() {
            assertSlugs(products("sort=price_desc"), ALL_ACTIVE_BY_PRICE_DESC);
        }

        @Test
        void displayedPriceIsTheSalePriceWhenPresentAndTheBasePriceOtherwise() {
            CartApiTestResponse response = products("sort=price_asc");

            List<Map<String, Map<String, String>>> items = response.read("$.items");
            List<String> displayedPrices = items.stream()
                    .map(item -> Optional.ofNullable(item.get("salePrice")).orElseGet(() -> item.get("price")))
                    .map(displayedPrice -> displayedPrice.get("amount"))
                    .toList();
            assertThat(displayedPrices).containsExactlyElementsOf(DISPLAYED_PRICES_ASC);
            assertThat(response.<Map<String, String>>read("$.items[0].price")).isEqualTo(money("100.00"));
            assertThat(response.<Map<String, String>>read("$.items[0].salePrice")).isEqualTo(money("35.00"));
        }

        @Test
        void equalDisplayedPricesAreOrderedByIdInBothDirections() {
            assertThat(slugs(products("sort=price_asc&minPrice=90&maxPrice=90")))
                    .containsExactly("linen-shirt", "chino-pants");
            assertThat(slugs(products("sort=price_desc&minPrice=90&maxPrice=90")))
                    .containsExactly("linen-shirt", "chino-pants");
        }

        @ParameterizedTest(name = "sort={0}")
        @ValueSource(strings = {"price_asc", "price_desc"})
        void paginationIsStableAndCoversEveryProductExactlyOnce(String sort) {
            List<String> expected = sort.equals("price_asc") ? ALL_ACTIVE_BY_PRICE_ASC : ALL_ACTIVE_BY_PRICE_DESC;

            List<CartApiTestResponse> pages = IntStream.range(0, 3)
                    .mapToObj(page -> products("sort=" + sort + "&size=2&page=" + page))
                    .toList();

            assertThat(pages).allSatisfy(response -> assertThat(totalItems(response)).isEqualTo(6));
            assertThat(pages.stream().flatMap(response -> slugs(response).stream()).toList())
                    .containsExactlyElementsOf(expected);
        }

        @Test
        void sortingPreservesAppliedFilters() {
            String filtersQuery = "category=tops&sizes=L&minPrice=40";

            assertSlugs(products(filtersQuery + "&sort=price_asc"),
                    List.of("basic-tee", "oxford-shirt", "linen-shirt"));
            assertSlugs(products(filtersQuery + "&sort=price_desc"),
                    List.of("linen-shirt", "oxford-shirt", "basic-tee"));
        }

        @Test
        void sortingPreservesSearch() {
            assertSlugs(products("q=northline&sort=price_desc"), List.of("oxford-shirt", "basic-tee"));
            assertSlugs(products("q=northline&sort=price_asc"), List.of("basic-tee", "oxford-shirt"));
        }

        @Test
        void unknownSortIsRejectedOnSort() {
            assertValidationErrorOn(products("sort=price"), "sort");
        }
    }

    @Nested
    @DisplayName("GET /api/v1/products/filters (SCRUM-18)")
    class FilterOptions {

        @Test
        void withoutParametersReturnsOptionsOfAllActiveProducts() {
            CartApiTestResponse response = filters("", ENGLISH);

            assertOk(response);
            assertThat(response.<Map<String, Object>>read("$")).containsOnlyKeys("sizes", "colors", "priceRange");
            assertThat(response.<List<String>>read("$.sizes")).containsExactlyElementsOf(ALL_SIZES_IN_DISPLAY_ORDER);
            assertThat(response.<List<String>>read("$.colors[*].code"))
                    .containsExactly("black", "blue", "green", "navy", "red", "white");
            assertThat(response.<Map<String, String>>read("$.priceRange.min")).isEqualTo(money("35.00"));
            assertThat(response.<Map<String, String>>read("$.priceRange.max")).isEqualTo(money("150.00"));
        }

        @Test
        void sizesFollowConfiguredOrderThenNumericThenAlphabetic() {
            assertThat(filters("", ENGLISH).<List<String>>read("$.sizes"))
                    .containsExactlyElementsOf(ALL_SIZES_IN_DISPLAY_ORDER);
        }

        @Test
        void outOfStockInactiveAndInactiveProductOptionsAreExcluded() {
            CartApiTestResponse response = filters("", ENGLISH);

            assertThat(response.<List<String>>read("$.sizes")).doesNotContain("XL", "XS", "34");
            assertThat(response.<List<String>>read("$.colors[*].code")).doesNotContain("yellow", "grey", "purple");
            assertThat(response.<List<String>>read("$.sizes")).doesNotContainNull();
        }

        @Test
        void colorOptionHasCodeLocalizedNameAndHexCode() {
            CartApiTestResponse response = filters("category=bottoms", ENGLISH);

            assertOk(response);
            assertThat(response.<List<Map<String, Object>>>read("$.colors")).containsExactly(
                    Map.of("code", "black", "name", "Black", "hexCode", "#000000"),
                    Map.of("code", "blue", "name", "Blue", "hexCode", "#2E86C1"));
        }

        @Test
        void colorNamesAreLocalizedAndOrderedInHebrew() {
            CartApiTestResponse response = filters("", HEBREW);

            assertOk(response);
            assertThat(response.<List<String>>read("$.colors[*].name"))
                    .containsExactly("אדום", "ירוק", "כחול", "כחול כהה", "לבן", "שחור");
            assertThat(response.<List<String>>read("$.colors[*].code"))
                    .containsExactly("red", "green", "blue", "navy", "white", "black");
        }

        @Test
        void colorNamesAreLocalizedAndOrderedInArabic() {
            CartApiTestResponse response = filters("", ARABIC);

            assertOk(response);
            assertThat(response.<List<String>>read("$.colors[*].name"))
                    .containsExactly("أبيض", "أحمر", "أخضر", "أزرق", "أسود", "كحلي");
        }

        @Test
        void categoryRestrictsOptionsToItsProducts() {
            CartApiTestResponse tops = filters("category=tops", ENGLISH);
            CartApiTestResponse bottoms = filters("category=bottoms", ENGLISH);

            assertOk(tops);
            assertThat(tops.<List<String>>read("$.sizes")).containsExactly("S", "M", "L", "One Size");
            assertThat(tops.<List<String>>read("$.colors[*].code"))
                    .containsExactly("blue", "green", "navy", "red", "white");
            assertThat(tops.<Map<String, String>>read("$.priceRange.min")).isEqualTo(money("35.00"));
            assertThat(tops.<Map<String, String>>read("$.priceRange.max")).isEqualTo(money("90.00"));
            assertOk(bottoms);
            assertThat(bottoms.<List<String>>read("$.sizes")).containsExactly("8", "30", "32", "tall");
            assertThat(bottoms.<Map<String, String>>read("$.priceRange.min")).isEqualTo(money("90.00"));
            assertThat(bottoms.<Map<String, String>>read("$.priceRange.max")).isEqualTo(money("150.00"));
        }

        @Test
        void searchRestrictsOptionsToMatchingProducts() {
            CartApiTestResponse response = filters("q=shirt", ENGLISH);

            assertOk(response);
            assertThat(response.<List<String>>read("$.sizes")).containsExactly("S", "M", "L");
            assertThat(response.<List<String>>read("$.colors[*].code")).containsExactly("navy", "white");
            assertThat(response.<Map<String, String>>read("$.priceRange.min")).isEqualTo(money("80.00"));
            assertThat(response.<Map<String, String>>read("$.priceRange.max")).isEqualTo(money("90.00"));
        }

        @Test
        void searchInAnotherLanguageRestrictsOptions() {
            CartApiTestResponse response = filters("q=" + encode("تيشيرت"), HEBREW);

            assertOk(response);
            assertThat(response.<List<String>>read("$.sizes")).containsExactly("M", "L", "One Size");
            assertThat(response.<List<String>>read("$.colors[*].code")).containsExactly("red", "green", "blue");
        }

        @Test
        void categoryAndSearchCombine() {
            CartApiTestResponse response = filters("category=bottoms&q=coastal", ENGLISH);

            assertOk(response);
            assertThat(response.<List<String>>read("$.sizes")).containsExactly("8", "tall");
            assertThat(response.<List<String>>read("$.colors[*].code")).containsExactly("black");
            assertThat(response.<Map<String, String>>read("$.priceRange.min")).isEqualTo(money("90.00"));
            assertThat(response.<Map<String, String>>read("$.priceRange.max")).isEqualTo(money("90.00"));
        }

        @Test
        void priceRangeUsesDisplayedPrices() {
            CartApiTestResponse response = filters("q=tee", ENGLISH);

            assertThat(response.<Map<String, String>>read("$.priceRange.min")).isEqualTo(money("35.00"));
            assertThat(response.<Map<String, String>>read("$.priceRange.max")).isEqualTo(money("40.00"));
        }

        @Test
        void productsWithoutAvailableVariantsStillContributeToPriceRange() {
            mongoTemplate.getCollection("product_variants")
                    .deleteMany(new Document("productId", ProductDiscoveryTestDocuments.SLIM_JEANS));

            CartApiTestResponse response = filters("category=bottoms", ENGLISH);

            assertOk(response);
            assertThat(response.<List<String>>read("$.sizes")).containsExactly("8", "tall");
            assertThat(response.<Map<String, String>>read("$.priceRange.max")).isEqualTo(money("150.00"));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"q=zzzz-no-such-product", "category=tops&q=jeans", "q=retired", "q=" + ".%2A"})
        void noMatchingProductsReturnsEmptyOptionsAndNullPriceRange(String query) {
            CartApiTestResponse response = filters(query, ENGLISH);

            assertOk(response);
            assertThat(response.<List<String>>read("$.sizes")).isEmpty();
            assertThat(response.<List<Object>>read("$.colors")).isEmpty();
            assertThat(response.<Map<String, Object>>read("$")).containsKey("priceRange");
            assertThat(response.<Object>read("$.priceRange")).isNull();
        }

        @Test
        void blankQueryMeansNoSearch() {
            assertThat(filters("q=" + encode("   "), ENGLISH).<List<String>>read("$.sizes"))
                    .containsExactlyElementsOf(ALL_SIZES_IN_DISPLAY_ORDER);
        }

        @ParameterizedTest(name = "category={0}")
        @ValueSource(strings = {"archive", "does-not-exist"})
        void inactiveOrUnknownCategoryReturns404(String category) {
            assertProblem(filters("category=" + category, ENGLISH), 404, CATEGORY_NOT_FOUND);
        }

        @Test
        void malformedCategoryIsRejectedOnCategory() {
            assertValidationErrorOn(filters("category=Not_A_Slug", ENGLISH), "category");
        }

        @Test
        void queryLongerThanTheMaximumIsRejectedOnQ() {
            assertValidationErrorOn(filters("q=" + "a".repeat(MAX_QUERY_LENGTH + 1), ENGLISH), "q");
        }

        @Test
        void listedOptionsSelectNonEmptyResults() {
            CartApiTestResponse options = filters("category=tops", ENGLISH);
            List<String> sizes = options.read("$.sizes");
            List<String> colors = options.read("$.colors[*].code");

            sizes.forEach(size -> assertThat(totalItems(products("category=tops&sizes=" + encode(size))))
                    .as(size).isPositive());
            colors.forEach(color -> assertThat(totalItems(products("category=tops&colors=" + color)))
                    .as(color).isPositive());
        }
    }

    @Test
    void listingParametersAreAcceptedTogetherWithoutAffectingTheResponseShape() {
        CartApiTestResponse response = products(String.join("&", List.of(
                "category=tops", "q=shirt", "minPrice=0", "maxPrice=99999999.99", "sizes=L", "colors=white",
                "sort=price_asc", "page=0", "size=20")));

        assertOk(response);
        assertThat(response.<Map<String, Object>>read("$"))
                .containsOnlyKeys("items", "page", "size", "totalItems", "totalPages");
        assertThat(slugs(response)).containsExactly("linen-shirt");
    }
}
