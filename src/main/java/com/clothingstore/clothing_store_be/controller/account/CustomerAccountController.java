package com.clothingstore.clothing_store_be.controller.account;

import com.clothingstore.clothing_store_be.constants.LocalizationConstants;
import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.dto.account.CustomerOrderSummaryResponse;
import com.clothingstore.clothing_store_be.dto.account.CustomerProfileResponse;
import com.clothingstore.clothing_store_be.dto.common.PageResponse;
import com.clothingstore.clothing_store_be.dto.order.OrderResponse;
import com.clothingstore.clothing_store_be.service.account.CustomerAccountService;
import com.clothingstore.clothing_store_be.service.account.CustomerOrderService;
import com.clothingstore.clothing_store_be.validation.MaxAccountOrderPage;
import com.clothingstore.clothing_store_be.validation.MaxAccountOrderPageSize;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(SecurityConstants.ACCOUNT_PATH)
@PreAuthorize(SecurityConstants.HAS_ROLE_CUSTOMER)
@SecurityRequirement(name = SecurityConstants.BEARER_SECURITY_SCHEME)
@ApiResponse(responseCode = "401",
        description = "AUTHENTICATION_REQUIRED: missing, malformed, expired or invalid token, "
                + "or the account no longer exists or is inactive",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
@ApiResponse(responseCode = "403", description = "ACCESS_DENIED: the bearer token belongs to an account that is not a customer",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
@Tag(name = "Customer account", description = "The signed-in customer's profile and order history")
public class CustomerAccountController {

    private final CustomerAccountService customerAccountService;
    private final CustomerOrderService customerOrderService;

    @GetMapping(SecurityConstants.ACCOUNT_CURRENT_CUSTOMER_PATH)
    @Operation(summary = "Get the signed-in customer's profile")
    @ApiResponse(responseCode = "200", description = "Profile of the customer the access token belongs to")
    public CustomerProfileResponse getCurrentCustomer(@AuthenticationPrincipal Jwt accessToken) {
        return customerAccountService.getCurrentCustomerProfile(accessToken.getSubject());
    }

    @GetMapping(SecurityConstants.ACCOUNT_ORDERS_PATH)
    @Operation(summary = "List the signed-in customer's orders",
            description = "Only orders placed while signed in as this customer, newest first.")
    @ApiResponse(responseCode = "200", description = "Page of order summaries (empty items when there are none)")
    @ApiResponse(responseCode = "400",
            description = "VALIDATION_ERROR: invalid page (0..${app.account.orders.pagination.max-page}) or "
                    + "size (1..${app.account.orders.pagination.max-page-size})",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public PageResponse<CustomerOrderSummaryResponse> listCustomerOrders(
            @AuthenticationPrincipal Jwt accessToken,
            @Parameter(description = "Zero-based page index, 0..${app.account.orders.pagination.max-page}")
            @RequestParam(defaultValue = "0") @Min(0) @MaxAccountOrderPage int page,
            @Parameter(description = "Page size, 1..${app.account.orders.pagination.max-page-size}")
            @RequestParam(defaultValue = "${app.account.orders.pagination.default-page-size}") @Min(1)
            @MaxAccountOrderPageSize int size) {
        return customerOrderService.listCustomerOrders(accessToken.getSubject(), page, size);
    }

    @GetMapping(SecurityConstants.ACCOUNT_ORDER_PATH)
    @Operation(summary = "Get one of the signed-in customer's orders",
            description = "Item names come from the snapshot taken at purchase time, in the requested language.")
    @ApiResponse(responseCode = "200", description = "Order")
    @ApiResponse(responseCode = "404",
            description = "ORDER_NOT_FOUND: unknown order number, an order of another customer or a guest order",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @Parameter(in = ParameterIn.HEADER, name = HttpHeaders.ACCEPT_LANGUAGE,
            description = LocalizationConstants.ACCEPT_LANGUAGE_DESCRIPTION,
            schema = @Schema(type = "string", example = LocalizationConstants.ACCEPT_LANGUAGE_EXAMPLE))
    public OrderResponse getCustomerOrder(
            @AuthenticationPrincipal Jwt accessToken,
            @Parameter(description = "Order number, for example CS-20261204-K7M2QX") @PathVariable String orderNumber,
            Locale locale) {
        return customerOrderService.getCustomerOrder(accessToken.getSubject(), orderNumber, locale);
    }
}
