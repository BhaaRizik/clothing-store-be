package com.clothingstore.clothing_store_be.controller.product;

import com.clothingstore.clothing_store_be.config.SecurityConfig;
import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.dto.common.PageResponse;
import com.clothingstore.clothing_store_be.dto.common.UpdateActiveStatusRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductCreateRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductDetailsResponse;
import com.clothingstore.clothing_store_be.dto.product.AdminProductSummaryResponse;
import com.clothingstore.clothing_store_be.exception.category.CategoryNotFoundException;
import com.clothingstore.clothing_store_be.exception.product.ProductNotActivatableException;
import com.clothingstore.clothing_store_be.exception.product.ProductNotFoundException;
import com.clothingstore.clothing_store_be.exception.product.ProductSlugExistsException;
import com.clothingstore.clothing_store_be.service.auth.ActiveAccountAuthenticationService;
import com.clothingstore.clothing_store_be.service.auth.ActiveAdminAuthenticationService;
import com.clothingstore.clothing_store_be.service.product.AdminProductService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@Import(SecurityConfig.class)
@WebMvcTest(controllers = AdminProductController.class, properties = {
        "app.admin.products.pagination.max-page=3",
        "app.admin.products.pagination.max-page-size=5",
        "app.admin.products.pagination.default-page-size=4",
        "app.catalog.content.max-brand-length=5",
        "app.catalog.content.max-images-per-product=2",
        "app.catalog.content.max-image-alt-length=5",
        "app.catalog.search.max-query-length=10"})
class AdminProductControllerTest {

    private static final String PRODUCTS_PATH = "/api/v1/admin/products";
    private static final String PRODUCT_ID = "650000000000000000000100";
    private static final String CATEGORY_ID = "650000000000000000000010";
    private static final String ADMIN_ID = "650000000000000000000001";
    private static final Map<String, String> NAME = Map.of("he", "חולצה", "en", "Shirt", "ar", "قميص");
    private static final AdminProductDetailsResponse DETAILS = new AdminProductDetailsResponse(PRODUCT_ID, "shirt",
            NAME, Map.of(), CATEGORY_ID, "Acme", List.of(), new Money("129.90", "ILS"), null, false, true,
            Instant.parse("2026-12-01T10:00:00Z"), Instant.parse("2026-12-01T10:00:00Z"), List.of());

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminProductService adminProductService;

    @MockitoBean
    private ActiveAdminAuthenticationService activeAdminAuthenticationService;

    @MockitoBean
    private ActiveAccountAuthenticationService activeAccountAuthenticationService;

