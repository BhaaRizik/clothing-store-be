package com.clothingstore.clothing_store_be;

import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import org.bson.Document;
import org.bson.types.ObjectId;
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

import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.PRODUCTS_PATH;
import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.PUBLIC_PRODUCTS_PATH;
import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.assertProblem;
import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.assertValidationErrorOn;
import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.productPath;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.images;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.productBody;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.productUpdateBody;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.productUpdateBodyWithSlug;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AdminProductApiIntegrationTests {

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
    private CartApiTestClient cartClient;
    private String topsId;

    @BeforeEach
    void resetCatalogAndSignInAdmin() {
        List.of("categories", "products", "product_variants", "users", "carts")
                .forEach(collection -> mongoTemplate.getCollection(collection).deleteMany(new Document()));
        AdminApiTestFixtures fixtures = new AdminApiTestFixtures(port, userRepository, jwtEncoder);
        String adminId = fixtures.saveUser(fixtures.uniqueEmail(), UserRole.ADMIN, true).id();
        client = new AdminCatalogApiTestClient(fixtures,
                fixtures.validToken(adminId, List.of(AdminApiTestFixtures.ADMIN_ROLE)));
        cartClient = new CartApiTestClient(port);
        topsId = client.createCategory("tops", true);
    }

    private CartApiTestResponse publicDetails(String slug) {
        return client.publicGet(PUBLIC_PRODUCTS_PATH + "/" + slug);
    }

    private CartApiTestResponse update(String productId, String body) {
        return client.asAdmin("PUT", productPath(productId), body);
    }

    @Test
    void createdProductIsInactiveAndHiddenFromTheStorefront() {
        CartApiTestResponse response = client.asAdmin("POST", PRODUCTS_PATH, productBody("oxford-shirt", topsId,
                "Oxford Shirt", "129.90", "99.90", images("/images/catalog/oxford.svg", "https://cdn.example/oxford.png")));

        assertThat(response.status()).isEqualTo(201);
        String id = response.read("$.id");
        assertThat(response.header("Location")).isEqualTo(PRODUCTS_PATH + "/" + id);
        assertThat(response.<Boolean>read("$.active")).isFalse();
        assertThat(response.<String>read("$.basePrice.amount")).isEqualTo("129.90");
        assertThat(response.<String>read("$.salePrice.amount")).isEqualTo("99.90");
        assertThat(response.<List<String>>read("$.images[*].url"))
                .containsExactly("/images/catalog/oxford.svg", "https://cdn.example/oxford.png");
        assertThat(response.<List<Object>>read("$.variants")).isEmpty();
        assertProblem(publicDetails("oxford-shirt"), 404, "PRODUCT_NOT_FOUND");
        assertThat(client.publicGet(PUBLIC_PRODUCTS_PATH).<List<String>>read("$.items[*].slug")).isEmpty();
    }

    @Test
    void activeFlagInTheCreateBodyCannotPublishTheProduct() {
        String body = productBody("oxford-shirt", topsId).replaceFirst("\\{", "{\"active\":true,");

        CartApiTestResponse response = client.asAdmin("POST", PRODUCTS_PATH, body);

        assertThat(response.status()).isEqualTo(201);
        assertThat(response.<Boolean>read("$.active")).isFalse();
        assertProblem(publicDetails("oxford-shirt"), 404, "PRODUCT_NOT_FOUND");
    }

    @Test
    void duplicateSlugReturns409() {
        client.createProduct("oxford-shirt", topsId);

        assertProblem(client.asAdmin("POST", PRODUCTS_PATH, productBody("oxford-shirt", topsId)), 409,
                "PRODUCT_SLUG_EXISTS");
        assertThat(mongoTemplate.getCollection("products").countDocuments()).isEqualTo(1);
    }

    @Test
    void createInAnUnknownCategoryReturns404AndInAnInactiveCategorySucceeds() {
        String archiveId = client.createCategory("archive", false);

        assertProblem(client.asAdmin("POST", PRODUCTS_PATH, productBody("oxford-shirt", UNKNOWN_ID)), 404,
                "CATEGORY_NOT_FOUND");
        assertThat(client.asAdmin("POST", PRODUCTS_PATH, productBody("archived-shirt", archiveId)).status())
                .isEqualTo(201);
    }

    @Test
    void editIsReflectedInThePublicProductDetails() {
        String productId = client.createActiveProduct("oxford-shirt", topsId, "OXF-NVY-M", 3);

        CartApiTestResponse updated = update(productId, productUpdateBody(topsId, "Oxford Shirt Deluxe", "150.00",
                "119.50", images("/images/catalog/deluxe.svg")));

        assertThat(updated.status()).isEqualTo(200);
        assertThat(updated.<Boolean>read("$.active")).isTrue();
        assertThat(updated.<Integer>read("$.variants[0].stockQuantity")).isEqualTo(3);
        CartApiTestResponse details = publicDetails("oxford-shirt");
        assertThat(details.status()).isEqualTo(200);
        assertThat(details.<String>read("$.name")).isEqualTo("Oxford Shirt Deluxe");
        assertThat(details.<String>read("$.description")).isEqualTo("Oxford Shirt Deluxe description");
        assertThat(details.<String>read("$.price.amount")).isEqualTo("150.00");
        assertThat(details.<String>read("$.salePrice.amount")).isEqualTo("119.50");
        assertThat(details.<List<String>>read("$.images[*].url")).containsExactly("/images/catalog/deluxe.svg");
    }

    @Test
    void editClearsAnOmittedSalePrice() {
        String productId = client.createActiveProduct("oxford-shirt", topsId, "OXF-NVY-M", 3);
        update(productId, productUpdateBody(topsId, "Oxford", "150.00", "100.00", "[]"));

        update(productId, productUpdateBody(topsId, "Oxford", "150.00", null, "[]"));

        assertThat(publicDetails("oxford-shirt").<Object>read("$.salePrice")).isNull();
    }

    @Test
    void slugCannotBeChangedByAnUpdate() {
        String productId = client.createProduct("oxford-shirt", topsId);

        CartApiTestResponse response = update(productId, productUpdateBodyWithSlug("renamed-shirt", topsId, "Renamed"));

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.<String>read("$.slug")).isEqualTo("oxford-shirt");
        assertThat(client.getProduct(productId).<String>read("$.slug")).isEqualTo("oxford-shirt");
    }

    @Test
    void activatingWithoutAnActiveVariantReturns409() {
        String productId = client.createProduct("oxford-shirt", topsId);
        String noVariants = productId;
        String inactiveVariantOnly = client.createProduct("linen-shirt", topsId);
        client.createVariant(inactiveVariantOnly, "LIN-NVY-M", "M", "navy", 4, false);

        assertProblem(client.setProductActive(noVariants, true), 409, "PRODUCT_NOT_ACTIVATABLE");
        assertProblem(client.setProductActive(inactiveVariantOnly, true), 409, "PRODUCT_NOT_ACTIVATABLE");
        assertThat(client.getProduct(inactiveVariantOnly).<Boolean>read("$.active")).isFalse();
    }

    @Test
    void activatingInAnInactiveCategoryReturns409() {
        String archiveId = client.createCategory("archive", false);
        String productId = client.createProduct("archived-shirt", archiveId);
        client.createVariant(productId, "ARC-NVY-M", "M", "navy", 4, true);

        assertProblem(client.setProductActive(productId, true), 409, "PRODUCT_NOT_ACTIVATABLE");
        assertProblem(publicDetails("archived-shirt"), 404, "PRODUCT_NOT_FOUND");
    }

    @Test
    void activatingWithAnActiveVariantInAnActiveCategoryPublishesTheProduct() {
        String productId = client.createProduct("oxford-shirt", topsId);
        client.createVariant(productId, "OXF-NVY-M", "M", "navy", 4, true);

        CartApiTestResponse activated = client.setProductActive(productId, true);

        assertThat(activated.status()).isEqualTo(200);
        assertThat(activated.<Boolean>read("$.active")).isTrue();
        assertThat(publicDetails("oxford-shirt").<Boolean>read("$.variants[0].available")).isTrue();
    }

    @Test
    void movingAnActiveProductToAnInactiveCategoryReturns409AndKeepsTheCategory() {
        String archiveId = client.createCategory("archive", false);
        String productId = client.createActiveProduct("oxford-shirt", topsId, "OXF-NVY-M", 3);

        assertProblem(update(productId, productUpdateBody(archiveId, "Moved", "120.00", null, "[]")), 409,
                "PRODUCT_NOT_ACTIVATABLE");
        CartApiTestResponse product = client.getProduct(productId);
        assertThat(product.<String>read("$.categoryId")).isEqualTo(topsId);
        assertThat(product.<String>read("$.name.en")).isEqualTo("Product oxford-shirt");
    }

    @Test
    void anInactiveProductCanBeMovedToAnInactiveCategory() {
        String archiveId = client.createCategory("archive", false);
        String productId = client.createProduct("oxford-shirt", topsId);

        CartApiTestResponse moved = update(productId, productUpdateBody(archiveId, "Moved", "120.00", null, "[]"));

        assertThat(moved.status()).isEqualTo(200);
        assertThat(moved.<String>read("$.categoryId")).isEqualTo(archiveId);
        assertThat(mongoTemplate.getCollection("products").find().first().get("categoryId")).isInstanceOf(ObjectId.class);
    }

    @Test
    void deactivatedProductDisappearsFromTheStorefrontAndCannotBeAddedToACart() {
        String productId = client.createActiveProduct("oxford-shirt", topsId, "OXF-NVY-M", 3);
        String variantId = client.getProduct(productId).read("$.variants[0].id");
        String cartId = cartClient.createCart();

        CartApiTestResponse deactivated = client.setProductActive(productId, false);

        assertThat(deactivated.status()).isEqualTo(200);
        assertThat(deactivated.<Boolean>read("$.active")).isFalse();
        assertProblem(publicDetails("oxford-shirt"), 404, "PRODUCT_NOT_FOUND");
        assertThat(client.publicGet(PUBLIC_PRODUCTS_PATH).<List<String>>read("$.items[*].slug")).isEmpty();
        assertProblem(cartClient.addItem(cartId, variantId, 1), 409, "VARIANT_UNAVAILABLE");
        assertThat(client.getProduct(productId).<Integer>read("$.variants[0].stockQuantity")).isEqualTo(3);
    }

    @Test
    void productAlreadyInACartBecomesUnavailableWhenDeactivated() {
        String productId = client.createActiveProduct("oxford-shirt", topsId, "OXF-NVY-M", 3);
        String variantId = client.getProduct(productId).read("$.variants[0].id");
        String cartId = cartClient.createCart();
        assertThat(cartClient.addItem(cartId, variantId, 1).status()).isIn(200, 201);

        client.setProductActive(productId, false);

        assertThat(cartClient.getCart(cartId).<String>read("$.items[0].status")).isEqualTo("UNAVAILABLE");
    }

    @Test
    void salePriceNotBelowBasePriceIsRejectedOnSalePrice() {
        CartApiTestResponse equal = client.asAdmin("POST", PRODUCTS_PATH,
                productBody("equal-sale", topsId, "Equal", "100.00", "100.00", "[]"));
        CartApiTestResponse higher = client.asAdmin("POST", PRODUCTS_PATH,
                productBody("higher-sale", topsId, "Higher", "100.00", "120.00", "[]"));
        String productId = client.createProduct("oxford-shirt", topsId);
        CartApiTestResponse updateHigher = update(productId, productUpdateBody(topsId, "Oxford", "50.00", "60.00", "[]"));

        assertValidationErrorOn(equal, "salePrice");
        assertValidationErrorOn(higher, "salePrice");
        assertValidationErrorOn(updateHigher, "salePrice");
    }

    @ParameterizedTest(name = "basePrice={0}")
    @ValueSource(strings = {"10.999", "0", "-1.00", "100000000.00"})
    void invalidBasePriceIsRejected(String basePrice) {
        CartApiTestResponse response = client.asAdmin("POST", PRODUCTS_PATH,
                productBody("bad-price", topsId, "Bad", basePrice, null, "[]"));

        assertThat(response.status()).isEqualTo(400);
        assertThat(mongoTemplate.getCollection("products").countDocuments()).isZero();
    }

    @Test
    void salePriceWithThreeDecimalsIsRejected() {
        CartApiTestResponse response = client.asAdmin("POST", PRODUCTS_PATH,
                productBody("bad-sale", topsId, "Bad", "100.00", "9.999", "[]"));

        assertValidationErrorOn(response, "salePrice");
    }

    @ParameterizedTest(name = "url={0}")
    @ValueSource(strings = {"javascript:alert(1)", "data:image/png;base64,AAAA", "http://cdn.example/a.png",
            "//evil.example/a.png", "/images/../etc/passwd", "ftp://cdn.example/a.png"})
    void unsafeImageUrlIsRejectedOnTheImageField(String url) {
        CartApiTestResponse create = client.asAdmin("POST", PRODUCTS_PATH,
                productBody("bad-image", topsId, "Bad", "100.00", null, images(url)));
        String productId = client.createProduct("oxford-shirt", topsId);
        CartApiTestResponse edit = update(productId, productUpdateBody(topsId, "Bad", "100.00", null,
                images("/images/catalog/ok.svg", url)));

        assertValidationErrorOn(create, "images[0].url");
        assertValidationErrorOn(edit, "images[1].url");
        assertThat(client.getProduct(productId).<List<String>>read("$.images[*].url"))
                .containsExactly("/images/catalog/oxford-shirt.svg");
    }

    @Test
    void tooManyImagesAreRejected() {
        String[] urls = new String[21];
        for (int index = 0; index < urls.length; index++) {
            urls[index] = "/images/catalog/" + index + ".svg";
        }

        assertValidationErrorOn(client.asAdmin("POST", PRODUCTS_PATH,
                productBody("many-images", topsId, "Many", "100.00", null, images(urls))), "images");
    }

    @Test
    void unknownProductIdReturns404AndMalformedIdReturns400() {
        assertProblem(client.getProduct(UNKNOWN_ID), 404, "PRODUCT_NOT_FOUND");
        assertProblem(update(UNKNOWN_ID, productUpdateBody(topsId, "X", "10.00", null, "[]")), 404,
                "PRODUCT_NOT_FOUND");
        assertProblem(client.setProductActive(UNKNOWN_ID, false), 404, "PRODUCT_NOT_FOUND");
        assertValidationErrorOn(client.getProduct("zzz"), "productId");
        assertValidationErrorOn(update("zzz", productUpdateBody(topsId, "X", "10.00", null, "[]")), "productId");
    }

    @Test
    void updateWithAnUnknownCategoryReturns404() {
        String productId = client.createProduct("oxford-shirt", topsId);

        assertProblem(update(productId, productUpdateBody(UNKNOWN_ID, "X", "10.00", null, "[]")), 404,
                "CATEGORY_NOT_FOUND");
    }

    @Test
    void adminListShowsActiveAndInactiveProductsWithVariantStats() {
        String activeId = client.createActiveProduct("active-shirt", topsId, "ACT-NVY-M", 4);
        client.createVariant(activeId, "ACT-NVY-L", "L", "navy", 6, false);
        client.createProduct("draft-shirt", topsId);

        CartApiTestResponse all = client.asAdmin("GET", PRODUCTS_PATH, null);
        CartApiTestResponse onlyInactive = client.asAdmin("GET", PRODUCTS_PATH + "?active=false", null);
        CartApiTestResponse searched = client.asAdmin("GET", PRODUCTS_PATH + "?q=active", null);

        assertThat(all.<Integer>read("$.totalItems")).isEqualTo(2);
        assertThat(onlyInactive.<List<String>>read("$.items[*].slug")).containsExactly("draft-shirt");
        assertThat(searched.<List<String>>read("$.items[*].slug")).containsExactly("active-shirt");
        assertThat(searched.<Integer>read("$.items[0].variantCount")).isEqualTo(2);
        assertThat(searched.<Integer>read("$.items[0].totalStock")).isEqualTo(10);
        assertThat(searched.<String>read("$.items[0].categoryName")).isEqualTo("Category tops");
    }

    @Test
    void searchTextWithRegexSyntaxIsMatchedLiterally() {
        client.createProduct("oxford-shirt", topsId);

        assertThat(client.asAdmin("GET", PRODUCTS_PATH + "?q=.*", null).<Integer>read("$.totalItems")).isZero();
    }
}
