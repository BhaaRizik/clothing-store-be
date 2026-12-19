package com.clothingstore.clothing_store_be;

import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;

import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.CATEGORIES_PATH;
import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.PUBLIC_CATEGORIES_PATH;
import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.PUBLIC_PRODUCTS_PATH;
import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.assertProblem;
import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.assertValidationErrorOn;
import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.categoryPath;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.categoryBody;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.categoryBodyWithName;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.categoryUpdateBody;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.localized;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.statusBody;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AdminCategoryApiIntegrationTests {

    private static final String UNKNOWN_ID = "6a0000000000000000000fff";

    @LocalServerPort
    private int port;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

    private AdminCatalogApiTestClient client;

    @BeforeEach
    void resetCatalogAndSignInAdmin() {
        List.of("categories", "products", "product_variants", "users")
                .forEach(collection -> mongoTemplate.getCollection(collection).deleteMany(new Document()));
        AdminApiTestFixtures fixtures = new AdminApiTestFixtures(port, userRepository, jwtEncoder);
        String adminId = fixtures.saveUser(fixtures.uniqueEmail(), UserRole.ADMIN, true).id();
        client = new AdminCatalogApiTestClient(fixtures,
                fixtures.validToken(adminId, List.of(AdminApiTestFixtures.ADMIN_ROLE)));
    }

    private List<String> publicCategorySlugs() {
        return client.publicGet(PUBLIC_CATEGORIES_PATH).read("$[*].slug");
    }

    @Test
    void createReturns201WithLocationAndEveryLanguage() {
        CartApiTestResponse response = client.asAdmin("POST", CATEGORIES_PATH,
                categoryBody("outerwear", "Outerwear", 4, true));

        assertThat(response.status()).isEqualTo(201);
        String id = response.read("$.id");
        assertThat(id).matches("[0-9a-f]{24}");
        assertThat(response.header("Location")).isEqualTo(CATEGORIES_PATH + "/" + id);
        assertThat(response.header("Cache-Control")).contains("no-store");
        assertThat(response.<Map<String, String>>read("$.name"))
                .containsExactlyInAnyOrderEntriesOf(Map.of("en", "Outerwear", "he", "Outerwear HE", "ar", "Outerwear AR"));
        assertThat(response.<String>read("$.slug")).isEqualTo("outerwear");
        assertThat(response.<Integer>read("$.displayOrder")).isEqualTo(4);
        assertThat(response.<Boolean>read("$.active")).isTrue();
        assertThat(response.<Integer>read("$.productCount")).isZero();
        assertThat(response.<Integer>read("$.activeProductCount")).isZero();
        assertThat(publicCategorySlugs()).containsExactly("outerwear");
    }

    @Test
    void inactiveCategoryIsListedForAdminButNotInTheStorefront() {
        client.createCategory("archive", false);

        assertThat(client.asAdmin("GET", CATEGORIES_PATH, null).<List<String>>read("$[*].slug")).containsExactly("archive");
        assertThat(publicCategorySlugs()).isEmpty();
        assertProblem(client.publicGet(PUBLIC_CATEGORIES_PATH + "/archive"), 404, "CATEGORY_NOT_FOUND");
    }

    @Test
    void duplicateSlugReturns409AndKeepsOneCategory() {
        client.createCategory("women", true);

        CartApiTestResponse duplicate = client.asAdmin("POST", CATEGORIES_PATH, categoryBody("women", "Other", 2, false));

        assertProblem(duplicate, 409, "CATEGORY_SLUG_EXISTS");
        assertThat(mongoTemplate.getCollection("categories").countDocuments()).isEqualTo(1);
    }

    @Test
    void nameMissingASupportedLanguageReturns400OnName() {
        CartApiTestResponse response = client.asAdmin("POST", CATEGORIES_PATH,
                categoryBodyWithName("kids", "{\"en\":\"Kids\",\"he\":\"Kids HE\"}", null));

        assertValidationErrorOn(response, "name");
        assertThat(mongoTemplate.getCollection("categories").countDocuments()).isZero();
    }

    @Test
    void blankOrUnsupportedLanguageNameReturns400OnName() {
        CartApiTestResponse blank = client.asAdmin("POST", CATEGORIES_PATH,
                categoryBodyWithName("kids", "{\"en\":\" \",\"he\":\"Kids HE\",\"ar\":\"Kids AR\"}", null));
        CartApiTestResponse unsupported = client.asAdmin("POST", CATEGORIES_PATH,
                categoryBodyWithName("kids", "{\"en\":\"Kids\",\"he\":\"Kids HE\",\"ar\":\"Kids AR\",\"fr\":\"Enfants\"}",
                        null));

        assertValidationErrorOn(blank, "name");
        assertValidationErrorOn(unsupported, "name");
    }

    @ParameterizedTest(name = "imageUrl={0}")
    @ValueSource(strings = {"javascript:alert(1)", "data:image/png;base64,AAAA", "http://cdn.example/a.png",
            "//evil.example/a.png", "/images/../secrets.txt", "/uploads/a.png"})
    void unsafeImageUrlIsRejected(String imageUrl) {
        CartApiTestResponse response = client.asAdmin("POST", CATEGORIES_PATH,
                categoryBodyWithName("kids", localized("Kids"), imageUrl));

        assertValidationErrorOn(response, "imageUrl");
    }

    @ParameterizedTest(name = "slug={0}")
    @ValueSource(strings = {"Women", "women wear", "-women", "women--wear", "{\\\"$ne\\\":null}"})
    void malformedSlugIsRejected(String slug) {
        CartApiTestResponse response = client.asAdmin("POST", CATEGORIES_PATH, categoryBody(slug, "Women", 1, true));

        assertValidationErrorOn(response, "slug");
    }

    @Test
    void negativeDisplayOrderAndMissingActiveAreRejected() {
        CartApiTestResponse negative = client.asAdmin("POST", CATEGORIES_PATH, categoryBody("kids", "Kids", -1, true));
        CartApiTestResponse missingActive = client.asAdmin("POST", CATEGORIES_PATH,
                "{\"slug\":\"kids\",\"name\":" + localized("Kids") + ",\"displayOrder\":1}");

        assertValidationErrorOn(negative, "displayOrder");
        assertValidationErrorOn(missingActive, "active");
    }

    @Test
    void editIsReflectedInTheStorefrontAndKeepsSlugAndStatus() {
        String categoryId = client.createCategory("tops", true);

        CartApiTestResponse updated = client.asAdmin("PUT", categoryPath(categoryId), categoryUpdateBody("Shirts", 7));

        assertThat(updated.status()).isEqualTo(200);
        assertThat(updated.<String>read("$.name.en")).isEqualTo("Shirts");
        assertThat(updated.<String>read("$.slug")).isEqualTo("tops");
        assertThat(updated.<Boolean>read("$.active")).isTrue();
        assertThat(updated.<Object>read("$.description")).isNull();
        assertThat(updated.<Object>read("$.imageUrl")).isNull();
        CartApiTestResponse storefront = client.publicGet(PUBLIC_CATEGORIES_PATH + "/tops");
        assertThat(storefront.<String>read("$.name")).isEqualTo("Shirts");
        assertThat(storefront.<Integer>read("$.displayOrder")).isEqualTo(7);
        assertThat(storefront.<Object>read("$.imageUrl")).isNull();
    }

    @Test
    void renamingACategoryWithProductsChangesTheirStorefrontCategoryName() {
        String categoryId = client.createCategory("tops", true);
        client.createActiveProduct("oxford-shirt", categoryId, "OXF-NVY-M", 3);

        client.asAdmin("PUT", categoryPath(categoryId), categoryUpdateBody("Shirts", 1));

        CartApiTestResponse details = client.publicGet(PUBLIC_PRODUCTS_PATH + "/oxford-shirt");
        assertThat(details.status()).isEqualTo(200);
        assertThat(details.<String>read("$.category.slug")).isEqualTo("tops");
        assertThat(details.<String>read("$.category.name")).isEqualTo("Shirts");
        assertThat(client.asAdmin("GET", CATEGORIES_PATH, null).<Integer>read("$[0].activeProductCount")).isEqualTo(1);
    }

    @Test
    void deactivatingACategoryWithActiveProductsReturns409AndKeepsItVisible() {
        String categoryId = client.createCategory("tops", true);
        client.createActiveProduct("oxford-shirt", categoryId, "OXF-NVY-M", 3);

        CartApiTestResponse response = client.setCategoryActive(categoryId, false);

        assertProblem(response, 409, "CATEGORY_HAS_ACTIVE_PRODUCTS");
        assertThat(publicCategorySlugs()).containsExactly("tops");
        assertThat(client.publicGet(PUBLIC_PRODUCTS_PATH + "/oxford-shirt").status()).isEqualTo(200);
    }

    @Test
    void deactivatingACategoryWithOnlyInactiveProductsSucceedsAndHidesIt() {
        String categoryId = client.createCategory("tops", true);
        String productId = client.createActiveProduct("oxford-shirt", categoryId, "OXF-NVY-M", 3);
        client.setProductActive(productId, false);

        CartApiTestResponse response = client.setCategoryActive(categoryId, false);

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.<Boolean>read("$.active")).isFalse();
        assertThat(response.<Integer>read("$.productCount")).isEqualTo(1);
        assertThat(response.<Integer>read("$.activeProductCount")).isZero();
        assertThat(publicCategorySlugs()).isEmpty();
    }

    @Test
    void deactivatingAnEmptyCategoryRemovesItFromTheStorefrontAndReactivatingRestoresIt() {
        String categoryId = client.createCategory("kids", true);

        CartApiTestResponse deactivated = client.setCategoryActive(categoryId, false);

        assertThat(deactivated.status()).isEqualTo(200);
        assertThat(publicCategorySlugs()).isEmpty();
        assertProblem(client.publicGet(PUBLIC_CATEGORIES_PATH + "/kids"), 404, "CATEGORY_NOT_FOUND");
        assertProblem(client.publicGet(PUBLIC_PRODUCTS_PATH + "?category=kids"), 404, "CATEGORY_NOT_FOUND");
        assertThat(client.setCategoryActive(categoryId, true).status()).isEqualTo(200);
        assertThat(publicCategorySlugs()).containsExactly("kids");
    }

    @Test
    void unknownCategoryIdReturns404AndMalformedIdReturns400() {
        assertProblem(client.asAdmin("PUT", categoryPath(UNKNOWN_ID), categoryUpdateBody("Shirts", 1)), 404,
                "CATEGORY_NOT_FOUND");
        assertProblem(client.setCategoryActive(UNKNOWN_ID, false), 404, "CATEGORY_NOT_FOUND");
        assertValidationErrorOn(client.asAdmin("PUT", categoryPath("not-an-id"), categoryUpdateBody("Shirts", 1)),
                "categoryId");
        assertValidationErrorOn(client.asAdmin("PATCH", categoryPath("not-an-id") + "/status", statusBody(true)),
                "categoryId");
    }

    @Test
    void statusWithoutActiveIsRejected() {
        String categoryId = client.createCategory("kids", true);

        assertValidationErrorOn(client.asAdmin("PATCH", categoryPath(categoryId) + "/status", "{}"), "active");
    }

    @Test
    void adminListIncludesEveryCategorySortedByDisplayOrderWithProductCounts() {
        client.asAdmin("POST", CATEGORIES_PATH, categoryBody("second", "Second", 2, false));
        String firstId = client.asAdmin("POST", CATEGORIES_PATH, categoryBody("first", "First", 1, true)).read("$.id");
        client.createActiveProduct("active-shirt", firstId, "ACT-NVY-M", 1);
        client.createProduct("draft-shirt", firstId);

        CartApiTestResponse list = client.asAdmin("GET", CATEGORIES_PATH, null);

        assertThat(list.<List<String>>read("$[*].slug")).containsExactly("first", "second");
        assertThat(list.<Integer>read("$[0].productCount")).isEqualTo(2);
        assertThat(list.<Integer>read("$[0].activeProductCount")).isEqualTo(1);
        assertThat(list.<Integer>read("$[1].productCount")).isZero();
    }
}
