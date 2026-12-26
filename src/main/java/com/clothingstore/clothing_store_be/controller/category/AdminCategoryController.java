package com.clothingstore.clothing_store_be.controller.category;

import com.clothingstore.clothing_store_be.constants.AdminCatalogConstants;
import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import com.clothingstore.clothing_store_be.dto.category.AdminCategoryCreateRequest;
import com.clothingstore.clothing_store_be.dto.category.AdminCategoryResponse;
import com.clothingstore.clothing_store_be.dto.category.AdminCategoryUpdateRequest;
import com.clothingstore.clothing_store_be.dto.common.UpdateActiveStatusRequest;
import com.clothingstore.clothing_store_be.service.category.AdminCategoryService;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(AdminCatalogConstants.ADMIN_CATEGORIES_PATH)
@PreAuthorize(SecurityConstants.HAS_ROLE_ADMIN)
@SecurityRequirement(name = SecurityConstants.BEARER_SECURITY_SCHEME)
@Tag(name = "Admin categories", description = "Category management for administrators")
@ApiResponse(responseCode = "401",
        description = "AUTHENTICATION_REQUIRED: missing, malformed, expired or invalid token, "
                + "or the account no longer exists, is inactive or is not an administrator",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
@ApiResponse(responseCode = "403", description = "ACCESS_DENIED: safety net only; tokens of accounts that are not active administrators get 401",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
public class AdminCategoryController {

    private final AdminCategoryService adminCategoryService;

    @GetMapping
    @Operation(summary = "List all categories",
            description = "Active and inactive categories with every stored language and their product counts, "
                    + "sorted by displayOrder and then name.")
    @ApiResponse(responseCode = "200", description = "All categories")
    public List<AdminCategoryResponse> listCategories() {
        return adminCategoryService.listCategories();
    }

    @PostMapping
    @Operation(summary = "Create a category", description = "The slug is unique and cannot be changed later.")
    @ApiResponse(responseCode = "201", description = "Category created; Location points to it")
    @ApiResponse(responseCode = "400",
            description = "VALIDATION_ERROR: malformed slug, missing name in a supported language, unsupported "
                    + "language, text too long, invalid imageUrl, negative displayOrder or a malformed body",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "CATEGORY_SLUG_EXISTS: another category already uses the slug",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<AdminCategoryResponse> createCategory(
            @Valid @RequestBody AdminCategoryCreateRequest createRequest,
            @AuthenticationPrincipal Jwt accessToken) {
        AdminCategoryResponse createdCategory = adminCategoryService.createCategory(createRequest,
                accessToken.getSubject());
        return ResponseEntity.created(URI.create(AdminCatalogConstants.ADMIN_CATEGORY_LOCATION_FORMAT.formatted(
                        createdCategory.id())))
                .body(createdCategory);
    }

    @PutMapping(AdminCatalogConstants.ADMIN_CATEGORY_PATH)
    @Operation(summary = "Update a category",
            description = "Replaces name, description, imageUrl and displayOrder. The slug and the active status "
                    + "are not changed here.")
    @ApiResponse(responseCode = "200", description = "Category after the update")
    @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR: malformed id or invalid body",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "CATEGORY_NOT_FOUND: unknown category id",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public AdminCategoryResponse updateCategory(
            @Parameter(description = "Category id")
            @PathVariable
            @Pattern(regexp = ValidationConstants.OBJECT_ID_REGEX, message = ValidationConstants.CATEGORY_ID_FORMAT_MESSAGE)
            String categoryId,
            @Valid @RequestBody AdminCategoryUpdateRequest updateRequest,
            @AuthenticationPrincipal Jwt accessToken) {
        return adminCategoryService.updateCategory(categoryId, updateRequest, accessToken.getSubject());
    }

    @PatchMapping(AdminCatalogConstants.ADMIN_CATEGORY_STATUS_PATH)
    @Operation(summary = "Activate or deactivate a category",
            description = "Inactive categories are hidden from the storefront. A category that still has active "
                    + "products cannot be deactivated. Categories are never deleted.")
    @ApiResponse(responseCode = "200", description = "Category after the update")
    @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR: malformed id, missing active flag or a malformed body",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "CATEGORY_NOT_FOUND: unknown category id",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409",
            description = "CATEGORY_HAS_ACTIVE_PRODUCTS: deactivation while the category still has active products",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public AdminCategoryResponse updateCategoryStatus(
            @Parameter(description = "Category id")
            @PathVariable
            @Pattern(regexp = ValidationConstants.OBJECT_ID_REGEX, message = ValidationConstants.CATEGORY_ID_FORMAT_MESSAGE)
            String categoryId,
            @Valid @RequestBody UpdateActiveStatusRequest statusRequest,
            @AuthenticationPrincipal Jwt accessToken) {
        return adminCategoryService.updateCategoryStatus(categoryId, statusRequest, accessToken.getSubject());
    }
}
