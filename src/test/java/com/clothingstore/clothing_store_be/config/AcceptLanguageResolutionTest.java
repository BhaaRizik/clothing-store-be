package com.clothingstore.clothing_store_be.config;

import com.clothingstore.clothing_store_be.controller.category.CategoryController;
import com.clothingstore.clothing_store_be.exception.category.CategoryNotFoundException;
import com.clothingstore.clothing_store_be.service.category.CategoryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Locale;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@WebMvcTest(CategoryController.class)
class AcceptLanguageResolutionTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryService categoryService;

    @ParameterizedTest(name = "Accept-Language: {0} -> {1}")
    @CsvSource(delimiter = '|', value = {
            "he | he",
            "ar | ar",
            "en | en",
            "fr | en",
            "fr,ar;q=0.9,en;q=0.8 | ar",
            "he-IL | he",
            "ar-SA,ar;q=0.9 | ar",
            "en-US,en;q=0.9,he;q=0.8 | en",
            "de-DE,de;q=0.9 | en",
            "* | en"})
    void resolvesTheBestSupportedLanguageAndReportsIt(String acceptLanguage, String expectedLanguage) throws Exception {
        when(categoryService.listActiveCategories(any())).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/categories").header(HttpHeaders.ACCEPT_LANGUAGE, acceptLanguage))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_LANGUAGE, expectedLanguage))
                .andExpect(header().stringValues(HttpHeaders.VARY, hasItem(HttpHeaders.ACCEPT_LANGUAGE)));

        verify(categoryService).listActiveCategories(Locale.of(expectedLanguage));
    }

    @Test
    void missingHeaderResolvesToEnglish() throws Exception {
        when(categoryService.listActiveCategories(any())).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_LANGUAGE, "en"))
                .andExpect(header().stringValues(HttpHeaders.VARY, hasItem(HttpHeaders.ACCEPT_LANGUAGE)));

        verify(categoryService).listActiveCategories(Locale.ENGLISH);
    }

    @Test
    void localeIsPassedToSlugLookups() throws Exception {
        when(categoryService.getActiveCategory("men", Locale.of("he"))).thenThrow(new CategoryNotFoundException());

        mockMvc.perform(get("/api/v1/categories/men").header(HttpHeaders.ACCEPT_LANGUAGE, "he"))
                .andExpect(status().isNotFound())
                .andExpect(header().stringValues(HttpHeaders.VARY, hasItem(HttpHeaders.ACCEPT_LANGUAGE)))
                .andExpect(header().doesNotExist(HttpHeaders.CONTENT_LANGUAGE));

        verify(categoryService).getActiveCategory("men", Locale.of("he"));
    }

    @Test
    void englishOnlyValidationProblemVariesByLanguageWithoutClaimingTheRequestedLanguage() throws Exception {
        mockMvc.perform(get("/api/v1/categories/MEN").header(HttpHeaders.ACCEPT_LANGUAGE, "he"))
                .andExpect(status().isBadRequest())
                .andExpect(header().stringValues(HttpHeaders.VARY, hasItem(HttpHeaders.ACCEPT_LANGUAGE)))
                .andExpect(header().doesNotExist(HttpHeaders.CONTENT_LANGUAGE));
    }

    @Test
    void unexpectedServerErrorProblemHasNoContentLanguage() throws Exception {
        when(categoryService.listActiveCategories(any())).thenThrow(new IllegalStateException("internal"));

        mockMvc.perform(get("/api/v1/categories").header(HttpHeaders.ACCEPT_LANGUAGE, "ar"))
                .andExpect(status().isInternalServerError())
                .andExpect(header().stringValues(HttpHeaders.VARY, hasItem(HttpHeaders.ACCEPT_LANGUAGE)))
                .andExpect(header().doesNotExist(HttpHeaders.CONTENT_LANGUAGE));
    }
}
