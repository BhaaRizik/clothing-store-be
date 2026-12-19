package com.clothingstore.clothing_store_be;

import lombok.RequiredArgsConstructor;

import java.util.List;

import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.categoryBody;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.productBody;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.statusBody;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.stockBody;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.variantBody;
import static org.assertj.core.api.Assertions.assertThat;

@RequiredArgsConstructor
public class AdminCatalogApiTestClient {

    public static final String CATEGORIES_PATH = "/api/v1/admin/categories";
    public static final String PRODUCTS_PATH = "/api/v1/admin/products";
    public static final String PUBLIC_CATEGORIES_PATH = "/api/v1/categories";
    public static final String PUBLIC_PRODUCTS_PATH = "/api/v1/products";
    public static final String JSON = "application/json";

    private final AdminApiTestFixtures fixtures;
    private final String adminToken;

    public static String categoryPath(String categoryId) {
        return CATEGORIES_PATH + "/" + categoryId;
    }

    public static String productPath(String productId) {
        return PRODUCTS_PATH + "/" + productId;
    }

    public static String variantsPath(String productId) {
        return productPath(productId) + "/variants";
    }

    public static String variantPath(String productId, String variantId) {
        return variantsPath(productId) + "/" + variantId;
    }

    public CartApiTestResponse asAdmin(String method, String path, String body) {
        return withToken(method, path, body, adminToken);
    }

    public CartApiTestResponse withToken(String method, String path, String body, String token) {
        String contentType = body == null ? null : JSON;
        if (token == null) {
            return fixtures.send(method, path, contentType, body, "Accept-Language", "en");
        }
        return fixtures.send(method, path, contentType, body, "Accept-Language", "en",
                AdminApiTestFixtures.AUTHORIZATION, AdminApiTestFixtures.BEARER + token);
    }

    public CartApiTestResponse publicGet(String path) {
        return fixtures.send("GET", path, null, null, "Accept-Language", "en");
    }

    public String createCategory(String slug, boolean active) {
        CartApiTestResponse response = asAdmin("POST", CATEGORIES_PATH, categoryBody(slug, "Category " + slug, 1, active));
        assertThat(response.status()).as(response.body()).isEqualTo(201);
        return response.read("$.id");
    }

    public String createProduct(String slug, String categoryId) {
        CartApiTestResponse response = asAdmin("POST", PRODUCTS_PATH, productBody(slug, categoryId));
        assertThat(response.status()).as(response.body()).isEqualTo(201);
        return response.read("$.id");
    }

    public String createVariant(String productId, String sku, String size, String colorCode, int stockQuantity,
            boolean active) {
        CartApiTestResponse response = asAdmin("POST", variantsPath(productId),
                variantBody(sku, size, colorCode, stockQuantity, 0, active));
        assertThat(response.status()).as(response.body()).isEqualTo(201);
        return response.read("$.id");
    }

    public CartApiTestResponse setCategoryActive(String categoryId, boolean active) {
        return asAdmin("PATCH", categoryPath(categoryId) + "/status", statusBody(active));
    }

    public CartApiTestResponse setProductActive(String productId, boolean active) {
        return asAdmin("PATCH", productPath(productId) + "/status", statusBody(active));
    }

    public CartApiTestResponse setVariantActive(String productId, String variantId, boolean active) {
        return asAdmin("PATCH", variantPath(productId, variantId) + "/status", statusBody(active));
    }

    public CartApiTestResponse setStock(String productId, String variantId, int stockQuantity,
            int expectedStockQuantity) {
        return asAdmin("PUT", variantPath(productId, variantId) + "/stock",
                stockBody(stockQuantity, expectedStockQuantity));
    }

    public CartApiTestResponse getProduct(String productId) {
        return asAdmin("GET", productPath(productId), null);
    }

    public String createActiveProduct(String slug, String categoryId, String sku, int stockQuantity) {
        String productId = createProduct(slug, categoryId);
        createVariant(productId, sku, "M", "navy", stockQuantity, true);
        CartApiTestResponse activation = setProductActive(productId, true);
        assertThat(activation.status()).as(activation.body()).isEqualTo(200);
        return productId;
    }

    public static void assertProblem(CartApiTestResponse response, int status, String code) {
        assertThat(response.status()).as(response.body()).isEqualTo(status);
        assertThat(response.header("Content-Type")).startsWith(AdminApiTestFixtures.PROBLEM_JSON);
        assertThat(response.<String>read("$.code")).isEqualTo(code);
    }

    public static void assertValidationErrorOn(CartApiTestResponse response, String fieldPrefix) {
        assertProblem(response, 400, "VALIDATION_ERROR");
        assertThat(response.<List<String>>read("$.errors[*].field"))
                .anySatisfy(field -> assertThat(field).startsWith(fieldPrefix));
    }
}
