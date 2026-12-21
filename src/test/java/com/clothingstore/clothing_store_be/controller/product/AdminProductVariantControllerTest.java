package com.clothingstore.clothing_store_be.controller.product;

import com.clothingstore.clothing_store_be.config.SecurityConfig;
import com.clothingstore.clothing_store_be.dto.common.UpdateActiveStatusRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductColorRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductColorResponse;
import com.clothingstore.clothing_store_be.dto.product.AdminProductVariantCreateRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductVariantResponse;
import com.clothingstore.clothing_store_be.dto.product.AdminProductVariantUpdateRequest;
import com.clothingstore.clothing_store_be.dto.product.UpdateVariantStockRequest;
import com.clothingstore.clothing_store_be.exception.product.ProductNotFoundException;
import com.clothingstore.clothing_store_be.exception.product.SkuExistsException;
import com.clothingstore.clothing_store_be.exception.product.StockConflictException;
import com.clothingstore.clothing_store_be.exception.product.VariantAlreadyExistsException;
import com.clothingstore.clothing_store_be.exception.product.VariantNotFoundException;
import com.clothingstore.clothing_store_be.service.auth.ActiveAccountAuthenticationService;
import com.clothingstore.clothing_store_be.service.auth.ActiveAdminAuthenticationService;
import com.clothingstore.clothing_store_be.service.product.AdminProductVariantService;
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

import java.time.Instant;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@Import(SecurityConfig.class)
@WebMvcTest(controllers = AdminProductVariantController.class, properties = {
        "app.catalog.variants.allowed-sizes=S,M,L,42",
        "app.catalog.variants.max-sku-length=12",
        "app.catalog.variants.max-stock-quantity=1000"})
class AdminProductVariantControllerTest {

    private static final String PRODUCT_ID = "650000000000000000000100";
    private static final String VARIANT_ID = "650000000000000000000200";
    private static final String ADMIN_ID = "650000000000000000000001";
    private static final String VARIANTS_PATH = "/api/v1/admin/products/" + PRODUCT_ID + "/variants";
    private static final Map<String, String> BLUE = Map.of("he", "כחול", "en", "Blue", "ar", "أزرق");
    private static final AdminProductVariantResponse VARIANT = new AdminProductVariantResponse(VARIANT_ID,
            "SHIRT-BLU-M", "M", new AdminProductColorResponse("blue", BLUE, "#1E3A8A"), 10, true, 1,
            Instant.parse("2026-12-01T10:00:00Z"));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminProductVariantService adminProductVariantService;

    @MockitoBean
    private ActiveAdminAuthenticationService activeAdminAuthenticationService;

    @MockitoBean
    private ActiveAccountAuthenticationService activeAccountAuthenticationService;

    private static RequestPostProcessor admin() {
        return jwt().jwt(token -> token.subject(ADMIN_ID)).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private static String createBody(String overrides) {
        return "{\"sku\":\"SHIRT-BLU-M\",\"size\":\"M\",\"color\":{\"code\":\"blue\","
                + "\"name\":{\"he\":\"כחול\",\"en\":\"Blue\",\"ar\":\"أزرق\"},\"hexCode\":\"#1E3A8A\"},"
                + "\"stockQuantity\":10,\"displayOrder\":1,\"active\":true" + overrides + "}";
    }

    @Test
    void createReturns201WithLocationAndPassesTheAdminId() throws Exception {
        AdminProductVariantCreateRequest request = new AdminProductVariantCreateRequest("SHIRT-BLU-M", "M",
                new AdminProductColorRequest("blue", BLUE, "#1E3A8A"), 10, 1, true);
        when(adminProductVariantService.createVariant(PRODUCT_ID, request, ADMIN_ID)).thenReturn(VARIANT);

        mockMvc.perform(post(VARIANTS_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON).content(createBody("")))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, VARIANTS_PATH + "/" + VARIANT_ID))
                .andExpect(jsonPath("$.sku").value("SHIRT-BLU-M"))
                .andExpect(jsonPath("$.color.name.ar").value("أزرق"))
                .andExpect(jsonPath("$.stockQuantity").value(10));

