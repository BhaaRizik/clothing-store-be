package com.clothingstore.clothing_store_be.controller.product;

import com.clothingstore.clothing_store_be.constants.AdminCatalogConstants;
import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import com.clothingstore.clothing_store_be.dto.common.UpdateActiveStatusRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductVariantCreateRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductVariantResponse;
import com.clothingstore.clothing_store_be.dto.product.AdminProductVariantUpdateRequest;
import com.clothingstore.clothing_store_be.dto.product.UpdateVariantStockRequest;
import com.clothingstore.clothing_store_be.service.product.AdminProductVariantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(AdminCatalogConstants.ADMIN_PRODUCT_VARIANTS_PATH)
@PreAuthorize(SecurityConstants.HAS_ROLE_ADMIN)
@SecurityRequirement(name = SecurityConstants.BEARER_SECURITY_SCHEME)
@Tag(name = "Admin product variants", description = "Variant and inventory management for administrators")
@ApiResponse(responseCode = "401",
        description = "AUTHENTICATION_REQUIRED: missing, malformed, expired or invalid token, "
                + "or the account no longer exists, is inactive or is not an administrator",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
@ApiResponse(responseCode = "403", description = "ACCESS_DENIED: safety net only; tokens of accounts that are not active administrators get 401",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
public class AdminProductVariantController {

    private final AdminProductVariantService adminProductVariantService;

    @PostMapping
    @Operation(summary = "Add a variant",
            description = "Each product has at most one variant per size and color code. The SKU is unique across "
                    + "all products.")
    @ApiResponse(responseCode = "201", description = "Variant created; Location points to it")
    @ApiResponse(responseCode = "400",
            description = "VALIDATION_ERROR: malformed product id, SKU, size not in the configured list, invalid "
                    + "color, negative stock or display order, or a malformed body",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "PRODUCT_NOT_FOUND: unknown product id",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409",
            description = "VARIANT_ALREADY_EXISTS: the product already has this size and color; "
                    + "SKU_EXISTS: another variant already uses the SKU",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<AdminProductVariantResponse> createVariant(
            @Parameter(description = "Product id")
            @PathVariable
            @Pattern(regexp = ValidationConstants.OBJECT_ID_REGEX, message = ValidationConstants.PRODUCT_ID_FORMAT_MESSAGE)
            String productId,
            @Valid @RequestBody AdminProductVariantCreateRequest createRequest,
            @AuthenticationPrincipal Jwt accessToken) {
        AdminProductVariantResponse createdVariant = adminProductVariantService.createVariant(productId,
                createRequest, accessToken.getSubject());
        return ResponseEntity.created(URI.create(AdminCatalogConstants.ADMIN_PRODUCT_VARIANT_LOCATION_FORMAT.formatted(
                        productId, createdVariant.id())))
                .body(createdVariant);
    }

    @PutMapping(AdminCatalogConstants.ADMIN_PRODUCT_VARIANT_PATH)
    @Operation(summary = "Update a variant",
            description = "Replaces SKU, size, color and display order. The stock and the active status are not "
                    + "changed here.")
    @ApiResponse(responseCode = "200", description = "Variant after the update")
    @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR: malformed ids or invalid body",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404",
            description = "PRODUCT_NOT_FOUND: unknown product id; VARIANT_NOT_FOUND: unknown variant id or a variant "
                    + "of another product",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409",
            description = "VARIANT_ALREADY_EXISTS: another variant of the product has this size and color; "
                    + "SKU_EXISTS: another variant already uses the SKU",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public AdminProductVariantResponse updateVariant(
            @Parameter(description = "Product id")
            @PathVariable
            @Pattern(regexp = ValidationConstants.OBJECT_ID_REGEX, message = ValidationConstants.PRODUCT_ID_FORMAT_MESSAGE)
            String productId,
            @Parameter(description = "Variant id")
            @PathVariable
            @Pattern(regexp = ValidationConstants.OBJECT_ID_REGEX,
                    message = ValidationConstants.VARIANT_ID_FORMAT_MESSAGE)
            String variantId,
            @Valid @RequestBody AdminProductVariantUpdateRequest updateRequest,
            @AuthenticationPrincipal Jwt accessToken) {
        return adminProductVariantService.updateVariant(productId, variantId, updateRequest, accessToken.getSubject());
    }

    @PatchMapping(AdminCatalogConstants.ADMIN_PRODUCT_VARIANT_STATUS_PATH)
    @Operation(summary = "Activate or deactivate a variant",
            description = "Inactive variants are hidden from the storefront and cannot be added to the cart. "
                    + "Deactivating the last active variant of an active product is allowed; the product stays "
                    + "visible without purchasable options. Variants are never deleted.")
    @ApiResponse(responseCode = "200", description = "Variant after the update")
    @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR: malformed ids, missing active flag or a malformed body",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404",
            description = "PRODUCT_NOT_FOUND: unknown product id; VARIANT_NOT_FOUND: unknown variant id or a variant "
                    + "of another product",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public AdminProductVariantResponse updateVariantStatus(
            @Parameter(description = "Product id")
            @PathVariable
            @Pattern(regexp = ValidationConstants.OBJECT_ID_REGEX, message = ValidationConstants.PRODUCT_ID_FORMAT_MESSAGE)
            String productId,
            @Parameter(description = "Variant id")
            @PathVariable
            @Pattern(regexp = ValidationConstants.OBJECT_ID_REGEX,
                    message = ValidationConstants.VARIANT_ID_FORMAT_MESSAGE)
            String variantId,
            @Valid @RequestBody UpdateActiveStatusRequest statusRequest,
            @AuthenticationPrincipal Jwt accessToken) {
        return adminProductVariantService.updateVariantStatus(productId, variantId, statusRequest,
                accessToken.getSubject());
    }

    @PutMapping(AdminCatalogConstants.ADMIN_PRODUCT_VARIANT_STOCK_PATH)
    @Operation(summary = "Set the stock of a variant",
            description = "Sets stockQuantity only if the stored stock still equals expectedStockQuantity, so a sale "
                    + "made while the admin was editing is never overwritten. The storefront, cart and checkout read "
                    + "this same stock.")
    @ApiResponse(responseCode = "200", description = "Variant after the update")
    @ApiResponse(responseCode = "400",
            description = "VALIDATION_ERROR: malformed ids, missing, negative or non-integer stockQuantity or "
                    + "expectedStockQuantity, or a malformed body",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404",
            description = "PRODUCT_NOT_FOUND: unknown product id; VARIANT_NOT_FOUND: unknown variant id or a variant "
                    + "of another product",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409",
            description = "STOCK_CONFLICT: the stock is no longer expectedStockQuantity; currentStockQuantity holds "
                    + "the stored value",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public AdminProductVariantResponse updateVariantStock(
            @Parameter(description = "Product id")
            @PathVariable
            @Pattern(regexp = ValidationConstants.OBJECT_ID_REGEX, message = ValidationConstants.PRODUCT_ID_FORMAT_MESSAGE)
            String productId,
            @Parameter(description = "Variant id")
            @PathVariable
            @Pattern(regexp = ValidationConstants.OBJECT_ID_REGEX, message = ValidationConstants.VARIANT_ID_FORMAT_MESSAGE)
            String variantId,
            @Valid @RequestBody UpdateVariantStockRequest stockRequest,
            @AuthenticationPrincipal Jwt accessToken) {
        return adminProductVariantService.updateVariantStock(productId, variantId, stockRequest,
                accessToken.getSubject());
    }
}
