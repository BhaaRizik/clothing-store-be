package com.clothingstore.clothing_store_be;

import com.clothingstore.clothing_store_be.model.user.UserRole;
import com.clothingstore.clothing_store_be.repository.user.UserRepository;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.CATEGORIES_PATH;
import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.PRODUCTS_PATH;
import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.assertProblem;
import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.categoryPath;
import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.productPath;
import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.variantPath;
import static com.clothingstore.clothing_store_be.AdminCatalogApiTestClient.variantsPath;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.categoryBody;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.categoryUpdateBody;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.productBody;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.productUpdateBody;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.statusBody;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.stockBody;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.variantBody;
import static com.clothingstore.clothing_store_be.AdminCatalogTestBodies.variantUpdateBody;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AdminCatalogAuthorizationApiIntegrationTests {

    private static final List<String> CATALOG_COLLECTIONS = List.of("categories", "products", "product_variants", "users");

    @LocalServerPort
    private int port;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

    private AdminApiTestFixtures fixtures;
    private AdminCatalogApiTestClient client;
    private String customerToken;
    private String customerWithAdminClaimToken;
    private String categoryId;
    private String productId;
    private String variantId;

    @BeforeEach
    void seedCatalogAndUsers() {
        CATALOG_COLLECTIONS.forEach(collection -> mongoTemplate.getCollection(collection).deleteMany(new Document()));
        fixtures = new AdminApiTestFixtures(port, userRepository, jwtEncoder);
        String adminId = fixtures.saveUser(fixtures.uniqueEmail(), UserRole.ADMIN, true).id();
        String customerId = fixtures.saveUser(fixtures.uniqueEmail(), UserRole.CUSTOMER, true).id();
        client = new AdminCatalogApiTestClient(fixtures,
                fixtures.validToken(adminId, List.of(AdminApiTestFixtures.ADMIN_ROLE)));
        customerToken = fixtures.validToken(customerId, List.of(AdminApiTestFixtures.CUSTOMER_ROLE));
        customerWithAdminClaimToken = fixtures.validToken(customerId, List.of(AdminApiTestFixtures.ADMIN_ROLE));
        categoryId = client.createCategory("tops", true);
        productId = client.createProduct("oxford-shirt", categoryId);
        variantId = client.createVariant(productId, "OXF-NVY-M", "M", "navy", 5, true);
    }

    private List<AdminCatalogEndpointCall> everyCatalogEndpoint() {
        return List.of(
                new AdminCatalogEndpointCall("GET", CATEGORIES_PATH, null),
                new AdminCatalogEndpointCall("POST", CATEGORIES_PATH, categoryBody("bottoms", "Bottoms", 2, true)),
                new AdminCatalogEndpointCall("PUT", categoryPath(categoryId), categoryUpdateBody("Renamed tops", 3)),
                new AdminCatalogEndpointCall("PATCH", categoryPath(categoryId) + "/status", statusBody(true)),
                new AdminCatalogEndpointCall("GET", PRODUCTS_PATH, null),
                new AdminCatalogEndpointCall("GET", productPath(productId), null),
                new AdminCatalogEndpointCall("POST", PRODUCTS_PATH, productBody("linen-shirt", categoryId)),
                new AdminCatalogEndpointCall("PUT", productPath(productId),
                        productUpdateBody(categoryId, "Renamed shirt", "99.00", null, "[]")),
                new AdminCatalogEndpointCall("PATCH", productPath(productId) + "/status", statusBody(false)),
                new AdminCatalogEndpointCall("POST", variantsPath(productId), variantBody("OXF-NVY-L", "L", "navy", 2, 1, true)),
                new AdminCatalogEndpointCall("PUT", variantPath(productId, variantId), variantUpdateBody("OXF-NVY-M2", "M", "navy", 4)),
                new AdminCatalogEndpointCall("PATCH", variantPath(productId, variantId) + "/status", statusBody(true)),
                new AdminCatalogEndpointCall("PUT", variantPath(productId, variantId) + "/stock", stockBody(9, 5)));
    }

    private void assertCatalogUnchanged() {
        assertThat(mongoTemplate.getCollection("categories").countDocuments()).isEqualTo(1);
        assertThat(mongoTemplate.getCollection("products").countDocuments()).isEqualTo(1);
        assertThat(mongoTemplate.getCollection("product_variants").countDocuments()).isEqualTo(1);
        CartApiTestResponse product = client.getProduct(productId);
        assertThat(product.<String>read("$.name.en")).isEqualTo("Product oxford-shirt");
        assertThat(product.<String>read("$.variants[0].sku")).isEqualTo("OXF-NVY-M");
        assertThat(product.<Integer>read("$.variants[0].stockQuantity")).isEqualTo(5);
        assertThat(product.<Integer>read("$.variants[0].displayOrder")).isZero();
        assertThat(client.asAdmin("GET", CATEGORIES_PATH, null).<String>read("$[0].name.en")).isEqualTo("Category tops");
    }

    @Test
    void everyCatalogEndpointWithoutATokenGets401AndWritesNothing() {
        for (AdminCatalogEndpointCall call : everyCatalogEndpoint()) {
            CartApiTestResponse response = client.withToken(call.method(), call.path(), call.body(), null);
            assertProblem(response, 401, "AUTHENTICATION_REQUIRED");
            assertThat(response.header("WWW-Authenticate")).as(call.toString()).isEqualTo("Bearer");
        }

        assertCatalogUnchanged();
    }

    @Test
    void everyCatalogEndpointWithACustomerTokenGets401AndWritesNothing() {
        for (AdminCatalogEndpointCall call : everyCatalogEndpoint()) {
            assertProblem(client.withToken(call.method(), call.path(), call.body(), customerToken), 401,
                    "AUTHENTICATION_REQUIRED");
        }

        assertCatalogUnchanged();
    }

    @Test
    void anAdminRolesClaimOnACustomerAccountIsIgnoredOnEveryCatalogEndpoint() {
        for (AdminCatalogEndpointCall call : everyCatalogEndpoint()) {
            assertProblem(client.withToken(call.method(), call.path(), call.body(), customerWithAdminClaimToken), 401,
                    "AUTHENTICATION_REQUIRED");
        }

        assertCatalogUnchanged();
    }

    @Test
    void malformedTokenGets401OnEveryCatalogEndpoint() {
        for (AdminCatalogEndpointCall call : everyCatalogEndpoint()) {
            assertProblem(client.withToken(call.method(), call.path(), call.body(), "not-a-jwt"), 401,
                    "AUTHENTICATION_REQUIRED");
        }

        assertCatalogUnchanged();
    }

    @Test
    void adminSucceedsOnEveryCatalogEndpointWithNoStoreCaching() {
        List<Integer> expectedStatuses = List.of(200, 201, 200, 200, 200, 200, 201, 200, 200, 201, 200, 200, 200);
        List<AdminCatalogEndpointCall> calls = everyCatalogEndpoint();

        for (int index = 0; index < calls.size(); index++) {
            AdminCatalogEndpointCall call = calls.get(index);
            CartApiTestResponse response = client.asAdmin(call.method(), call.path(), call.body());
            assertThat(response.status()).as(call + " -> " + response.body()).isEqualTo(expectedStatuses.get(index));
            assertThat(response.header("Cache-Control")).as(call.toString()).contains("no-store");
        }
    }
}
