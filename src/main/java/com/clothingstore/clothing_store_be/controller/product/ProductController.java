package com.clothingstore.clothing_store_be.controller.product;

import com.clothingstore.clothing_store_be.constants.LocalizationConstants;
import com.clothingstore.clothing_store_be.constants.ProductFilterConstants;
import com.clothingstore.clothing_store_be.constants.ProductSortParameters;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import com.clothingstore.clothing_store_be.dto.common.PageResponse;
import com.clothingstore.clothing_store_be.dto.product.ProductCardResponse;
import com.clothingstore.clothing_store_be.dto.product.ProductDetailsResponse;
import com.clothingstore.clothing_store_be.dto.product.ProductFiltersResponse;
import com.clothingstore.clothing_store_be.mapper.product.ProductFilterMapper;
import com.clothingstore.clothing_store_be.mapper.product.ProductSortMapper;
import com.clothingstore.clothing_store_be.service.product.ProductFilterService;
import com.clothingstore.clothing_store_be.service.product.ProductService;
import com.clothingstore.clothing_store_be.validation.CatalogSlug;
import com.clothingstore.clothing_store_be.validation.ConfiguredSearchQuery;
import com.clothingstore.clothing_store_be.validation.MaxConfiguredPage;
import com.clothingstore.clothing_store_be.validation.MaxConfiguredPageSize;
import com.clothingstore.clothing_store_be.validation.OrderedPriceRange;
import com.clothingstore.clothing_store_be.validation.ProductColorSelection;
import com.clothingstore.clothing_store_be.validation.ProductSizeSelection;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/products")
@Tag(name = "Products", description = "Public storefront products")
public class ProductController {

    private final ProductService productService;
    private final ProductFilterService productFilterService;
    private final ProductSortMapper productSortMapper;
    private final ProductFilterMapper productFilterMapper;

