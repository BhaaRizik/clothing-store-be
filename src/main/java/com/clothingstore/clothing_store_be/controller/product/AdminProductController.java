package com.clothingstore.clothing_store_be.controller.product;

import com.clothingstore.clothing_store_be.constants.AdminCatalogConstants;
import com.clothingstore.clothing_store_be.constants.LocalizationConstants;
import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import com.clothingstore.clothing_store_be.dto.common.PageResponse;
import com.clothingstore.clothing_store_be.dto.common.UpdateActiveStatusRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductCreateRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductDetailsResponse;
import com.clothingstore.clothing_store_be.dto.product.AdminProductSummaryResponse;
import com.clothingstore.clothing_store_be.dto.product.AdminProductUpdateRequest;
import com.clothingstore.clothing_store_be.service.product.AdminProductService;
import com.clothingstore.clothing_store_be.validation.ConfiguredSearchQuery;
import com.clothingstore.clothing_store_be.validation.MaxAdminProductPage;
import com.clothingstore.clothing_store_be.validation.MaxAdminProductPageSize;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Locale;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(AdminCatalogConstants.ADMIN_PRODUCTS_PATH)
@PreAuthorize(SecurityConstants.HAS_ROLE_ADMIN)
@SecurityRequirement(name = SecurityConstants.BEARER_SECURITY_SCHEME)
@Tag(name = "Admin products", description = "Product management for administrators")
@ApiResponse(responseCode = "401",
        description = "AUTHENTICATION_REQUIRED: missing, malformed, expired or invalid token, "
                + "or the account no longer exists, is inactive or is not an administrator",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
@ApiResponse(responseCode = "403", description = "ACCESS_DENIED: safety net only; tokens of accounts that are not active administrators get 401",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
public class AdminProductController {

    private final AdminProductService adminProductService;

    @GetMapping
    @Operation(summary = "List products",
            description = "Active and inactive products, most recently updated first. Filters are combined. "
                    + "Names are returned in the requested language.")
    @ApiResponse(responseCode = "200", description = "Page of product summaries")
    @ApiResponse(responseCode = "400",
            description = "VALIDATION_ERROR: invalid page (0..${app.admin.products.pagination.max-page}), "
                    + "size (1..${app.admin.products.pagination.max-page-size}), q, categoryId or active",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @Parameter(in = ParameterIn.HEADER, name = HttpHeaders.ACCEPT_LANGUAGE,
            description = LocalizationConstants.ACCEPT_LANGUAGE_DESCRIPTION,
            schema = @Schema(type = "string", example = LocalizationConstants.ACCEPT_LANGUAGE_EXAMPLE))
    public PageResponse<AdminProductSummaryResponse> listProducts(
            @Parameter(description = "Case-insensitive text matched against the name in every language and the brand, "
                    + "at most ${app.catalog.search.max-query-length} characters")
            @RequestParam(required = false) @ConfiguredSearchQuery String q,
            @Parameter(description = "Only products of this category id")
            @RequestParam(required = false)
            @Pattern(regexp = ValidationConstants.OBJECT_ID_REGEX, message = ValidationConstants.CATEGORY_ID_FORMAT_MESSAGE)
            String categoryId,
            @Parameter(description = "true for active products only, false for inactive products only")
            @RequestParam(required = false) Boolean active,
            @Parameter(description = "Zero-based page index, 0..${app.admin.products.pagination.max-page}")
            @RequestParam(defaultValue = "0") @Min(0) @MaxAdminProductPage int page,
            @Parameter(description = "Page size, 1..${app.admin.products.pagination.max-page-size}")
            @RequestParam(defaultValue = "${app.admin.products.pagination.default-page-size}") @Min(1)
            @MaxAdminProductPageSize int size,
            Locale locale) {
        return adminProductService.listProducts(q, categoryId, active, page, size, locale);
    }

    @GetMapping(AdminCatalogConstants.ADMIN_PRODUCT_PATH)
    @Operation(summary = "Get product details",
            description = "Every stored language, prices and all variants, active or not, with their stock.")
    @ApiResponse(responseCode = "200", description = "Product details")
    @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR: malformed product id",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "PRODUCT_NOT_FOUND: unknown product id",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public AdminProductDetailsResponse getProduct(
            @Parameter(description = "Product id")
            @PathVariable
            @Pattern(regexp = ValidationConstants.OBJECT_ID_REGEX, message = ValidationConstants.PRODUCT_ID_FORMAT_MESSAGE)
            String productId) {
        return adminProductService.getProduct(productId);
    }

    @PostMapping
    @Operation(summary = "Create a product",
            description = "The product is created inactive. Add at least one active variant and activate it to show "
                    + "it in the storefront. The slug is unique and cannot be changed later.")
    @ApiResponse(responseCode = "201", description = "Product created; Location points to it")
    @ApiResponse(responseCode = "400",
            description = "VALIDATION_ERROR: malformed slug or category id, missing name in a supported language, "
                    + "unsupported language, text too long, invalid brand or prices, salePrice not below basePrice, "
                    + "or a malformed body",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "CATEGORY_NOT_FOUND: the category id does not exist",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "PRODUCT_SLUG_EXISTS: another product already uses the slug",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<AdminProductDetailsResponse> createProduct(
            @Valid @RequestBody AdminProductCreateRequest createRequest,
            @AuthenticationPrincipal Jwt accessToken) {
        AdminProductDetailsResponse createdProduct = adminProductService.createProduct(createRequest,
                accessToken.getSubject());
        return ResponseEntity.created(URI.create(AdminCatalogConstants.ADMIN_PRODUCT_LOCATION_FORMAT.formatted(
                        createdProduct.id())))
                .body(createdProduct);
    }

    @PutMapping(AdminCatalogConstants.ADMIN_PRODUCT_PATH)
    @Operation(summary = "Update a product",
            description = "Replaces the editable product fields. The slug, the active status and the variants are "
                    + "not changed here. Changes are visible in the storefront at once.")
    @ApiResponse(responseCode = "200", description = "Product details after the update")
    @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR: malformed id or invalid body",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404",
            description = "PRODUCT_NOT_FOUND: unknown product id; CATEGORY_NOT_FOUND: the category id does not exist",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409",
            description = "PRODUCT_NOT_ACTIVATABLE: an active product cannot be moved to an inactive category",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public AdminProductDetailsResponse updateProduct(
            @Parameter(description = "Product id")
            @PathVariable
            @Pattern(regexp = ValidationConstants.OBJECT_ID_REGEX, message = ValidationConstants.PRODUCT_ID_FORMAT_MESSAGE)
            String productId,
            @Valid @RequestBody AdminProductUpdateRequest updateRequest,
            @AuthenticationPrincipal Jwt accessToken) {
        return adminProductService.updateProduct(productId, updateRequest, accessToken.getSubject());
    }

    @PatchMapping(AdminCatalogConstants.ADMIN_PRODUCT_STATUS_PATH)
    @Operation(summary = "Activate or deactivate a product",
            description = "Activation needs an active category and at least one active variant. Deactivation is "
                    + "always allowed; inactive products are hidden from the storefront and cannot be bought. "
                    + "Products are never deleted.")
    @ApiResponse(responseCode = "200", description = "Product details after the update")
    @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR: malformed id, missing active flag or a malformed body",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "PRODUCT_NOT_FOUND: unknown product id",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409",
            description = "PRODUCT_NOT_ACTIVATABLE: the category is inactive or the product has no active variant",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public AdminProductDetailsResponse updateProductStatus(
            @Parameter(description = "Product id")
            @PathVariable
            @Pattern(regexp = ValidationConstants.OBJECT_ID_REGEX, message = ValidationConstants.PRODUCT_ID_FORMAT_MESSAGE)
            String productId,
            @Valid @RequestBody UpdateActiveStatusRequest statusRequest,
            @AuthenticationPrincipal Jwt accessToken) {
        return adminProductService.updateProductStatus(productId, statusRequest, accessToken.getSubject());
    }
}
