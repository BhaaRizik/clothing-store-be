package com.clothingstore.clothing_store_be;

import org.bson.Document;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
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

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static com.clothingstore.clothing_store_be.LocalizedTestDocuments.english;
import static com.clothingstore.clothing_store_be.LocalizedTestDocuments.localized;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class LocalizedCatalogEdgeCaseApiIntegrationTests {

    private static final String ACCEPT_LANGUAGE = "Accept-Language";
    private static final String CART_ID_HEADER = "X-Cart-Id";
    private static final Date CREATED = Date.from(Instant.parse("2026-05-01T00:00:00Z"));
    private static final ObjectId TOPS = new ObjectId("690000000000000000000a01");
    private static final ObjectId PAGED = new ObjectId("690000000000000000000a02");
    private static final ObjectId SHIRT = new ObjectId("690000000000000000000b01");
    private static final ObjectId ARABIC_ONLY = new ObjectId("690000000000000000000b02");
    private static final ObjectId BELT = new ObjectId("690000000000000000000b03");
    private static final ObjectId PAGED_ALEF = new ObjectId("690000000000000000000b11");
    private static final ObjectId PAGED_BET_FIRST = new ObjectId("690000000000000000000b12");
    private static final ObjectId PAGED_BET_SECOND = new ObjectId("690000000000000000000b13");
    private static final ObjectId PAGED_GIMEL = new ObjectId("690000000000000000000b14");
    private static final ObjectId PAGED_INACTIVE = new ObjectId("690000000000000000000b15");
    private static final ObjectId SHIRT_LIGHT_BLUE_M = new ObjectId("690000000000000000000c01");
    private static final ObjectId SHIRT_WHITE_M = new ObjectId("690000000000000000000c02");
    private static final ObjectId BELT_M = new ObjectId("690000000000000000000c03");

    @LocalServerPort
    private int port;

    @Autowired
    private MongoTemplate mongoTemplate;

    private CartApiTestClient client;

    @BeforeEach
    void seedCatalog() {
        client = new CartApiTestClient(port);
        List.of("categories", "products", "product_variants", "promotions", "carts")
                .forEach(collection -> mongoTemplate.getCollection(collection).deleteMany(new Document()));

        mongoTemplate.getCollection("categories").insertMany(List.of(
                category(TOPS, "tops", localized("Tops", "חולצות", "بلوزات"), 1),
                category(PAGED, "paged", localized("Paged", "עמודים", "صفحات"), 2)));

        mongoTemplate.getCollection("products").insertMany(List.of(
                product(SHIRT, "oxford-shirt", TOPS, localized("Oxford Shirt", "חולצת אוקספורד", "قميص أكسفورد"),
                        new Document("he", "חולצת אוקספורד מכותנה."), true,
                        List.of(new Document("url", "/img/shirt.svg")
                                        .append("alt", localized("Oxford shirt", "חולצת אוקספורד", "قميص أكسفورد")),
                                new Document("url", "/img/shirt-white.svg")
                                        .append("alt", localized("White shirt", "חולצה לבנה", "قميص أبيض"))
                                        .append("color", "white"),
                                new Document("url", "/img/shirt-light-blue.svg")
                                        .append("alt", localized("Light blue shirt", "חולצה בתכלת", "قميص أزرق فاتح"))
                                        .append("color", "light-blue"))),
                product(ARABIC_ONLY, "arabic-only", TOPS, new Document("ar", "منتج عربي"),
                        new Document("en", " ").append("ar", "وصف عربي"), true, List.of()),
                product(BELT, "leather-belt", TOPS, localized("Leather Belt", "חגורת עור", "حزام جلدي"),
                        english("Leather belt."), true,
                        List.of(new Document("url", "/img/belt-tagged.svg")
                                        .append("alt", localized("Tagged belt", "חגורה מתויגת", "حزام موسوم"))
                                        .append("color", "brown"),
                                new Document("url", "/img/belt.svg")
                                        .append("alt", localized("Belt", "חגורה", "حزام")))),
                product(PAGED_GIMEL, "paged-gimel", PAGED, localized("Able", "גמל", "ج"), null, true, List.of()),
                product(PAGED_BET_SECOND, "paged-bet-second", PAGED, localized("Bet", "בית", "ب"), null, true,
                        List.of()),
                product(PAGED_ALEF, "paged-alef", PAGED, localized("Zulu", "אריה", "أ"), null, true, List.of()),
                product(PAGED_BET_FIRST, "paged-bet-first", PAGED, localized("Bet", "בית", "ب"), null, true,
                        List.of()),
                product(PAGED_INACTIVE, "paged-inactive", PAGED, localized("Aaa", "א", "ا"), null, false,
                        List.of())));

        mongoTemplate.getCollection("product_variants").insertMany(List.of(
                variant(SHIRT_LIGHT_BLUE_M, SHIRT, "SHIRT-LBL-M", "M", new Document("code", "light-blue")
                        .append("name", localized("Light blue", "תכלת", "أزرق فاتح")).append("hexCode", "#9DB9D8"), 0),
                variant(SHIRT_WHITE_M, SHIRT, "SHIRT-WHT-M", "M", new Document("code", "white")
                        .append("name", new Document("he", "לבן")).append("hexCode", "#FFFFFF"), 1),
                variant(BELT_M, BELT, "BELT-M", "M", null, 0)));
    }

    private static Document category(ObjectId id, String slug, Document name, int displayOrder) {
        return new Document("_id", id).append("slug", slug).append("name", name)
                .append("displayOrder", displayOrder).append("active", true)
                .append("createdAt", CREATED).append("updatedAt", CREATED);
    }

    private static Document product(ObjectId id, String slug, ObjectId categoryId, Document name,
            Document description, boolean active, List<Document> images) {
        return new Document("_id", id).append("slug", slug).append("name", name).append("description", description)
                .append("categoryId", categoryId).append("brand", "Northline").append("images", images)
                .append("basePrice", Decimal128.parse("49.90")).append("salePrice", null)
                .append("active", active).append("featured", false)
                .append("createdAt", CREATED).append("updatedAt", CREATED);
    }

    private static Document variant(ObjectId id, ObjectId productId, String sku, String size, Document color,
            int displayOrder) {
        return new Document("_id", id).append("productId", productId).append("sku", sku).append("size", size)
                .append("color", color).append("stockQuantity", 5).append("active", true)
                .append("displayOrder", displayOrder).append("createdAt", CREATED).append("updatedAt", CREATED);
    }

    private void insertPromotion(String title, Document ctaLabel) {
        mongoTemplate.getCollection("promotions").insertOne(new Document("_id", new ObjectId())
                .append("title", english(title))
                .append("imageUrl", "/images/promotions/new-season.svg")
                .append("imageAlt", english("Banner"))
                .append("ctaLabel", ctaLabel)
                .append("ctaUrl", "/categories/women")
                .append("displayOrder", 1).append("active", true)
                .append("createdAt", CREATED).append("updatedAt", CREATED));
    }

    private CartApiTestResponse get(String path, String acceptLanguage) {
        return client.sendWithHeaders("GET", path, null, ACCEPT_LANGUAGE, acceptLanguage);
    }

    private CartApiTestResponse cartRequest(String method, String path, String body, String cartId,
            String acceptLanguage) {
        return client.sendWithHeaders(method, path, body, CART_ID_HEADER, cartId, ACCEPT_LANGUAGE, acceptLanguage);
    }

    private static void assertVariesByLanguage(CartApiTestResponse response) {
        assertThat(response.headers().allValues("Vary")).anySatisfy(vary -> assertThat(vary).contains(ACCEPT_LANGUAGE));
    }

    private static void assertLanguageHeaders(CartApiTestResponse response, String expectedLanguage) {
        assertThat(response.header("Content-Language")).isEqualTo(expectedLanguage);
        assertVariesByLanguage(response);
    }

    @ParameterizedTest(name = "Accept-Language: \"{0}\" -> {1}")
    @CsvSource(delimiter = '|', value = {
            "HE | he",
            "Ar-sa | ar",
            "he;q=0,ar | ar",
            "ar;q=0.5,he;q=0.9 | he",
            "he-IL,ar;q=0.9 | he",
            "en;q=0.1,fr;q=0.9,he;q=0.5 | he",
            "' ' | en"})
    void realServerResolvesCaseQualityAndRegionVariantsOfTheHeader(String acceptLanguage, String expectedLanguage) {
        CartApiTestResponse response = get("/api/v1/categories/tops", acceptLanguage);

        assertThat(response.status()).isEqualTo(200);
        assertLanguageHeaders(response, expectedLanguage);
    }

    @Test
    void emptyAcceptLanguageHeaderResolvesToEnglish() {
        CartApiTestResponse response = get("/api/v1/categories/tops", "");

        assertThat(response.status()).isEqualTo(200);
        assertLanguageHeaders(response, "en");
        assertThat(response.<String>read("$.name")).isEqualTo("Tops");
    }

    @ParameterizedTest(name = "Accept-Language: \"{0}\"")
    @ValueSource(strings = {";;;", "q=abc", "he;q=abc", "he;q=2", "!!!,???", "12345", "-he", "he-", "en_US",
            "x-klingon-0123456789abcdef", "*;q=0.5,,,"})
    void malformedAcceptLanguageNeverFailsTheRequest(String acceptLanguage) {
        CartApiTestResponse response = get("/api/v1/categories/tops", acceptLanguage);

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.header("Content-Language")).isIn("en", "he", "ar");
        assertThat(response.<String>read("$.slug")).isEqualTo("tops");
        assertVariesByLanguage(response);
    }

    @ParameterizedTest(name = "Accept-Language: \"{0}\"")
    @ValueSource(strings = {"he;q=0", "*", "q=abc"})
    void headersWithoutAnAcceptableSupportedLanguageResolveToEnglish(String acceptLanguage) {
        CartApiTestResponse response = get("/api/v1/categories/tops", acceptLanguage);

        assertThat(response.status()).isEqualTo(200);
        assertLanguageHeaders(response, "en");
        assertThat(response.<String>read("$.name")).isEqualTo("Tops");
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"en", "he", "ar"})
    void fieldStoredOnlyInAnotherLanguageFallsBackToAnyAvailableTranslation(String language) {
        CartApiTestResponse response = get("/api/v1/products/arabic-only", language);

        assertThat(response.status()).isEqualTo(200);
        assertLanguageHeaders(response, language);
        assertThat(response.<String>read("$.name")).isEqualTo("منتج عربي");
        assertThat(response.<String>read("$.description")).isEqualTo("وصف عربي");
    }

    @Test
    void fieldMissingInEnglishButPresentInHebrewIsReturnedForEnglishAndArabicRequests() {
        assertThat(get("/api/v1/products/oxford-shirt", "en").<String>read("$.description"))
                .isEqualTo("חולצת אוקספורד מכותנה.");
        assertThat(get("/api/v1/products/oxford-shirt", "ar").<String>read("$.description"))
                .isEqualTo("חולצת אוקספורד מכותנה.");
        assertThat(get("/api/v1/products/oxford-shirt", "en").<List<String>>read("$.variants[*].color.name"))
                .containsExactly("Light blue", "לבן");
    }

    @Test
    void productCardOfProductWithoutAnyEnglishTextShowsTheAvailableTranslation() {
        CartApiTestResponse response = get("/api/v1/products?category=tops&sort=name", "en");

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.<List<String>>read("$.items[?(@.slug == 'arabic-only')].name")).containsExactly("منتج عربي");
    }

    @Test
    void sameCartIsLocalizedPerRequestInEveryLanguageAndImagesFollowTheColorCode() {
        String cartId = client.createCart();
        cartRequest("POST", "/api/v1/cart/items",
                "{\"variantId\":\"" + SHIRT_LIGHT_BLUE_M.toHexString() + "\",\"quantity\":1}", cartId, "he");
        cartRequest("POST", "/api/v1/cart/items",
                "{\"variantId\":\"" + SHIRT_WHITE_M.toHexString() + "\",\"quantity\":1}", cartId, "he");

        CartApiTestResponse english = cartRequest("GET", "/api/v1/cart", null, cartId, "en");
        CartApiTestResponse hebrew = cartRequest("GET", "/api/v1/cart", null, cartId, "he");
        CartApiTestResponse arabic = cartRequest("GET", "/api/v1/cart", null, cartId, "ar");

        assertLanguageHeaders(english, "en");
        assertLanguageHeaders(hebrew, "he");
        assertLanguageHeaders(arabic, "ar");
        assertThat(english.<List<String>>read("$.items[*].productName")).containsExactly("Oxford Shirt", "Oxford Shirt");
        assertThat(hebrew.<List<String>>read("$.items[*].productName"))
                .containsExactly("חולצת אוקספורד", "חולצת אוקספורד");
        assertThat(arabic.<List<String>>read("$.items[*].productName")).containsExactly("قميص أكسفورد", "قميص أكسفورد");
        assertThat(english.<List<String>>read("$.items[*].color.name")).containsExactly("Light blue", "לבן");
        assertThat(hebrew.<List<String>>read("$.items[*].color.name")).containsExactly("תכלת", "לבן");
        assertThat(arabic.<List<String>>read("$.items[*].color.name")).containsExactly("أزرق فاتح", "לבן");
        for (CartApiTestResponse response : List.of(english, hebrew, arabic)) {
            assertThat(response.<List<String>>read("$.items[*].color.code")).containsExactly("light-blue", "white");
            assertThat(response.<List<String>>read("$.items[*].image.url"))
                    .containsExactly("/img/shirt-light-blue.svg", "/img/shirt-white.svg");
        }
        assertThat(arabic.<List<String>>read("$.items[*].image.alt")).containsExactly("قميص أزرق فاتح", "قميص أبيض");
        assertThat(english.<List<String>>read("$.items[*].image.alt"))
                .containsExactly("Light blue shirt", "White shirt");
    }

    @Test
    void cartLineOfVariantWithoutColorHasNullColorAndTheFirstUntaggedImage() {
        String cartId = client.createCart();

        CartApiTestResponse added = cartRequest("POST", "/api/v1/cart/items",
                "{\"variantId\":\"" + BELT_M.toHexString() + "\",\"quantity\":1}", cartId, "ar");

        assertThat(added.status()).isEqualTo(200);
        assertLanguageHeaders(added, "ar");
        assertThat(added.<Object>read("$.items[0].color")).isNull();
        assertThat(added.<String>read("$.items[0].size")).isEqualTo("M");
        assertThat(added.<String>read("$.items[0].productName")).isEqualTo("حزام جلدي");
        assertThat(added.<Map<String, Object>>read("$.items[0].image"))
                .isEqualTo(Map.of("url", "/img/belt.svg", "alt", "حزام"));
    }

    @Test
    void cartWriteResponsesCarryTheResolvedLanguage() {
        CartApiTestResponse created = client.sendWithHeaders("POST", "/api/v1/cart", null, ACCEPT_LANGUAGE, "he-IL");
        String cartId = created.read("$.id");
        CartApiTestResponse added = cartRequest("POST", "/api/v1/cart/items",
                "{\"variantId\":\"" + SHIRT_LIGHT_BLUE_M.toHexString() + "\",\"quantity\":1}", cartId, "ar");
        CartApiTestResponse updated = cartRequest("PATCH", "/api/v1/cart/items/" + SHIRT_LIGHT_BLUE_M.toHexString(),
                "{\"quantity\":2}", cartId, "he");
        CartApiTestResponse removed = cartRequest("DELETE", "/api/v1/cart/items/" + SHIRT_LIGHT_BLUE_M.toHexString(),
                null, cartId, "fr");

        assertThat(created.status()).isEqualTo(201);
        assertLanguageHeaders(created, "he");
        assertThat(added.status()).isEqualTo(200);
        assertLanguageHeaders(added, "ar");
        assertThat(added.<String>read("$.items[0].color.name")).isEqualTo("أزرق فاتح");
        assertThat(updated.status()).isEqualTo(200);
        assertLanguageHeaders(updated, "he");
        assertThat(updated.<String>read("$.items[0].color.name")).isEqualTo("תכלת");
        assertThat(updated.<Integer>read("$.items[0].quantity")).isEqualTo(2);
        assertThat(removed.status()).isEqualTo(200);
        assertLanguageHeaders(removed, "en");
        assertThat(removed.<List<Object>>read("$.items")).isEmpty();
    }

    @Test
    void cartWriteProblemsVaryByLanguageWithoutContentLanguage() {
        String cartId = client.createCart();

        CartApiTestResponse missingItem = cartRequest("DELETE", "/api/v1/cart/items/" + BELT_M.toHexString(), null,
                cartId, "he");
        CartApiTestResponse invalidQuantity = cartRequest("POST", "/api/v1/cart/items",
                "{\"variantId\":\"" + BELT_M.toHexString() + "\",\"quantity\":0}", cartId, "ar");

        assertThat(missingItem.status()).isEqualTo(404);
        assertThat(missingItem.<String>read("$.code")).isEqualTo("CART_ITEM_NOT_FOUND");
        assertThat(missingItem.header("Content-Language")).isNull();
        assertVariesByLanguage(missingItem);
        assertThat(invalidQuantity.status()).isEqualTo(400);
        assertThat(invalidQuantity.header("Content-Language")).isNull();
        assertVariesByLanguage(invalidQuantity);
    }

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({
            "GET, /api/v1/unknown-endpoint, 404, ROUTE_NOT_FOUND",
            "GET, /api/v1/products/oxford-shirt/reviews, 404, ROUTE_NOT_FOUND",
            "PUT, /api/v1/products, 405, METHOD_NOT_ALLOWED"})
    void frameworkProblemsVaryByLanguageWithoutContentLanguage(String method, String path, int status, String code) {
        CartApiTestResponse response = client.sendWithHeaders(method, path, null, ACCEPT_LANGUAGE, "he");

        assertThat(response.status()).isEqualTo(status);
        assertThat(response.<String>read("$.code")).isEqualTo(code);
        assertThat(response.header("Content-Type")).startsWith("application/problem+json");
        assertThat(response.header("Content-Language")).isNull();
        assertVariesByLanguage(response);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "he | אריה,בית,בית,גמל | paged-alef,paged-bet-first,paged-bet-second,paged-gimel",
            "en | Able,Bet,Bet,Zulu | paged-gimel,paged-bet-first,paged-bet-second,paged-alef"})
    void nameSortWithinACategoryIsStableAcrossPagesAndBreaksTiesById(String language, String expectedNames,
            String expectedSlugs) {
        CartApiTestResponse firstPage = get("/api/v1/products?category=paged&sort=name&size=2&page=0", language);
        CartApiTestResponse secondPage = get("/api/v1/products?category=paged&sort=name&size=2&page=1", language);
        CartApiTestResponse pastTheEnd = get("/api/v1/products?category=paged&sort=name&size=2&page=2", language);
        CartApiTestResponse firstPageAgain = get("/api/v1/products?category=paged&sort=name&size=2&page=0", language);

        String[] names = expectedNames.split(",");
        String[] slugs = expectedSlugs.split(",");
        assertThat(firstPage.status()).isEqualTo(200);
        assertLanguageHeaders(firstPage, language);
        assertThat(firstPage.<List<String>>read("$.items[*].name")).containsExactly(names[0], names[1]);
        assertThat(firstPage.<List<String>>read("$.items[*].slug")).containsExactly(slugs[0], slugs[1]);
        assertThat(secondPage.<List<String>>read("$.items[*].name")).containsExactly(names[2], names[3]);
        assertThat(secondPage.<List<String>>read("$.items[*].slug")).containsExactly(slugs[2], slugs[3]);
        assertThat(firstPage.<Integer>read("$.totalItems")).isEqualTo(4);
        assertThat(firstPage.<Integer>read("$.totalPages")).isEqualTo(2);
        assertThat(secondPage.<Integer>read("$.page")).isEqualTo(1);
        assertThat(pastTheEnd.<List<Object>>read("$.items")).isEmpty();
        assertThat(pastTheEnd.<Integer>read("$.totalItems")).isEqualTo(4);
        assertThat(firstPageAgain.body()).isEqualTo(firstPage.body());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"en", "he", "ar"})
    void callToActionLabelStoredInOneLanguageIsShownInEveryLanguage(String language) {
        insertPromotion("Arabic label only", new Document("ar", "تسوّقوا الآن").append("en", " "));

        CartApiTestResponse response = get("/api/v1/promotions", language);

        assertThat(response.status()).isEqualTo(200);
        assertLanguageHeaders(response, language);
        assertThat(response.<String>read("$[0].ctaLabel")).isEqualTo("تسوّقوا الآن");
        assertThat(response.<String>read("$[0].ctaUrl")).isEqualTo("/categories/women");
    }

    @Test
    void callToActionIsHiddenWhenTheLabelHasNoTextInAnyLanguage() {
        insertPromotion("Blank label", new Document("en", " ").append("he", "").append("ar", "\t"));

        CartApiTestResponse response = get("/api/v1/promotions", "he");

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.<String>read("$[0].title")).isEqualTo("Blank label");
        assertThat(response.<Object>read("$[0].ctaLabel")).isNull();
        assertThat(response.<Object>read("$[0].ctaUrl")).isNull();
    }

    @Test
    void callToActionIsHiddenWhenTheLabelIsAnEmptyObject() {
        insertPromotion("Empty label", new Document());

        CartApiTestResponse response = get("/api/v1/promotions", "ar");

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.<Object>read("$[0].ctaLabel")).isNull();
        assertThat(response.<Object>read("$[0].ctaUrl")).isNull();
    }
}
