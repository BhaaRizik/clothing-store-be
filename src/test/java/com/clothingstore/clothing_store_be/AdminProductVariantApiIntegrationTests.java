package com.clothingstore.clothing_store_be;

import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.product.ProductVariantRepository;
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

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.PUBLIC_PRODUCTS_PATH;
import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.assertProblem;
import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.assertValidationErrorOn;
import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.variantPath;
import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.variantsPath;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.variantBody;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.variantUpdateBody;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AdminProductVariantApiIntegrationTests {

    private static final String UNKNOWN_ID = "6a0000000000000000000fff";
    private static final int PARALLEL_REQUESTS = 6;

    @LocalServerPort
    private int port;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

    private AdminCatalogApiTestClient client;
    private CartApiTestClient cartClient;
    private String topsId;
    private String productId;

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
        productId = client.createProduct("oxford-shirt", topsId);
    }

    private CartApiTestResponse createVariant(String targetProductId, String body) {
        return client.asAdmin("POST", variantsPath(targetProductId), body);
    }

    private CartApiTestResponse publicDetails() {
        return client.publicGet(PUBLIC_PRODUCTS_PATH + "/oxford-shirt");
    }

    private static String withStockAndActive(String body) {
        return body.substring(0, body.length() - 1) + ",\"stockQuantity\":99,\"active\":true}";
    }

    private String insertVariantWithoutStock(boolean explicitNull) {
        ObjectId variantId = new ObjectId();
        Document variant = new Document("_id", variantId).append("productId", new ObjectId(productId))
                .append("sku", "LEGACY-NVY-M").append("size", "M")
                .append("color", new Document("code", "navy").append("name", new Document("en", "Navy")))
                .append("active", true).append("displayOrder", 0);
        if (explicitNull) {
            variant.append("stockQuantity", null);
        }
        mongoTemplate.getCollection("product_variants").insertOne(variant);
        return variantId.toHexString();
    }

    private List<CartApiTestResponse> inParallel(IntFunction<CartApiTestResponse> request)
            throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(PARALLEL_REQUESTS)) {
            List<CompletableFuture<CartApiTestResponse>> futures = IntStream.range(0, PARALLEL_REQUESTS)
                    .mapToObj(index -> CompletableFuture.supplyAsync(() -> {
                        try {
                            start.await();
                        } catch (InterruptedException interrupted) {
                            Thread.currentThread().interrupt();
                            throw new IllegalStateException(interrupted);
                        }
                        return request.apply(index);
                    }, executor))
                    .toList();
            start.countDown();
            return futures.stream().map(CompletableFuture::join).toList();
        }
    }

    private int storedStock(String variantId) {
        return mongoTemplate.getCollection("product_variants").find(new Document("_id", new ObjectId(variantId)))
                .first().getInteger("stockQuantity");
    }

    @Test
    void createReturns201WithLocationAndTheVariant() {
        CartApiTestResponse response = createVariant(productId, variantBody("OXF-NVY-M", "M", "navy", 7, 3, true));

        assertThat(response.status()).isEqualTo(201);
        String variantId = response.read("$.id");
        assertThat(response.header("Location")).isEqualTo(variantPath(productId, variantId));
        assertThat(response.<String>read("$.sku")).isEqualTo("OXF-NVY-M");
        assertThat(response.<String>read("$.size")).isEqualTo("M");
        assertThat(response.<String>read("$.color.code")).isEqualTo("navy");
        assertThat(response.<String>read("$.color.name.ar")).isEqualTo("Color navy AR");
        assertThat(response.<Integer>read("$.stockQuantity")).isEqualTo(7);
        assertThat(response.<Integer>read("$.displayOrder")).isEqualTo(3);
        assertThat(mongoTemplate.getCollection("product_variants").find().first().get("productId"))
                .isInstanceOf(ObjectId.class);
        assertThat(client.getProduct(productId).<List<String>>read("$.variants[*].sku")).containsExactly("OXF-NVY-M");
    }

    @Test
    void oneSizeVariantIsStoredWithoutASize() {
        CartApiTestResponse response = createVariant(productId, variantBody("OXF-NVY", null, "navy", 1, 0, true));

        assertThat(response.status()).isEqualTo(201);
        assertThat(response.<Object>read("$.size")).isNull();
    }

    @Test
    void duplicateSizeAndColorReturns409() {
        client.createVariant(productId, "OXF-NVY-M", "M", "navy", 2, true);

        assertProblem(createVariant(productId, variantBody("OXF-NVY-M2", "M", "navy", 1, 1, false)), 409,
                "VARIANT_ALREADY_EXISTS");
        assertThat(mongoTemplate.getCollection("product_variants").countDocuments()).isEqualTo(1);
    }

    @Test
    void twoOneSizeVariantsOfTheSameColorAreDuplicates() {
        client.createVariant(productId, "OXF-NVY", null, "navy", 2, true);

        assertProblem(createVariant(productId, variantBody("OXF-NVY-2", null, "navy", 1, 1, true)), 409,
                "VARIANT_ALREADY_EXISTS");
    }

    @Test
    void sameSizeAndColorOnAnotherProductIsAllowed() {
        String otherProductId = client.createProduct("linen-shirt", topsId);
        client.createVariant(productId, "OXF-NVY-M", "M", "navy", 2, true);

        assertThat(createVariant(otherProductId, variantBody("LIN-NVY-M", "M", "navy", 1, 0, true)).status())
                .isEqualTo(201);
    }

    @Test
    void duplicateSkuAcrossProductsReturns409() {
        String otherProductId = client.createProduct("linen-shirt", topsId);
        client.createVariant(productId, "SHARED-SKU", "M", "navy", 2, true);

        assertProblem(createVariant(otherProductId, variantBody("SHARED-SKU", "L", "white", 1, 0, true)), 409,
                "SKU_EXISTS");
    }

    @Test
    void editingToAnotherVariantsSkuOrOptionsReturns409() {
        client.createVariant(productId, "OXF-NVY-M", "M", "navy", 2, true);
        String largeId = client.createVariant(productId, "OXF-NVY-L", "L", "navy", 2, true);

        assertProblem(client.asAdmin("PUT", variantPath(productId, largeId),
                variantUpdateBody("OXF-NVY-M", "L", "navy", 0)), 409, "SKU_EXISTS");
        assertProblem(client.asAdmin("PUT", variantPath(productId, largeId),
                variantUpdateBody("OXF-NVY-L", "M", "navy", 0)), 409, "VARIANT_ALREADY_EXISTS");
        assertThat(client.asAdmin("PUT", variantPath(productId, largeId),
                variantUpdateBody("OXF-NVY-L", "L", "navy", 5)).status()).isEqualTo(200);
    }

    @ParameterizedTest(name = "size={0}")
    @ValueSource(strings = {"m", "XXXL", "One Size", "48"})
    void sizeOutsideTheConfiguredListIsRejected(String size) {
        assertValidationErrorOn(createVariant(productId, variantBody("OXF-NVY-X", size, "navy", 1, 0, true)), "size");
    }

    @ParameterizedTest(name = "sku={0}")
    @ValueSource(strings = {"oxf-nvy-m", "OXF NVY", "-OXF", "OXF--NVY", "OXF_NVY"})
    void malformedSkuIsRejected(String sku) {
        assertValidationErrorOn(createVariant(productId, variantBody(sku, "M", "navy", 1, 0, true)), "sku");
    }

    @Test
    void malformedColorIsRejected() {
        String badCode = variantBody("OXF-NVY-M", "M", "Navy Blue", 1, 0, true);
        String badHex = variantBody("OXF-NVY-M", "M", "navy", 1, 0, true).replace("#1E3A8A", "blue");
        String missingColorLanguage = variantBody("OXF-NVY-M", "M", "navy", 1, 0, true)
                .replace(",\"ar\":\"Color navy AR\"", "");

        assertValidationErrorOn(createVariant(productId, badCode), "color.code");
        assertValidationErrorOn(createVariant(productId, badHex), "color.hexCode");
        assertValidationErrorOn(createVariant(productId, missingColorLanguage), "color.name");
    }

    @Test
    void negativeOrNonIntegerInitialStockIsRejected() {
        String fractional = variantBody("OXF-NVY-M", "M", "navy", 1, 0, true)
                .replace("\"stockQuantity\":1", "\"stockQuantity\":1.5");
        String quoted = variantBody("OXF-NVY-M", "M", "navy", 1, 0, true)
                .replace("\"stockQuantity\":1", "\"stockQuantity\":\"1\"");

        assertValidationErrorOn(createVariant(productId, variantBody("OXF-NVY-M", "M", "navy", -1, 0, true)),
                "stockQuantity");
        assertProblem(createVariant(productId, fractional), 400, "VALIDATION_ERROR");
        assertProblem(createVariant(productId, quoted), 400, "VALIDATION_ERROR");
        assertThat(mongoTemplate.getCollection("product_variants").countDocuments()).isZero();
    }

    @Test
    void variantOfAnotherProductReturns404OnEveryVariantEndpoint() {
        String otherProductId = client.createProduct("linen-shirt", topsId);
        String foreignVariantId = client.createVariant(otherProductId, "LIN-NVY-M", "M", "navy", 4, true);

        assertProblem(client.asAdmin("PUT", variantPath(productId, foreignVariantId),
                variantUpdateBody("LIN-NVY-M", "M", "navy", 9)), 404, "VARIANT_NOT_FOUND");
        assertProblem(client.setVariantActive(productId, foreignVariantId, false), 404, "VARIANT_NOT_FOUND");
        assertProblem(client.setStock(productId, foreignVariantId, 0, 4), 404, "VARIANT_NOT_FOUND");
        CartApiTestResponse untouched = client.getProduct(otherProductId);
        assertThat(untouched.<Boolean>read("$.variants[0].active")).isTrue();
        assertThat(untouched.<Integer>read("$.variants[0].stockQuantity")).isEqualTo(4);
        assertThat(untouched.<Integer>read("$.variants[0].displayOrder")).isZero();
    }

    @Test
    void unknownProductOrVariantReturns404AndMalformedIdsReturn400() {
        String variantId = client.createVariant(productId, "OXF-NVY-M", "M", "navy", 4, true);

        assertProblem(createVariant(UNKNOWN_ID, variantBody("OXF-NVY-L", "L", "navy", 1, 0, true)), 404,
                "PRODUCT_NOT_FOUND");
        assertProblem(client.setStock(UNKNOWN_ID, variantId, 1, 4), 404, "PRODUCT_NOT_FOUND");
        assertProblem(client.setStock(productId, UNKNOWN_ID, 1, 4), 404, "VARIANT_NOT_FOUND");
        assertProblem(client.setVariantActive(productId, UNKNOWN_ID, false), 404, "VARIANT_NOT_FOUND");
        assertValidationErrorOn(client.setStock(productId, "bad-id", 1, 4), "variantId");
        assertValidationErrorOn(client.setStock("bad-id", variantId, 1, 4), "productId");
    }

    @Test
    void editChangesOptionsButNeverStockOrStatus() {
        String variantId = client.createVariant(productId, "OXF-NVY-M", "M", "navy", 4, false);

        CartApiTestResponse updated = client.asAdmin("PUT", variantPath(productId, variantId),
                withStockAndActive(variantUpdateBody("OXF-WHT-L", "L", "white", 8)));

        assertThat(updated.status()).isEqualTo(200);
        assertThat(updated.<String>read("$.sku")).isEqualTo("OXF-WHT-L");
        assertThat(updated.<String>read("$.size")).isEqualTo("L");
        assertThat(updated.<String>read("$.color.code")).isEqualTo("white");
        assertThat(updated.<Integer>read("$.displayOrder")).isEqualTo(8);
        assertThat(updated.<Integer>read("$.stockQuantity")).isEqualTo(4);
        assertThat(updated.<Boolean>read("$.active")).isFalse();
        assertThat(storedStock(variantId)).isEqualTo(4);
    }

    @Test
    void editAfterACheckoutDecrementKeepsTheDecrementedStock() {
        String variantId = client.createVariant(productId, "OXF-NVY-M", "M", "navy", 5, true);
        assertThat(productVariantRepository.decrementStockIfAvailable(variantId, 2, Instant.now())).isTrue();

        CartApiTestResponse updated = client.asAdmin("PUT", variantPath(productId, variantId),
                variantUpdateBody("OXF-NVY-M", "M", "navy", 1));

        assertThat(updated.<Integer>read("$.stockQuantity")).isEqualTo(3);
        assertThat(storedStock(variantId)).isEqualTo(3);
    }

    @Test
    void setStockReturnsTheVariantAndIsVisibleInTheStorefront() {
        String variantId = client.createVariant(productId, "OXF-NVY-M", "M", "navy", 0, true);
        client.createVariant(productId, "OXF-NVY-L", "L", "navy", 1, true);
        client.setProductActive(productId, true);
        assertThat(publicDetails().<List<Boolean>>read("$.variants[?(@.size == 'M')].available")).containsExactly(false);

        CartApiTestResponse response = client.setStock(productId, variantId, 12, 0);

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.<Integer>read("$.stockQuantity")).isEqualTo(12);
        assertThat(response.header("Cache-Control")).contains("no-store");
        assertThat(storedStock(variantId)).isEqualTo(12);
        assertThat(publicDetails().<List<Boolean>>read("$.variants[?(@.size == 'M')].available")).containsExactly(true);
    }

    @Test
    void negativeOrMissingStockIsRejectedAndNothingChanges() {
        String variantId = client.createVariant(productId, "OXF-NVY-M", "M", "navy", 5, true);

        assertValidationErrorOn(client.setStock(productId, variantId, -1, 5), "stockQuantity");
        assertValidationErrorOn(client.setStock(productId, variantId, 3, -5), "expectedStockQuantity");
        assertValidationErrorOn(client.asAdmin("PUT", variantPath(productId, variantId) + "/stock",
                "{\"stockQuantity\":3}"), "expectedStockQuantity");
        assertProblem(client.asAdmin("PUT", variantPath(productId, variantId) + "/stock",
                "{\"stockQuantity\":2.5,\"expectedStockQuantity\":5}"), 400, "VALIDATION_ERROR");
        assertThat(storedStock(variantId)).isEqualTo(5);
    }

    @Test
    void staleExpectedStockReturns409WithTheCurrentValueAndCheckoutStillDecrementsAfterwards() {
        String variantId = client.createVariant(productId, "OXF-NVY-M", "M", "navy", 10, true);
        assertThat(productVariantRepository.decrementStockIfAvailable(variantId, 3, Instant.now())).isTrue();

        CartApiTestResponse conflict = client.setStock(productId, variantId, 20, 10);

        assertProblem(conflict, 409, "STOCK_CONFLICT");
        assertThat(conflict.<Integer>read("$.currentStockQuantity")).isEqualTo(7);
        assertThat(storedStock(variantId)).isEqualTo(7);
        assertThat(client.setStock(productId, variantId, 20, 7).<Integer>read("$.stockQuantity")).isEqualTo(20);
        assertThat(productVariantRepository.decrementStockIfAvailable(variantId, 4, Instant.now())).isTrue();
        assertThat(storedStock(variantId)).isEqualTo(16);
        assertProblem(client.setStock(productId, variantId, 0, 20), 409, "STOCK_CONFLICT");
    }

    @Test
    void parallelStockUpdatesWithTheSameExpectedValueLetExactlyOneWin() throws Exception {
        String variantId = client.createVariant(productId, "OXF-NVY-M", "M", "navy", 5, true);
        CountDownLatch start = new CountDownLatch(1);

        List<CartApiTestResponse> responses;
        try (ExecutorService executor = Executors.newFixedThreadPool(PARALLEL_REQUESTS)) {
            List<CompletableFuture<CartApiTestResponse>> futures = IntStream.range(0, PARALLEL_REQUESTS)
                    .mapToObj(index -> CompletableFuture.supplyAsync(() -> {
                        try {
                            start.await();
                        } catch (InterruptedException interrupted) {
                            Thread.currentThread().interrupt();
                            throw new IllegalStateException(interrupted);
                        }
                        return client.setStock(productId, variantId, 100 + index, 5);
                    }, executor))
                    .toList();
            start.countDown();
            responses = futures.stream().map(CompletableFuture::join).toList();
        }

        assertThat(responses).filteredOn(response -> response.status() == 200).hasSize(1);
        assertThat(responses).filteredOn(response -> response.status() == 409).hasSize(PARALLEL_REQUESTS - 1);
        int winner = responses.stream().filter(response -> response.status() == 200).findFirst().orElseThrow()
                .read("$.stockQuantity");
        assertThat(storedStock(variantId)).isEqualTo(winner);
    }

    @Test
    void deactivatedVariantIsHiddenFromTheStorefrontAndRejectedByTheCart() {
        String mediumId = client.createVariant(productId, "OXF-NVY-M", "M", "navy", 5, true);
        client.createVariant(productId, "OXF-NVY-L", "L", "navy", 5, true);
        client.setProductActive(productId, true);

        CartApiTestResponse deactivated = client.setVariantActive(productId, mediumId, false);

        assertThat(deactivated.status()).isEqualTo(200);
        assertThat(deactivated.<Boolean>read("$.active")).isFalse();
        assertThat(publicDetails().<List<String>>read("$.variants[*].size")).containsExactly("L");
        assertProblem(cartClient.addItem(cartClient.createCart(), mediumId, 1), 409, "VARIANT_UNAVAILABLE");
        assertThat(client.getProduct(productId).<List<String>>read("$.variants[*].sku"))
                .containsExactlyInAnyOrder("OXF-NVY-M", "OXF-NVY-L");
    }

    @Test
    void deactivatingTheLastActiveVariantKeepsTheProductVisibleWithNothingToBuy() {
        String variantId = client.createVariant(productId, "OXF-NVY-M", "M", "navy", 5, true);
        client.setProductActive(productId, true);

        CartApiTestResponse deactivated = client.setVariantActive(productId, variantId, false);

        assertThat(deactivated.status()).isEqualTo(200);
        assertThat(client.getProduct(productId).<Boolean>read("$.active")).isTrue();
        CartApiTestResponse details = publicDetails();
        assertThat(details.status()).isEqualTo(200);
        assertThat(details.<List<Object>>read("$.variants")).isEmpty();
        assertThat(client.publicGet(PUBLIC_PRODUCTS_PATH).<List<String>>read("$.items[*].slug"))
                .containsExactly("oxford-shirt");
        assertProblem(cartClient.addItem(cartClient.createCart(), variantId, 1), 409, "VARIANT_UNAVAILABLE");
    }

    @Test
    void settingEveryVariantToZeroStockKeepsTheProductVisibleAndUnavailable() {
        String mediumId = client.createVariant(productId, "OXF-NVY-M", "M", "navy", 2, true);
        String largeId = client.createVariant(productId, "OXF-NVY-L", "L", "navy", 1, true);
        client.setProductActive(productId, true);

        assertThat(client.setStock(productId, mediumId, 0, 2).status()).isEqualTo(200);
        assertThat(client.setStock(productId, largeId, 0, 1).status()).isEqualTo(200);

        assertThat(client.getProduct(productId).<Boolean>read("$.active")).isTrue();
        CartApiTestResponse details = publicDetails();
        assertThat(details.status()).isEqualTo(200);
        assertThat(details.<List<Boolean>>read("$.variants[*].available")).containsExactly(false, false);
        String cartId = cartClient.createCart();
        assertProblem(cartClient.addItem(cartId, mediumId, 1), 409, "VARIANT_UNAVAILABLE");
        assertProblem(cartClient.addItem(cartId, largeId, 1), 409, "VARIANT_UNAVAILABLE");
        assertThat(client.setStock(productId, largeId, 3, 0).status()).isEqualTo(200);
        assertThat(cartClient.addItem(cartId, largeId, 1).status()).isIn(200, 201);
    }

    @Test
    void reactivatedVariantIsSellableAgain() {
        String variantId = client.createVariant(productId, "OXF-NVY-M", "M", "navy", 5, true);
        client.setProductActive(productId, true);
        client.setVariantActive(productId, variantId, false);

        assertThat(client.setVariantActive(productId, variantId, true).<Boolean>read("$.active")).isTrue();

        assertThat(publicDetails().<List<Boolean>>read("$.variants[*].available")).containsExactly(true);
        assertThat(cartClient.addItem(cartClient.createCart(), variantId, 1).status()).isIn(200, 201);
    }

    @Test
    void parallelCreatesWithTheSameOptionsAndDifferentSkusLetExactlyOneWinWithVariantAlreadyExists()
            throws Exception {
        List<CartApiTestResponse> responses = inParallel(index -> createVariant(productId,
                variantBody("RACE-NVY-M-" + index, "M", "navy", 1, index, true)));

        assertThat(responses).filteredOn(response -> response.status() == 201).hasSize(1);
        assertThat(responses).filteredOn(response -> response.status() != 201).hasSize(PARALLEL_REQUESTS - 1)
                .allSatisfy(response -> assertProblem(response, 409, "VARIANT_ALREADY_EXISTS"));
        assertThat(mongoTemplate.getCollection("product_variants").countDocuments()).isEqualTo(1);
    }

    @Test
    void parallelOneSizeCreatesWithTheSameColorLetExactlyOneWin() throws Exception {
        List<CartApiTestResponse> responses = inParallel(index -> createVariant(productId,
                variantBody("RACE-NVY-" + index, null, "navy", 1, index, true)));

        assertThat(responses).filteredOn(response -> response.status() == 201).hasSize(1);
        assertThat(responses).filteredOn(response -> response.status() != 201)
                .allSatisfy(response -> assertProblem(response, 409, "VARIANT_ALREADY_EXISTS"));
    }

    @Test
    void parallelCreatesWithTheSameSkuAndDifferentOptionsLetExactlyOneWinWithSkuExists() throws Exception {
        List<String> sizes = List.of("XS", "S", "M", "L", "XL", "XXL");

        List<CartApiTestResponse> responses = inParallel(index -> createVariant(productId,
                variantBody("RACE-SKU", sizes.get(index), "navy", 1, index, true)));

        assertThat(responses).filteredOn(response -> response.status() == 201).hasSize(1);
        assertThat(responses).filteredOn(response -> response.status() != 201)
                .allSatisfy(response -> assertProblem(response, 409, "SKU_EXISTS"));
    }

    @Test
    void parallelEditsOntoTheSameOptionsLetExactlyOneWinWithVariantAlreadyExists() throws Exception {
        List<String> sizes = List.of("XS", "S", "M", "L", "XL", "XXL");
        List<String> variantIds = IntStream.range(0, PARALLEL_REQUESTS)
                .mapToObj(index -> client.createVariant(productId, "EDIT-NVY-" + index, sizes.get(index), "navy", 1,
                        true))
                .toList();

        List<CartApiTestResponse> responses = inParallel(index -> client.asAdmin("PUT",
                variantPath(productId, variantIds.get(index)),
                variantUpdateBody("EDIT-NVY-" + index, "M", "white", index)));

        assertThat(responses).filteredOn(response -> response.status() == 200).hasSize(1);
        assertThat(responses).filteredOn(response -> response.status() != 200)
                .allSatisfy(response -> assertProblem(response, 409, "VARIANT_ALREADY_EXISTS"));
    }

    @Test
    void createOverAPreInsertedDuplicateReturnsVariantAlreadyExists() {
        insertVariantWithoutStock(false);

        assertProblem(createVariant(productId, variantBody("OXF-NVY-M", "M", "navy", 1, 0, true)), 409,
                "VARIANT_ALREADY_EXISTS");
    }

    @Test
    void variantStoredWithoutStockAcceptsExpectedZeroAndReportsZeroOnConflict() {
        String variantId = insertVariantWithoutStock(false);

        CartApiTestResponse conflict = client.setStock(productId, variantId, 8, 5);
        CartApiTestResponse updated = client.setStock(productId, variantId, 8, 0);

        assertProblem(conflict, 409, "STOCK_CONFLICT");
        assertThat(conflict.<Integer>read("$.currentStockQuantity")).isZero();
        assertThat(updated.status()).isEqualTo(200);
        assertThat(updated.<Integer>read("$.stockQuantity")).isEqualTo(8);
        assertThat(storedStock(variantId)).isEqualTo(8);
    }

    @Test
    void variantStoredWithNullStockAcceptsExpectedZero() {
        String variantId = insertVariantWithoutStock(true);

        assertThat(client.setStock(productId, variantId, 3, 0).status()).isEqualTo(200);
        assertThat(storedStock(variantId)).isEqualTo(3);
    }

    @Test
    void expectedZeroDoesNotOverwriteAPositiveStoredStock() {
        String variantId = client.createVariant(productId, "OXF-NVY-M", "M", "navy", 4, true);

        CartApiTestResponse conflict = client.setStock(productId, variantId, 9, 0);

        assertProblem(conflict, 409, "STOCK_CONFLICT");
        assertThat(conflict.<Integer>read("$.currentStockQuantity")).isEqualTo(4);
        assertThat(storedStock(variantId)).isEqualTo(4);
    }

    @Test
    void stockAtTheConfiguredMaximumIsAcceptedAndAboveItIsRejected() {
        CartApiTestResponse atMaximum = createVariant(productId, variantBody("OXF-NVY-M", "M", "navy", 1000000, 0,
                true));
        CartApiTestResponse aboveMaximum = createVariant(productId, variantBody("OXF-NVY-L", "L", "navy", 1000001, 0,
                true));
        String variantId = atMaximum.read("$.id");

        assertThat(atMaximum.status()).isEqualTo(201);
        assertValidationErrorOn(aboveMaximum, "stockQuantity");
        assertThat(client.setStock(productId, variantId, 1000000, 1000000).status()).isEqualTo(200);
        assertValidationErrorOn(client.setStock(productId, variantId, 1000001, 1000000), "stockQuantity");
        assertValidationErrorOn(client.setStock(productId, variantId, 5, 1000001), "expectedStockQuantity");
        assertThat(storedStock(variantId)).isEqualTo(1000000);
        assertThat(mongoTemplate.getCollection("product_variants").countDocuments()).isEqualTo(1);
    }
}