        verify(adminProductVariantService).createVariant(PRODUCT_ID, request, ADMIN_ID);
    }

    @Test
    void oneSizeVariantWithoutSizeOrHexCodeIsAccepted() throws Exception {
        when(adminProductVariantService.createVariant(eq(PRODUCT_ID), any(), eq(ADMIN_ID))).thenReturn(VARIANT);

        mockMvc.perform(post(VARIANTS_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(",\"size\":null,\"color\":{\"code\":\"black\","
                                + "\"name\":{\"he\":\"שחור\",\"en\":\"Black\",\"ar\":\"أسود\"}}")))
                .andExpect(status().isCreated());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            ",\"sku\":null|sku",
            ",\"sku\":\"shirt-blu-m\"|sku",
            ",\"sku\":\"SHIRT_BLU\"|sku",
            ",\"sku\":\"SHIRT-BLU-M-XXXX\"|sku",
            ",\"size\":\"XXXL\"|size",
            ",\"size\":\"\"|size",
            ",\"size\":\"m\"|size",
            ",\"color\":null|color",
            ",\"color\":{\"code\":\"Blue\",\"name\":{\"he\":\"a\",\"en\":\"b\",\"ar\":\"c\"}}|color.code",
            ",\"color\":{\"name\":{\"he\":\"a\",\"en\":\"b\",\"ar\":\"c\"}}|color.code",
            ",\"color\":{\"code\":\"blue\",\"name\":{\"en\":\"Blue\"}}|color.name",
            ",\"color\":{\"code\":\"blue\"}|color.name",
            ",\"color\":{\"code\":\"blue\",\"name\":{\"he\":\"a\",\"en\":\"b\",\"ar\":\"c\"},\"hexCode\":\"blue\"}|color.hexCode",
            ",\"color\":{\"code\":\"blue\",\"name\":{\"he\":\"a\",\"en\":\"b\",\"ar\":\"c\"},\"hexCode\":\"#12345\"}|color.hexCode",
            ",\"stockQuantity\":-1|stockQuantity",
            ",\"stockQuantity\":null|stockQuantity",
            ",\"stockQuantity\":1.5|stockQuantity",
            ",\"stockQuantity\":\"5\"|stockQuantity",
            ",\"stockQuantity\":1001|stockQuantity",
            ",\"displayOrder\":-1|displayOrder",
            ",\"active\":null|active"})
    void invalidCreateBodyIsAValidationError(String overrides, String field) throws Exception {
        mockMvc.perform(post(VARIANTS_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(overrides)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[0].field").value(field));

        verifyNoInteractions(adminProductVariantService);
    }

    @Test
    void sizeOutsideTheConfiguredListNamesTheAllowedSizes() throws Exception {
        mockMvc.perform(post(VARIANTS_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(",\"size\":\"XXXL\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].message").value("must be one of: S, M, L, 42"));
    }

    @Test
    void duplicateOptionsDuplicateSkuAndUnknownProductAreReported() throws Exception {
        when(adminProductVariantService.createVariant(eq(PRODUCT_ID), any(), eq(ADMIN_ID)))
                .thenThrow(new VariantAlreadyExistsException());
        mockMvc.perform(post(VARIANTS_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON).content(createBody("")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VARIANT_ALREADY_EXISTS"));

        when(adminProductVariantService.createVariant(eq(PRODUCT_ID), any(), eq(ADMIN_ID)))
                .thenThrow(new SkuExistsException());
        mockMvc.perform(post(VARIANTS_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON).content(createBody("")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SKU_EXISTS"));

        when(adminProductVariantService.createVariant(eq(PRODUCT_ID), any(), eq(ADMIN_ID)))
                .thenThrow(new ProductNotFoundException());
        mockMvc.perform(post(VARIANTS_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON).content(createBody("")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
    }

    @Test
    void updateNeverCarriesStockAndUnknownVariantIsNotFound() throws Exception {
        AdminProductVariantUpdateRequest request = new AdminProductVariantUpdateRequest("SHIRT-BLU-M", "L",
                new AdminProductColorRequest("blue", BLUE, "#1E3A8A"), 2);
        when(adminProductVariantService.updateVariant(PRODUCT_ID, VARIANT_ID, request, ADMIN_ID)).thenReturn(VARIANT);

        mockMvc.perform(put(VARIANTS_PATH + "/" + VARIANT_ID).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(",\"size\":\"L\",\"displayOrder\":2,\"stockQuantity\":999")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockQuantity").value(10));
        verify(adminProductVariantService).updateVariant(PRODUCT_ID, VARIANT_ID, request, ADMIN_ID);

        when(adminProductVariantService.updateVariant(PRODUCT_ID, VARIANT_ID, request, ADMIN_ID))
                .thenThrow(new VariantNotFoundException());
        mockMvc.perform(put(VARIANTS_PATH + "/" + VARIANT_ID).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(",\"size\":\"L\",\"displayOrder\":2")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("VARIANT_NOT_FOUND"));
    }

    @Test
    void malformedIdsAreValidationErrors() throws Exception {
        mockMvc.perform(put("/api/v1/admin/products/shirt/variants/" + VARIANT_ID).with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(createBody("")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("productId"));
        mockMvc.perform(patch(VARIANTS_PATH + "/v1/status").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("variantId"))
                .andExpect(jsonPath("$.errors[0].message").value("must be a valid product variant id"));

        verifyNoInteractions(adminProductVariantService);
    }

    @Test
    void statusUpdateReturnsTheVariant() throws Exception {
        when(adminProductVariantService.updateVariantStatus(PRODUCT_ID, VARIANT_ID, new UpdateActiveStatusRequest(false),
                ADMIN_ID)).thenReturn(VARIANT);

        mockMvc.perform(patch(VARIANTS_PATH + "/" + VARIANT_ID + "/status").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(VARIANT_ID));
    }

    @Test
    void stockUpdatePassesBothQuantitiesAndReturnsTheVariant() throws Exception {
        when(adminProductVariantService.updateVariantStock(PRODUCT_ID, VARIANT_ID,
                new UpdateVariantStockRequest(0, 10), ADMIN_ID)).thenReturn(VARIANT);

        mockMvc.perform(put(VARIANTS_PATH + "/" + VARIANT_ID + "/stock").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stockQuantity\":0,\"expectedStockQuantity\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(VARIANT_ID));

        verify(adminProductVariantService).updateVariantStock(PRODUCT_ID, VARIANT_ID,
                new UpdateVariantStockRequest(0, 10), ADMIN_ID);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "{\"stockQuantity\":-1,\"expectedStockQuantity\":10}|stockQuantity",
            "{\"stockQuantity\":5,\"expectedStockQuantity\":-1}|expectedStockQuantity",
            "{\"expectedStockQuantity\":10}|stockQuantity",
            "{\"stockQuantity\":5}|expectedStockQuantity",
            "{\"stockQuantity\":2.5,\"expectedStockQuantity\":10}|stockQuantity",
            "{\"stockQuantity\":\"5\",\"expectedStockQuantity\":10}|stockQuantity",
            "{\"stockQuantity\":1001,\"expectedStockQuantity\":10}|stockQuantity",
            "{\"stockQuantity\":5,\"expectedStockQuantity\":1001}|expectedStockQuantity",
            "{\"stockQuantity\":2147483647,\"expectedStockQuantity\":10}|stockQuantity"})
    void invalidStockBodyIsAValidationError(String body, String field) throws Exception {
        mockMvc.perform(put(VARIANTS_PATH + "/" + VARIANT_ID + "/stock").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[0].field").value(field));

        verifyNoInteractions(adminProductVariantService);
    }

    @Test
    void stockAtTheConfiguredMaximumIsAcceptedOnCreateAndStockUpdate() throws Exception {
        when(adminProductVariantService.createVariant(eq(PRODUCT_ID), any(), eq(ADMIN_ID))).thenReturn(VARIANT);
        when(adminProductVariantService.updateVariantStock(PRODUCT_ID, VARIANT_ID,
                new UpdateVariantStockRequest(1000, 1000), ADMIN_ID)).thenReturn(VARIANT);

        mockMvc.perform(post(VARIANTS_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(",\"stockQuantity\":1000")))
                .andExpect(status().isCreated());
        mockMvc.perform(put(VARIANTS_PATH + "/" + VARIANT_ID + "/stock").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stockQuantity\":1000,\"expectedStockQuantity\":1000}"))
                .andExpect(status().isOk());

        verify(adminProductVariantService).updateVariantStock(PRODUCT_ID, VARIANT_ID,
                new UpdateVariantStockRequest(1000, 1000), ADMIN_ID);
    }

    @Test
    void stockAboveTheConfiguredMaximumNamesTheLimit() throws Exception {
        mockMvc.perform(put(VARIANTS_PATH + "/" + VARIANT_ID + "/stock").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stockQuantity\":1001,\"expectedStockQuantity\":10}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("stockQuantity"))
                .andExpect(jsonPath("$.errors[0].message").value("must be at most 1000"));

        verifyNoInteractions(adminProductVariantService);
    }

    @Test
    void staleExpectedStockIsAConflictWithTheCurrentStock() throws Exception {
        when(adminProductVariantService.updateVariantStock(eq(PRODUCT_ID), eq(VARIANT_ID), any(), eq(ADMIN_ID)))
                .thenThrow(new StockConflictException(8));

        mockMvc.perform(put(VARIANTS_PATH + "/" + VARIANT_ID + "/stock").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stockQuantity\":20,\"expectedStockQuantity\":10}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STOCK_CONFLICT"))
                .andExpect(jsonPath("$.currentStockQuantity").value(8));
    }

    @Test
    void stockUpdateWithoutAdminTokenIsRejected() throws Exception {
        mockMvc.perform(put(VARIANTS_PATH + "/" + VARIANT_ID + "/stock").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stockQuantity\":20,\"expectedStockQuantity\":10}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put(VARIANTS_PATH + "/" + VARIANT_ID + "/stock")
                        .with(jwt().jwt(token -> token.subject(ADMIN_ID))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stockQuantity\":20,\"expectedStockQuantity\":10}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminProductVariantService);
    }

    @Test
    void missingTokenIs401AndCustomerTokenIs403WithoutCallingTheService() throws Exception {
        mockMvc.perform(post(VARIANTS_PATH).contentType(MediaType.APPLICATION_JSON).content(createBody("")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
        mockMvc.perform(patch(VARIANTS_PATH + "/" + VARIANT_ID + "/status")
                        .with(jwt().jwt(token -> token.subject(ADMIN_ID))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        verifyNoInteractions(adminProductVariantService);
    }
}