    private static RequestPostProcessor admin() {
        return jwt().jwt(token -> token.subject(ADMIN_ID)).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private static String createBody(String overrides) {
        return "{\"slug\":\"shirt\",\"name\":{\"he\":\"חולצה\",\"en\":\"Shirt\",\"ar\":\"قميص\"},"
                + "\"categoryId\":\"" + CATEGORY_ID + "\",\"images\":[],\"basePrice\":129.90,\"salePrice\":null,"
                + "\"featured\":true"
                + overrides + "}";
    }

    @Test
    void listUsesTheConfiguredDefaultsAndLocalizedNames() throws Exception {
        when(adminProductService.listProducts(null, null, null, 0, 4, Locale.ENGLISH)).thenReturn(new PageResponse<>(
                List.of(new AdminProductSummaryResponse(PRODUCT_ID, "shirt", "Shirt", CATEGORY_ID, "Men",
                        new Money("129.90", "ILS"), null, true, false, 3, 12, Instant.parse("2026-12-02T10:00:00Z"))),
                0, 4, 1, 1));

        mockMvc.perform(get(PRODUCTS_PATH).with(admin()))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")))
                .andExpect(jsonPath("$.items[0].id").value(PRODUCT_ID))
                .andExpect(jsonPath("$.items[0].name").value("Shirt"))
                .andExpect(jsonPath("$.items[0].categoryName").value("Men"))
                .andExpect(jsonPath("$.items[0].basePrice.amount").value("129.90"))
                .andExpect(jsonPath("$.items[0].salePrice").isEmpty())
                .andExpect(jsonPath("$.items[0].variantCount").value(3))
                .andExpect(jsonPath("$.items[0].totalStock").value(12))
                .andExpect(jsonPath("$.size").value(4));
    }

    @Test
    void listPassesEveryFilterAndTheLanguage() throws Exception {
        when(adminProductService.listProducts("shirt", CATEGORY_ID, false, 3, 5, Locale.of("he")))
                .thenReturn(new PageResponse<>(List.of(), 3, 5, 0, 0));

        mockMvc.perform(get(PRODUCTS_PATH).with(admin()).header(HttpHeaders.ACCEPT_LANGUAGE, "he")
                        .param("q", "shirt").param("categoryId", CATEGORY_ID).param("active", "false")
                        .param("page", "3").param("size", "5"))
                .andExpect(status().isOk());

        verify(adminProductService).listProducts("shirt", CATEGORY_ID, false, 3, 5, Locale.of("he"));
    }

    @ParameterizedTest
    @CsvSource({"page,-1", "page,4", "size,0", "size,6", "categoryId,men", "active,maybe", "q,abcdefghijk"})
    void invalidListParameterIsAValidationError(String parameter, String value) throws Exception {
        mockMvc.perform(get(PRODUCTS_PATH).with(admin()).param(parameter, value))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[0].field").value(parameter));

        verifyNoInteractions(adminProductService);
    }

    @Test
    void detailsUnknownProductAndMalformedId() throws Exception {
        when(adminProductService.getProduct(PRODUCT_ID)).thenReturn(DETAILS);
        mockMvc.perform(get(PRODUCTS_PATH + "/" + PRODUCT_ID).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name.ar").value("قميص"))
                .andExpect(jsonPath("$.variants").isArray());

        when(adminProductService.getProduct(PRODUCT_ID)).thenThrow(new ProductNotFoundException());
        mockMvc.perform(get(PRODUCTS_PATH + "/" + PRODUCT_ID).with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(get(PRODUCTS_PATH + "/shirt").with(admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("productId"))
                .andExpect(jsonPath("$.errors[0].message").value("must be a valid product id"));
    }

    @Test
    void createReturns201WithLocationAndAcceptsPlainDecimalPrices() throws Exception {
        AdminProductCreateRequest request = new AdminProductCreateRequest("shirt", NAME, null, CATEGORY_ID, null,
                List.of(), new BigDecimal("129.90"), null, true);
        when(adminProductService.createProduct(request, ADMIN_ID)).thenReturn(DETAILS);

        mockMvc.perform(post(PRODUCTS_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON).content(createBody("")))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, PRODUCTS_PATH + "/" + PRODUCT_ID))
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.basePrice.amount").value("129.90"));

        verify(adminProductService).createProduct(request, ADMIN_ID);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            ",\"basePrice\":0|basePrice",
            ",\"basePrice\":-1|basePrice",
            ",\"basePrice\":10.999|basePrice",
            ",\"basePrice\":100000000.00|basePrice",
            ",\"basePrice\":null|basePrice",
            ",\"basePrice\":{\"amount\":\"10.00\",\"currency\":\"ILS\"}|basePrice",
            ",\"salePrice\":129.90|salePrice",
            ",\"salePrice\":200|salePrice",
            ",\"salePrice\":0|salePrice",
            ",\"categoryId\":\"men\"|categoryId",
            ",\"categoryId\":null|categoryId",
            ",\"brand\":\" \"|brand",
            ",\"brand\":\"abcdef\"|brand",
            ",\"featured\":null|featured",
            ",\"slug\":\"Shirt\"|slug",
            ",\"name\":{\"en\":\"Shirt\"}|name",
            ",\"description\":{\"de\":\"Hemd\"}|description",
            ",\"images\":null|images",
            ",\"images\":[{\"url\":\"/images/a.svg\"},{\"url\":\"/images/b.svg\"},{\"url\":\"/images/c.svg\"}]|images",
            ",\"images\":[null]|images[0]",
            ",\"images\":[{\"url\":\"javascript:alert(1)\"}]|images[0].url",
            ",\"images\":[{\"url\":\"http://cdn.example.com/a.jpg\"}]|images[0].url",
            ",\"images\":[{\"alt\":{\"en\":\"Front\"}}]|images[0].url",
            ",\"images\":[{\"url\":\"/images/a.svg\",\"alt\":{\"fr\":\"Face\"}}]|images[0].alt",
            ",\"images\":[{\"url\":\"/images/a.svg\",\"alt\":{\"en\":\"Front view\"}}]|images[0].alt",
            ",\"images\":[{\"url\":\"/images/a.svg\",\"color\":\"Light Blue\"}]|images[0].color"})
    void invalidCreateBodyIsAValidationError(String overrides, String field) throws Exception {
        mockMvc.perform(post(PRODUCTS_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(overrides)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[0].field").value(field));

        verifyNoInteractions(adminProductService);
    }

    @Test
    void imagesWithHttpsOrImagesPathAltTextAndColorAreAccepted() throws Exception {
        when(adminProductService.createProduct(any(), eq(ADMIN_ID))).thenReturn(DETAILS);

        mockMvc.perform(post(PRODUCTS_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(",\"images\":[{\"url\":\"https://cdn.example.com/a.jpg\",\"alt\":{\"he\":\"חזית\"},"
                                + "\"color\":\"light-blue\"},{\"url\":\"/images/catalog/b.svg\"}]")))
                .andExpect(status().isCreated());
    }

    @Test
    void salePriceNotBelowBasePriceExplainsTheRule() throws Exception {
        mockMvc.perform(post(PRODUCTS_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(",\"salePrice\":129.90")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].message").value("must be lower than basePrice"));
    }

    @Test
    void createConflictsAndUnknownCategory() throws Exception {
        when(adminProductService.createProduct(any(), eq(ADMIN_ID))).thenThrow(new ProductSlugExistsException());
        mockMvc.perform(post(PRODUCTS_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON).content(createBody("")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRODUCT_SLUG_EXISTS"));

        when(adminProductService.createProduct(any(), eq(ADMIN_ID))).thenThrow(new CategoryNotFoundException());
        mockMvc.perform(post(PRODUCTS_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON).content(createBody("")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
    }

    @Test
    void updateIgnoresTheSlugAndReturnsDetails() throws Exception {
        when(adminProductService.updateProduct(eq(PRODUCT_ID), any(), eq(ADMIN_ID))).thenReturn(DETAILS);

        mockMvc.perform(put(PRODUCTS_PATH + "/" + PRODUCT_ID).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(",\"slug\":\"renamed\"")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("shirt"));
    }

    @Test
    void statusUpdateAndNotActivatableConflict() throws Exception {
        when(adminProductService.updateProductStatus(PRODUCT_ID, new UpdateActiveStatusRequest(true), ADMIN_ID))
                .thenThrow(new ProductNotActivatableException(ErrorMessages.PRODUCT_NOT_ACTIVATABLE_DETAIL));
        when(adminProductService.updateProductStatus(PRODUCT_ID, new UpdateActiveStatusRequest(false), ADMIN_ID))
                .thenReturn(DETAILS);

        mockMvc.perform(patch(PRODUCTS_PATH + "/" + PRODUCT_ID + "/status").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":true}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_ACTIVATABLE"))
                .andExpect(jsonPath("$.detail").value(ErrorMessages.PRODUCT_NOT_ACTIVATABLE_DETAIL));
        mockMvc.perform(patch(PRODUCTS_PATH + "/" + PRODUCT_ID + "/status").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isOk());
    }

    @Test
    void missingTokenIs401AndCustomerTokenIs403WithoutCallingTheService() throws Exception {
        mockMvc.perform(get(PRODUCTS_PATH))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
        mockMvc.perform(post(PRODUCTS_PATH).contentType(MediaType.APPLICATION_JSON).content(createBody("")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put(PRODUCTS_PATH + "/" + PRODUCT_ID)
                        .with(jwt().jwt(token -> token.subject(ADMIN_ID))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON).content(createBody("")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        verifyNoInteractions(adminProductService);
    }
}