    @GetMapping
    @OrderedPriceRange
    @Operation(summary = "List active products as cards",
            description = "Paginated. Optional filters are combined with AND: category, featured, keyword search q, "
                    + "displayed-price range minPrice..maxPrice, sizes and colors. Several sizes or several colors "
                    + "match any of them; when sizes and colors are both given, one active in-stock variant must "
                    + "have a selected size and a selected color. The displayed price is the sale price when set, "
                    + "otherwise the base price, and price sorts use it.")
    @ApiResponse(responseCode = "200", description = "Page of product cards")
    @ApiResponse(responseCode = "400",
            description = "VALIDATION_ERROR: invalid page (0..${app.catalog.pagination.max-page}), "
                    + "size (1..${app.catalog.pagination.max-page-size}), sort, featured, a malformed category slug, "
                    + "q longer than ${app.catalog.search.max-query-length} characters, a negative or non-numeric "
                    + "minPrice or maxPrice, minPrice greater than maxPrice (reported on minPrice), or more than "
                    + "${app.catalog.filters.max-selected-values} or malformed sizes or colors; "
                    + "every invalid parameter is listed in errors",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "CATEGORY_NOT_FOUND: unknown or inactive category slug",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @Parameter(in = ParameterIn.HEADER, name = HttpHeaders.ACCEPT_LANGUAGE,
            description = LocalizationConstants.ACCEPT_LANGUAGE_DESCRIPTION,
            schema = @Schema(type = "string", example = LocalizationConstants.ACCEPT_LANGUAGE_EXAMPLE))
    public PageResponse<ProductCardResponse> listProducts(
            @Parameter(description = "Active category slug: lowercase letters and digits in hyphen-separated words, "
                    + "at most ${app.catalog.slug.max-length} characters")
            @RequestParam(required = false) @CatalogSlug String category,
            @Parameter(description = "Filter by featured flag") @RequestParam(required = false) Boolean featured,
            @Parameter(description = "Zero-based page index, 0..${app.catalog.pagination.max-page}")
            @RequestParam(defaultValue = "0") @Min(0) @MaxConfiguredPage int page,
            @Parameter(description = "Page size, 1..${app.catalog.pagination.max-page-size}")
            @RequestParam(defaultValue = "${app.catalog.pagination.default-page-size}") @Min(1) @MaxConfiguredPageSize int size,
            @Parameter(description = "newest | name | price_asc | price_desc; price sorts use the displayed price",
                    schema = @Schema(allowableValues = {ProductSortParameters.NEWEST, ProductSortParameters.NAME,
                            ProductSortParameters.PRICE_ASC, ProductSortParameters.PRICE_DESC},
                            defaultValue = ProductSortParameters.NEWEST))
            @RequestParam(defaultValue = ProductSortParameters.NEWEST)
            @Pattern(regexp = ValidationConstants.PRODUCT_SORT_PATTERN, message = ValidationConstants.PRODUCT_SORT_MESSAGE)
            String sort,
            @Parameter(description = "Keyword matched literally and case-insensitively against the product name in "
                    + "every supported language and the brand. Trimmed; blank means no search; at most "
                    + "${app.catalog.search.max-query-length} characters")
            @RequestParam(required = false) @ConfiguredSearchQuery String q,
            @Parameter(description = "Inclusive lower bound of the displayed price, a decimal of at least 0",
                    example = "50.00")
            @RequestParam(required = false) @PositiveOrZero @DecimalMax(ValidationConstants.MAX_PRICE_FILTER)
            BigDecimal minPrice,
            @Parameter(description = "Inclusive upper bound of the displayed price, a decimal of at least 0 and "
                    + "not below minPrice", example = "150.00")
            @RequestParam(required = false) @PositiveOrZero @DecimalMax(ValidationConstants.MAX_PRICE_FILTER)
            BigDecimal maxPrice,
            @Parameter(description = "Repeatable exact size, for example sizes=M&sizes=L; at most "
                    + "${app.catalog.filters.max-selected-values} values of at most 20 characters",
                    array = @ArraySchema(schema = @Schema(type = "string", example = "M")))
            @RequestParam(required = false) @ProductSizeSelection List<String> sizes,
            @Parameter(description = "Repeatable color code, for example colors=navy&colors=black; at most "
                    + "${app.catalog.filters.max-selected-values} lowercase kebab-case codes of at most 50 characters",
                    array = @ArraySchema(schema = @Schema(type = "string", example = "navy")))
            @RequestParam(required = false) @ProductColorSelection List<String> colors,
            Locale locale) {
        return productService.listProducts(category, featured,
                productFilterMapper.toProductFilter(q, minPrice, maxPrice, sizes, colors), page, size,
                productSortMapper.toProductSort(sort), locale);
    }

    @GetMapping(ProductFilterConstants.PRODUCT_FILTERS_PATH)
    @Operation(summary = "Get the filter options for the product listing",
            description = "Sizes, colors and displayed-price range of the active products matching category and q. "
                    + "Sizes and colors come only from active variants in stock; products without sizes are "
                    + "ignored for sizes. Sizes are ordered by ${app.catalog.filters.size-order}, then numeric sizes "
                    + "ascending, then the rest alphabetically; colors by localized name.")
    @ApiResponse(responseCode = "200", description = "Filter options; priceRange is null when no product matches")
    @ApiResponse(responseCode = "400",
            description = "VALIDATION_ERROR: a malformed category slug or q longer than "
                    + "${app.catalog.search.max-query-length} characters",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "CATEGORY_NOT_FOUND: unknown or inactive category slug",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @Parameter(in = ParameterIn.HEADER, name = HttpHeaders.ACCEPT_LANGUAGE,
            description = LocalizationConstants.ACCEPT_LANGUAGE_DESCRIPTION,
            schema = @Schema(type = "string", example = LocalizationConstants.ACCEPT_LANGUAGE_EXAMPLE))
    public ProductFiltersResponse getProductFilters(
            @Parameter(description = "Active category slug: lowercase letters and digits in hyphen-separated words, "
                    + "at most ${app.catalog.slug.max-length} characters")
            @RequestParam(required = false) @CatalogSlug String category,
            @Parameter(description = "Keyword, same rules as on the product listing")
            @RequestParam(required = false) @ConfiguredSearchQuery String q,
            Locale locale) {
        return productFilterService.getProductFilters(category, q, locale);
    }

    @GetMapping("/{slug}")
    @Operation(summary = "Get active product details by slug",
            description = "Includes the active variants ordered by displayOrder; available is true when the variant "
                    + "is in stock, stock counts are never exposed. Responds with Cache-Control: no-store.")
    @ApiResponse(responseCode = "200", description = "Product found, with variants (empty array when none)",
            headers = @Header(name = HttpHeaders.CACHE_CONTROL, description = "no-store",
                    schema = @Schema(type = "string")))
    @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR: malformed slug, reported on field slug",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "PRODUCT_NOT_FOUND: unknown or inactive slug",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @Parameter(in = ParameterIn.HEADER, name = HttpHeaders.ACCEPT_LANGUAGE,
            description = LocalizationConstants.ACCEPT_LANGUAGE_DESCRIPTION,
            schema = @Schema(type = "string", example = LocalizationConstants.ACCEPT_LANGUAGE_EXAMPLE))
    public ResponseEntity<ProductDetailsResponse> getProduct(
            @Parameter(description = "Product slug: lowercase letters and digits in hyphen-separated words, "
                    + "at most ${app.catalog.slug.max-length} characters")
            @PathVariable @CatalogSlug String slug, Locale locale) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(productService.getProduct(slug, locale));
    }
}
