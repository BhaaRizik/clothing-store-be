package com.clothingstore.clothing_store_be.controller.category;

import com.clothingstore.clothing_store_be.config.SecurityConfig;
import com.clothingstore.clothing_store_be.dto.category.AdminCategoryCreateRequest;
import com.clothingstore.clothing_store_be.dto.category.AdminCategoryResponse;
import com.clothingstore.clothing_store_be.dto.category.AdminCategoryUpdateRequest;
import com.clothingstore.clothing_store_be.dto.common.UpdateActiveStatusRequest;
import com.clothingstore.clothing_store_be.exception.category.CategoryHasActiveProductsException;
import com.clothingstore.clothing_store_be.exception.category.CategoryNotFoundException;
import com.clothingstore.clothing_store_be.exception.category.CategorySlugExistsException;
import com.clothingstore.clothing_store_be.service.auth.ActiveAccountAuthenticationService;
import com.clothingstore.clothing_store_be.service.auth.ActiveAdminAuthenticationService;
import com.clothingstore.clothing_store_be.service.category.AdminCategoryService;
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
import java.util.List;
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
@WebMvcTest(controllers = AdminCategoryController.class, properties = {
        "app.catalog.content.max-name-length=10",
        "app.catalog.content.max-description-length=20",
        "app.catalog.content.max-image-url-length=60"})
class AdminCategoryControllerTest {

    private static final String CATEGORIES_PATH = "/api/v1/admin/categories";
    private static final String CATEGORY_ID = "650000000000000000000010";
    private static final String ADMIN_ID = "650000000000000000000001";
    private static final Map<String, String> NAME = Map.of("he", "נשים", "en", "Women", "ar", "نساء");
    private static final AdminCategoryResponse CATEGORY = new AdminCategoryResponse(CATEGORY_ID, "women", NAME,
            Map.of("en", "For her"), "/images/catalog/category-women.svg", 10, true, 3, 2,
            Instant.parse("2026-12-01T10:00:00Z"), Instant.parse("2026-12-02T10:00:00Z"));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminCategoryService adminCategoryService;

    @MockitoBean
    private ActiveAdminAuthenticationService activeAdminAuthenticationService;

    @MockitoBean
    private ActiveAccountAuthenticationService activeAccountAuthenticationService;

    private static RequestPostProcessor admin() {
        return jwt().jwt(token -> token.subject(ADMIN_ID)).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private static String createBody(String slug, String name, String imageUrl) {
        return "{\"slug\":" + slug + ",\"name\":" + name + ",\"description\":{\"en\":\"For her\"},\"imageUrl\":"
                + imageUrl + ",\"displayOrder\":10,\"active\":true}";
    }

    private static String validName() {
        return "{\"he\":\"נשים\",\"en\":\"Women\",\"ar\":\"نساء\"}";
    }

    @Test
    void listReturnsEveryCategoryWithAllLanguagesAndCounts() throws Exception {
        when(adminCategoryService.listCategories()).thenReturn(List.of(CATEGORY));

        mockMvc.perform(get(CATEGORIES_PATH).with(admin()))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")))
                .andExpect(jsonPath("$[0].id").value(CATEGORY_ID))
                .andExpect(jsonPath("$[0].slug").value("women"))
                .andExpect(jsonPath("$[0].name.he").value("נשים"))
                .andExpect(jsonPath("$[0].name.ar").value("نساء"))
                .andExpect(jsonPath("$[0].active").value(true))
                .andExpect(jsonPath("$[0].productCount").value(3))
                .andExpect(jsonPath("$[0].activeProductCount").value(2))
                .andExpect(jsonPath("$[0].parentId").doesNotExist());
    }

    @Test
    void createReturns201WithLocationAndPassesTheAdminId() throws Exception {
        AdminCategoryCreateRequest request = new AdminCategoryCreateRequest("women", NAME, Map.of("en", "For her"),
                "/images/catalog/category-women.svg", 10, true);
        when(adminCategoryService.createCategory(request, ADMIN_ID)).thenReturn(CATEGORY);

        mockMvc.perform(post(CATEGORIES_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("\"women\"", validName(), "\"/images/catalog/category-women.svg\"")))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, CATEGORIES_PATH + "/" + CATEGORY_ID))
                .andExpect(jsonPath("$.id").value(CATEGORY_ID));

