package com.clothingstore.clothing_store_be.controller.order;

import com.clothingstore.clothing_store_be.constants.AdminOrderConstants;
import com.clothingstore.clothing_store_be.constants.AdminOrderSortParameters;
import com.clothingstore.clothing_store_be.constants.LocalizationConstants;
import com.clothingstore.clothing_store_be.constants.OrderConstants;
import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import com.clothingstore.clothing_store_be.dto.common.PageResponse;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderDetailsResponse;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderSummaryResponse;
import com.clothingstore.clothing_store_be.dto.order.UpdateOrderFulfillmentStatusRequest;
import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import com.clothingstore.clothing_store_be.service.order.AdminOrderService;
import com.clothingstore.clothing_store_be.validation.ChronologicalCreatedRange;
import com.clothingstore.clothing_store_be.validation.MaxAdminOrderPage;
import com.clothingstore.clothing_store_be.validation.MaxAdminOrderPageSize;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Locale;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(AdminOrderConstants.ADMIN_ORDERS_PATH)
@PreAuthorize(SecurityConstants.HAS_ROLE_ADMIN)
@SecurityRequirement(name = SecurityConstants.BEARER_SECURITY_SCHEME)
@Tag(name = "Admin orders", description = "Order management for administrators")
@ApiResponse(responseCode = "401",
        description = "AUTHENTICATION_REQUIRED: missing, malformed, expired or invalid token, "
                + "or the account no longer exists, is inactive or is not an administrator",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
@ApiResponse(responseCode = "403", description = "ACCESS_DENIED: safety net only; tokens of accounts that are not active administrators get 401",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
public class AdminOrderController {

    private final AdminOrderService adminOrderService;

    @GetMapping
    @ChronologicalCreatedRange
    @Operation(summary = "List orders",
            description = "Paginated, newest first by default. Filters are combined; createdFrom is inclusive and "
                    + "createdTo is exclusive. Only the customer's full name is listed.")
    @ApiResponse(responseCode = "200", description = "Page of order summaries")
    @ApiResponse(responseCode = "400",
            description = "VALIDATION_ERROR: invalid page (0..${app.admin.orders.pagination.max-page}), "
                    + "size (1..${app.admin.orders.pagination.max-page-size}), sort, fulfillmentStatus, "
                    + "fulfillmentMethod, orderNumber, createdFrom or createdTo, or createdFrom not before createdTo",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public PageResponse<AdminOrderSummaryResponse> listOrders(
            @Parameter(description = "Zero-based page index, 0..${app.admin.orders.pagination.max-page}")
            @RequestParam(defaultValue = "0") @Min(0) @MaxAdminOrderPage int page,
            @Parameter(description = "Page size, 1..${app.admin.orders.pagination.max-page-size}")
            @RequestParam(defaultValue = "${app.admin.orders.pagination.default-page-size}") @Min(1)
            @MaxAdminOrderPageSize int size,
            @Parameter(description = "newest | oldest | total_desc | total_asc",
                    schema = @Schema(allowableValues = {AdminOrderSortParameters.NEWEST, AdminOrderSortParameters.OLDEST,
                            AdminOrderSortParameters.TOTAL_DESC, AdminOrderSortParameters.TOTAL_ASC},
                            defaultValue = AdminOrderSortParameters.NEWEST))
            @RequestParam(defaultValue = AdminOrderSortParameters.NEWEST)
            @Pattern(regexp = ValidationConstants.ADMIN_ORDER_SORT_PATTERN, message = ValidationConstants.ADMIN_ORDER_SORT_MESSAGE)
            String sort,
            @Parameter(description = "Only orders in this fulfillment status")
            @RequestParam(required = false) OrderFulfillmentStatus fulfillmentStatus,
            @Parameter(description = "Only orders with this fulfillment method")
            @RequestParam(required = false) FulfillmentMethod fulfillmentMethod,
            @Parameter(description = "Exact order number, for example CS-20261204-K7M2QX")
            @RequestParam(required = false)
            @Pattern(regexp = OrderConstants.ORDER_NUMBER_REGEX, message = ValidationConstants.ORDER_NUMBER_MESSAGE)
            String orderNumber,
            @Parameter(description = "Inclusive lower bound of createdAt, ISO-8601 instant such as 2026-12-01T00:00:00Z")
            @RequestParam(required = false) Instant createdFrom,
            @Parameter(description = "Exclusive upper bound of createdAt, ISO-8601 instant such as 2026-12-08T00:00:00Z")
            @RequestParam(required = false) Instant createdTo) {
        return adminOrderService.listOrders(fulfillmentStatus, fulfillmentMethod, orderNumber, createdFrom, createdTo,
                page, size, sort);
    }

    @GetMapping(AdminOrderConstants.ADMIN_ORDER_PATH)
    @Operation(summary = "Get order details",
            description = "Contact, fulfillment, item snapshots, totals, payment reference and the statuses the order "
                    + "may move to next. Item names come from the purchase-time snapshot in the requested language.")
    @ApiResponse(responseCode = "200", description = "Order details")
    @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR: malformed order number",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "ORDER_NOT_FOUND: unknown order number",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @Parameter(in = ParameterIn.HEADER, name = HttpHeaders.ACCEPT_LANGUAGE,
            description = LocalizationConstants.ACCEPT_LANGUAGE_DESCRIPTION,
            schema = @Schema(type = "string", example = LocalizationConstants.ACCEPT_LANGUAGE_EXAMPLE))
    public AdminOrderDetailsResponse getOrder(
            @Parameter(description = "Order number, for example CS-20261204-K7M2QX")
            @PathVariable
            @Pattern(regexp = OrderConstants.ORDER_NUMBER_REGEX, message = ValidationConstants.ORDER_NUMBER_MESSAGE)
            String orderNumber,
            Locale locale) {
        return adminOrderService.getOrder(orderNumber, locale);
    }

    @PatchMapping(AdminOrderConstants.ADMIN_ORDER_FULFILLMENT_STATUS_PATH)
    @Operation(summary = "Update the fulfillment status",
            description = "Moves the order to one of its allowedNextStatuses. Send the version from the order details; "
                    + "the payment status, items and totals never change here.")
    @ApiResponse(responseCode = "200", description = "Order details after the update")
    @ApiResponse(responseCode = "400",
            description = "VALIDATION_ERROR: malformed order number, missing or unknown status, missing or negative "
                    + "version, or a malformed body",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "ORDER_NOT_FOUND: unknown order number",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409",
            description = "ORDER_CONFLICT: the version is stale because the order changed meanwhile; "
                    + "ORDER_STATUS_TRANSITION_NOT_ALLOWED: the status is not one of the allowed next statuses",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @Parameter(in = ParameterIn.HEADER, name = HttpHeaders.ACCEPT_LANGUAGE,
            description = LocalizationConstants.ACCEPT_LANGUAGE_DESCRIPTION,
            schema = @Schema(type = "string", example = LocalizationConstants.ACCEPT_LANGUAGE_EXAMPLE))
    public AdminOrderDetailsResponse updateFulfillmentStatus(
            @Parameter(description = "Order number, for example CS-20261204-K7M2QX")
            @PathVariable
            @Pattern(regexp = OrderConstants.ORDER_NUMBER_REGEX, message = ValidationConstants.ORDER_NUMBER_MESSAGE)
            String orderNumber,
            @Valid @RequestBody UpdateOrderFulfillmentStatusRequest updateRequest,
            @AuthenticationPrincipal Jwt accessToken,
            Locale locale) {
        return adminOrderService.updateFulfillmentStatus(orderNumber, updateRequest, accessToken.getSubject(), locale);
    }
}
