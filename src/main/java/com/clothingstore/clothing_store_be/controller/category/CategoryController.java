package com.clothingstore.clothing_store_be.controller.category;

import com.clothingstore.clothing_store_be.constants.LocalizationConstants;
import com.clothingstore.clothing_store_be.dto.category.CategoryResponse;
import com.clothingstore.clothing_store_be.service.category.CategoryService;
import com.clothingstore.clothing_store_be.validation.CatalogSlug;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/categories")
@Tag(name = "Categories", description = "Public storefront categories")
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    @Operation(summary = "List active categories", description = "Sorted by displayOrder ascending, then name.")
    @ApiResponse(responseCode = "200", description = "Active categories")
    @Parameter(in = ParameterIn.HEADER, name = HttpHeaders.ACCEPT_LANGUAGE,
            description = LocalizationConstants.ACCEPT_LANGUAGE_DESCRIPTION,
            schema = @Schema(type = "string", example = LocalizationConstants.ACCEPT_LANGUAGE_EXAMPLE))
    public List<CategoryResponse> listCategories(Locale locale) {
        return categoryService.listActiveCategories(locale);
    }

    @GetMapping("/{slug}")
    @Operation(summary = "Get an active category by slug")
    @ApiResponse(responseCode = "200", description = "Category found")
    @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR: malformed slug, reported on field slug",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "CATEGORY_NOT_FOUND: unknown or inactive slug",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @Parameter(in = ParameterIn.HEADER, name = HttpHeaders.ACCEPT_LANGUAGE,
            description = LocalizationConstants.ACCEPT_LANGUAGE_DESCRIPTION,
            schema = @Schema(type = "string", example = LocalizationConstants.ACCEPT_LANGUAGE_EXAMPLE))
    public CategoryResponse getCategory(
            @Parameter(description = "Category slug: lowercase letters and digits in hyphen-separated words, "
                    + "at most ${app.catalog.slug.max-length} characters")
            @PathVariable @CatalogSlug String slug, Locale locale) {
        return categoryService.getActiveCategory(slug, locale);
    }
}
