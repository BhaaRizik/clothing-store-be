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

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static com.clothingstore.clothing_store_be.LocalizedTestDocuments.english;
import static com.clothingstore.clothing_store_be.LocalizedTestDocuments.localized;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class LocalizedCatalogApiIntegrationTests {

    private static final String ACCEPT_LANGUAGE = "Accept-Language";
    private static final Instant BASE = Instant.parse("2026-05-01T00:00:00Z");
    private static final ObjectId TOPS = new ObjectId("680000000000000000000a01");
    private static final ObjectId SORTING = new ObjectId("680000000000000000000a02");
    private static final ObjectId SHIRT = new ObjectId("680000000000000000000b01");
    private static final ObjectId ALPHA = new ObjectId("680000000000000000000b02");
    private static final ObjectId BRAVO = new ObjectId("680000000000000000000b03");
    private static final ObjectId CHARLIE = new ObjectId("680000000000000000000b04");
    private static final ObjectId SHIRT_LIGHT_BLUE_M = new ObjectId("680000000000000000000c01");
    private static final ObjectId SHIRT_WHITE_M = new ObjectId("680000000000000000000c02");

    @LocalServerPort
    private int port;

    @Autowired
    private MongoTemplate mongoTemplate;

    private CartApiTestClient client;

    @BeforeEach
    void seedLocalizedCatalog() {
        client = new CartApiTestClient(port);
        List.of("categories", "products", "product_variants", "promotions", "carts")
                .forEach(collection -> mongoTemplate.getCollection(collection).deleteMany(new Document()));
        Date created = Date.from(BASE);

        mongoTemplate.getCollection("categories").insertMany(List.of(
                new Document("_id", TOPS).append("slug", "tops")
                        .append("name", localized("Tops", "חולצות", "بلوزات"))
                        .append("description", new Document("en", "Shirts and tees.").append("he", "חולצות וטישרטים."))
                        .append("displayOrder", 1).append("active", true)
                        .append("createdAt", created).append("updatedAt", created),
                new Document("_id", SORTING).append("slug", "sorting")
                        .append("name", localized("Sorting", "מיון", "فرز"))
                        .append("displayOrder", 2).append("active", true)
                        .append("createdAt", created).append("updatedAt", created)));

        mongoTemplate.getCollection("products").insertMany(List.of(
                product(SHIRT, "oxford-shirt", TOPS, localized("Oxford Shirt", "חולצת אוקספורד", "قميص أكسفورد"),
                        new Document("en", "Cotton Oxford shirt.").append("he", "חולצת אוקספורד מכותנה."),
                        List.of(new Document("url", "/img/shirt.svg")
                                        .append("alt", localized("Oxford shirt", "חולצת אוקספורד", "قميص أكسفورد")),
                                new Document("url", "/img/shirt-light-blue.svg")
                                        .append("alt", localized("Light blue shirt", "חולצה בתכלת", "قميص أزرق فاتح"))
                                        .append("color", "light-blue"),
                                new Document("url", "/img/shirt-white.svg")
                                        .append("alt", localized("White shirt", "חולצה לבנה", "قميص أبيض"))
                                        .append("color", "white"))),
                product(ALPHA, "alpha", SORTING, localized("Alpha", "גמל", "باب"), english("Alpha"), List.of()),
                product(BRAVO, "bravo", SORTING, localized("Bravo", "אריה", "تفاح"), english("Bravo"), List.of()),
                product(CHARLIE, "charlie", SORTING, localized("Charlie", "בית", "أسد"), english("Charlie"),
                        List.of())));

        mongoTemplate.getCollection("product_variants").insertMany(List.of(
                variant(SHIRT_LIGHT_BLUE_M, "SHIRT-LBL-M", new Document("code", "light-blue")
                        .append("name", localized("Light blue", "תכלת", "أزرق فاتح")).append("hexCode", "#9DB9D8"), 0),
                variant(SHIRT_WHITE_M, "SHIRT-WHT-M", new Document("code", "white")
                        .append("name", new Document("en", "White").append("he", "לבן")).append("hexCode", "#FFFFFF"),
                        1)));

        mongoTemplate.getCollection("promotions").insertOne(new Document("_id", new ObjectId())
                .append("title", localized("New season arrivals", "חדשים לעונה", "وصل حديثاً لهذا الموسم"))
                .append("subtitle", english("Discover the new collection."))
                .append("imageUrl", "/images/promotions/new-season.svg")
                .append("imageAlt", localized("Coats and knitwear", "מעילים וסריגים", "معاطف وملابس محبوكة"))
                .append("ctaLabel", localized("Shop women", "לקולקציית הנשים", "تسوّقوا قسم النساء"))
                .append("ctaUrl", "/categories/women")
                .append("displayOrder", 1).append("active", true)
                .append("createdAt", created).append("updatedAt", created));
    }

    private static Document product(ObjectId id, String slug, ObjectId categoryId, Document name, Document description,
            List<Document> images) {
        Date created = Date.from(BASE.minus(Duration.ofDays(1)));
        return new Document("_id", id).append("slug", slug).append("name", name).append("description", description)
                .append("categoryId", categoryId).append("brand", "Northline").append("images", images)
                .append("basePrice", Decimal128.parse("49.90")).append("salePrice", null)
                .append("active", true).append("featured", false)
                .append("createdAt", created).append("updatedAt", created);
    }

    private static Document variant(ObjectId id, String sku, Document color, int displayOrder) {
        Date created = Date.from(BASE);
        return new Document("_id", id).append("productId", SHIRT).append("sku", sku).append("size", "M")
                .append("color", color).append("stockQuantity", 5).append("active", true)
                .append("displayOrder", displayOrder).append("createdAt", created).append("updatedAt", created);
    }

    private CartApiTestResponse get(String path, String acceptLanguage) {
        return client.sendWithHeaders("GET", path, null, ACCEPT_LANGUAGE, acceptLanguage);
    }

    private static void assertLanguageHeaders(CartApiTestResponse response, String expectedLanguage) {
        assertThat(response.header("Content-Language")).isEqualTo(expectedLanguage);
        assertThat(response.headers().allValues("Vary")).anySatisfy(vary -> assertThat(vary).contains(ACCEPT_LANGUAGE));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"he, חולצות, חולצות וטישרטים.", "ar, بلوزات, Shirts and tees.", "en, Tops, Shirts and tees."})
    void categoriesAreReturnedInTheRequestedLanguageWithPerFieldEnglishFallback(String language, String name,
            String description) {
        CartApiTestResponse list = get("/api/v1/categories", language);
        CartApiTestResponse single = get("/api/v1/categories/tops", language);

        assertThat(list.status()).isEqualTo(200);
        assertLanguageHeaders(list, language);
        assertThat(list.<String>read("$[0].name")).isEqualTo(name);
        assertThat(list.<String>read("$[0].description")).isEqualTo(description);
        assertThat(single.status()).isEqualTo(200);
        assertLanguageHeaders(single, language);
        assertThat(single.<String>read("$.name")).isEqualTo(name);
    }

    @Test
    void productDetailsAreReturnedInHebrewWithColorCodesOnVariantsAndImages() {
        CartApiTestResponse response = get("/api/v1/products/oxford-shirt", "he-IL,he;q=0.9,en;q=0.8");

        assertThat(response.status()).isEqualTo(200);
        assertLanguageHeaders(response, "he");
        assertThat(response.<String>read("$.name")).isEqualTo("חולצת אוקספורד");
        assertThat(response.<String>read("$.description")).isEqualTo("חולצת אוקספורד מכותנה.");
        assertThat(response.<String>read("$.slug")).isEqualTo("oxford-shirt");
        assertThat(response.<String>read("$.brand")).isEqualTo("Northline");
        assertThat(response.<Map<String, Object>>read("$.category")).isEqualTo(Map.of("slug", "tops", "name", "חולצות"));
        assertThat(response.<List<String>>read("$.images[*].alt"))
                .containsExactly("חולצת אוקספורד", "חולצה בתכלת", "חולצה לבנה");
        assertThat(response.<List<String>>read("$.images[*].color")).containsExactly(null, "light-blue", "white");
        assertThat(response.<List<Map<String, Object>>>read("$.variants[*].color"))
                .extracting(color -> color.get("code"), color -> color.get("name"), color -> color.get("hexCode"))
                .containsExactly(tuple("light-blue", "תכלת", "#9DB9D8"), tuple("white", "לבן", "#FFFFFF"));
    }

    @Test
    void missingArabicTranslationsFallBackToEnglishFieldByField() {
        CartApiTestResponse response = get("/api/v1/products/oxford-shirt", "ar");

        assertLanguageHeaders(response, "ar");
        assertThat(response.<String>read("$.name")).isEqualTo("قميص أكسفورد");
        assertThat(response.<String>read("$.description")).isEqualTo("Cotton Oxford shirt.");
        assertThat(response.<List<String>>read("$.variants[*].color.name")).containsExactly("أزرق فاتح", "White");
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "/api/v1/products/unknown-product, 404, PRODUCT_NOT_FOUND",
            "/api/v1/products?size=0, 400, VALIDATION_ERROR",
            "/api/v1/categories/Not_A_Slug, 400, VALIDATION_ERROR"})
    void englishOnlyProblemResponsesVaryByLanguageButDoNotClaimTheRequestedLanguage(String path, int status,
            String code) {
        CartApiTestResponse response = get(path, "he");

        assertThat(response.status()).isEqualTo(status);
        assertThat(response.<String>read("$.code")).isEqualTo(code);
        assertThat(response.header("Content-Type")).startsWith("application/problem+json");
        assertThat(response.header("Content-Language")).isNull();
        assertThat(response.headers().allValues("Vary")).anySatisfy(vary -> assertThat(vary).contains(ACCEPT_LANGUAGE));
    }

    @Test
    void cartProblemResponsesVaryByLanguageWithoutContentLanguage() {
        CartApiTestResponse response = client.sendWithHeaders("GET", "/api/v1/cart", null,
                "X-Cart-Id", "3f2b8c1e-9a4d-4e7b-8c2a-1d5e6f7a8b9c", ACCEPT_LANGUAGE, "he");

        assertThat(response.status()).isEqualTo(404);
        assertThat(response.<String>read("$.code")).isEqualTo("CART_NOT_FOUND");
        assertThat(response.header("Content-Language")).isNull();
        assertThat(response.headers().allValues("Vary")).anySatisfy(vary -> assertThat(vary).contains(ACCEPT_LANGUAGE));
    }

    @ParameterizedTest(name = "Accept-Language: {0}")
    @ValueSource(strings = {"fr", "de-DE,fr;q=0.8"})
    void unsupportedLanguagesResolveToEnglish(String acceptLanguage) {
        CartApiTestResponse response = get("/api/v1/products/oxford-shirt", acceptLanguage);

        assertLanguageHeaders(response, "en");
        assertThat(response.<String>read("$.name")).isEqualTo("Oxford Shirt");
    }

    @Test
    void missingAcceptLanguageHeaderResolvesToEnglish() {
        CartApiTestResponse response = client.sendWithHeaders("GET", "/api/v1/products/oxford-shirt", null);

        assertLanguageHeaders(response, "en");
        assertThat(response.<String>read("$.name")).isEqualTo("Oxford Shirt");
        assertThat(response.<List<String>>read("$.variants[*].color.name")).containsExactly("Light blue", "White");
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "en | alpha,bravo,charlie",
            "he | bravo,charlie,alpha",
            "ar | charlie,alpha,bravo",
            "fr,ar;q=0.9,en;q=0.8 | charlie,alpha,bravo"})
    void sortByNameOrdersByTheNameInTheResolvedLanguage(String acceptLanguage, String expectedSlugs) {
        CartApiTestResponse response = get("/api/v1/products?category=sorting&sort=name", acceptLanguage);

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.<List<String>>read("$.items[*].slug")).containsExactly(expectedSlugs.split(","));
    }

    @Test
    void productCardsAreLocalized() {
        CartApiTestResponse response = get("/api/v1/products?category=tops", "he");

        assertLanguageHeaders(response, "he");
        assertThat(response.<String>read("$.items[0].name")).isEqualTo("חולצת אוקספורד");
        assertThat(response.<Map<String, Object>>read("$.items[0].primaryImage"))
                .isEqualTo(Map.of("url", "/img/shirt.svg", "alt", "חולצת אוקספורד"));
    }

    @Test
    void promotionsAreLocalizedAndKeepTheirCallToAction() {
        CartApiTestResponse response = get("/api/v1/promotions", "he");

        assertThat(response.status()).isEqualTo(200);
        assertLanguageHeaders(response, "he");
        assertThat(response.<String>read("$[0].title")).isEqualTo("חדשים לעונה");
        assertThat(response.<String>read("$[0].subtitle")).isEqualTo("Discover the new collection.");
        assertThat(response.<String>read("$[0].imageAlt")).isEqualTo("מעילים וסריגים");
        assertThat(response.<String>read("$[0].ctaLabel")).isEqualTo("לקולקציית הנשים");
        assertThat(response.<String>read("$[0].ctaUrl")).isEqualTo("/categories/women");
    }

    @Test
    void cartLinesAreLocalizedAndUseTheImageOfTheVariantColorCode() {
        CartApiTestResponse created = client.sendWithHeaders("POST", "/api/v1/cart", null, ACCEPT_LANGUAGE, "ar");
        assertThat(created.status()).isEqualTo(201);
        assertLanguageHeaders(created, "ar");
        String cartId = created.read("$.id");

        CartApiTestResponse added = client.sendWithHeaders("POST", "/api/v1/cart/items",
                "{\"variantId\":\"" + SHIRT_LIGHT_BLUE_M.toHexString() + "\",\"quantity\":1}",
                "X-Cart-Id", cartId, ACCEPT_LANGUAGE, "he");
        CartApiTestResponse arabic = client.sendWithHeaders("GET", "/api/v1/cart", null,
                "X-Cart-Id", cartId, ACCEPT_LANGUAGE, "ar");

        assertThat(added.status()).isEqualTo(200);
        assertLanguageHeaders(added, "he");
        assertThat(added.<String>read("$.items[0].productName")).isEqualTo("חולצת אוקספורד");
        assertThat(added.<Map<String, Object>>read("$.items[0].color"))
                .isEqualTo(Map.of("code", "light-blue", "name", "תכלת", "hexCode", "#9DB9D8"));
        assertThat(added.<Map<String, Object>>read("$.items[0].image"))
                .isEqualTo(Map.of("url", "/img/shirt-light-blue.svg", "alt", "חולצה בתכלת"));
        assertLanguageHeaders(arabic, "ar");
        assertThat(arabic.<String>read("$.items[0].productName")).isEqualTo("قميص أكسفورد");
        assertThat(arabic.<String>read("$.items[0].color.name")).isEqualTo("أزرق فاتح");
    }

    @Test
    void openApiDocumentsTheAcceptLanguageHeaderOnLocalizedEndpoints() {
        CartApiTestResponse response = client.sendWithHeaders("GET", "/v3/api-docs", null);

        assertThat(response.<List<String>>read(
                "$.paths['/api/v1/products/{slug}'].get.parameters[?(@.in == 'header')].name"))
                .containsExactly(ACCEPT_LANGUAGE);
        assertThat(response.<List<String>>read("$.paths['/api/v1/cart'].get.parameters[?(@.in == 'header')].name"))
                .containsExactlyInAnyOrder(ACCEPT_LANGUAGE, "X-Cart-Id");
        assertThat(response.<List<String>>read("$.paths['/api/v1/products/{slug}'].get.parameters[*].name"))
                .doesNotContain("locale");
    }
}