        verify(adminCategoryService).createCategory(request, ADMIN_ID);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "\"Women\"|{\"he\":\"a\",\"en\":\"b\",\"ar\":\"c\"}|null|slug",
            "\"wo men\"|{\"he\":\"a\",\"en\":\"b\",\"ar\":\"c\"}|null|slug",
            "null|{\"he\":\"a\",\"en\":\"b\",\"ar\":\"c\"}|null|slug",
            "\"women\"|{\"en\":\"b\",\"ar\":\"c\"}|null|name",
            "\"women\"|{\"he\":\" \",\"en\":\"b\",\"ar\":\"c\"}|null|name",
            "\"women\"|{\"he\":\"a\",\"en\":\"b\",\"ar\":\"c\",\"fr\":\"d\"}|null|name",
            "\"women\"|{\"he\":\"a\",\"en\":\"bbbbbbbbbbb\",\"ar\":\"c\"}|null|name",
            "\"women\"|null|null|name",
            "\"women\"|{\"he\":\"a\",\"en\":\"b\",\"ar\":\"c\"}|\"javascript:alert(1)\"|imageUrl",
            "\"women\"|{\"he\":\"a\",\"en\":\"b\",\"ar\":\"c\"}|\"http://cdn.example.com/a.jpg\"|imageUrl",
            "\"women\"|{\"he\":\"a\",\"en\":\"b\",\"ar\":\"c\"}|\"//cdn.example.com/a.jpg\"|imageUrl",
            "\"women\"|{\"he\":\"a\",\"en\":\"b\",\"ar\":\"c\"}|\"data:image/png;base64,AAAA\"|imageUrl"})
    void invalidCreateBodyIsAValidationError(String slug, String name, String imageUrl, String field)
            throws Exception {
        mockMvc.perform(post(CATEGORIES_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(slug, name, imageUrl)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[0].field").value(field));

        verifyNoInteractions(adminCategoryService);
    }

    @Test
    void missingNameLanguageListsTheSupportedLanguages() throws Exception {
        mockMvc.perform(post(CATEGORIES_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("\"women\"", "{\"en\":\"b\"}", "null")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"))
                .andExpect(jsonPath("$.errors[0].message")
                        .value("must have non-blank text for every supported language: he, en, ar"));
    }

    @Test
    void descriptionLanguagesAreOptionalButLimited() throws Exception {
        mockMvc.perform(post(CATEGORIES_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\":\"women\",\"name\":" + validName()
                                + ",\"description\":{\"en\":\"123456789012345678901\"},\"displayOrder\":1,\"active\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("description"))
                .andExpect(jsonPath("$.errors[0].message").value("must be at most 20 characters in each language"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"\"displayOrder\":-1|displayOrder", "\"displayOrder\":1.5|displayOrder",
            "\"displayOrder\":null|displayOrder"})
    void invalidDisplayOrderIsAValidationError(String displayOrder, String field) throws Exception {
        mockMvc.perform(post(CATEGORIES_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\":\"women\",\"name\":" + validName() + "," + displayOrder + ",\"active\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value(field));
    }

    @Test
    void duplicateSlugIsAConflict() throws Exception {
        when(adminCategoryService.createCategory(any(), eq(ADMIN_ID))).thenThrow(new CategorySlugExistsException());

        mockMvc.perform(post(CATEGORIES_PATH).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("\"women\"", validName(), "null")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CATEGORY_SLUG_EXISTS"));
    }

    @Test
    void updatePassesTheBodyAndUnknownIdIsNotFound() throws Exception {
        AdminCategoryUpdateRequest request = new AdminCategoryUpdateRequest(NAME, null, null, 5);
        when(adminCategoryService.updateCategory(CATEGORY_ID, request, ADMIN_ID)).thenReturn(CATEGORY);

        mockMvc.perform(put(CATEGORIES_PATH + "/" + CATEGORY_ID).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":" + validName() + ",\"displayOrder\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("women"));

        when(adminCategoryService.updateCategory(CATEGORY_ID, request, ADMIN_ID))
                .thenThrow(new CategoryNotFoundException());
        mockMvc.perform(put(CATEGORIES_PATH + "/" + CATEGORY_ID).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":" + validName() + ",\"displayOrder\":5}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
    }

    @Test
    void malformedCategoryIdIsAValidationError() throws Exception {
        mockMvc.perform(put(CATEGORIES_PATH + "/women").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":" + validName() + ",\"displayOrder\":5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("categoryId"))
                .andExpect(jsonPath("$.errors[0].message").value("must be a valid category id"));
        mockMvc.perform(patch(CATEGORIES_PATH + "/women/status").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("categoryId"));

        verifyNoInteractions(adminCategoryService);
    }

    @Test
    void statusUpdateReturnsTheCategoryAndActiveProductsAreAConflict() throws Exception {
        when(adminCategoryService.updateCategoryStatus(CATEGORY_ID, new UpdateActiveStatusRequest(true), ADMIN_ID))
                .thenReturn(CATEGORY);
        when(adminCategoryService.updateCategoryStatus(CATEGORY_ID, new UpdateActiveStatusRequest(false), ADMIN_ID))
                .thenThrow(new CategoryHasActiveProductsException());

        mockMvc.perform(patch(CATEGORIES_PATH + "/" + CATEGORY_ID + "/status").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
        mockMvc.perform(patch(CATEGORIES_PATH + "/" + CATEGORY_ID + "/status").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CATEGORY_HAS_ACTIVE_PRODUCTS"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"{}", "{\"active\":null}", "{\"active\":\"yes\"}"})
    void invalidStatusBodyIsAValidationError(String body) throws Exception {
        mockMvc.perform(patch(CATEGORIES_PATH + "/" + CATEGORY_ID + "/status").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        verifyNoInteractions(adminCategoryService);
    }

    @Test
    void missingTokenIs401AndCustomerTokenIs403WithoutCallingTheService() throws Exception {
        mockMvc.perform(get(CATEGORIES_PATH))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
        mockMvc.perform(post(CATEGORIES_PATH).contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("\"women\"", validName(), "null")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch(CATEGORIES_PATH + "/" + CATEGORY_ID + "/status")
                        .with(jwt().jwt(token -> token.subject(ADMIN_ID))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        verifyNoInteractions(adminCategoryService);
    }
}
