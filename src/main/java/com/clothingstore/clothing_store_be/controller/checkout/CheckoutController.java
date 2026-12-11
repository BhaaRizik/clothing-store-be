package com.clothingstore.clothing_store_be.controller.checkout;

import com.clothingstore.clothing_store_be.constants.CartConstants;
import com.clothingstore.clothing_store_be.constants.CheckoutConstants;
import com.clothingstore.clothing_store_be.constants.LocalizationConstants;
import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutOptionsResponse;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutPaymentResponse;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutPaymentStatusResponse;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutQuoteRequest;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutQuoteResponse;
import com.clothingstore.clothing_store_be.dto.checkout.StartCheckoutPaymentRequest;
import com.clothingstore.clothing_store_be.service.checkout.CheckoutService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.security.Principal;
import java.util.Locale;
import java.util.Optional;

@RestController
@RequiredArgsConstructor
@RequestMapping(CheckoutConstants.CHECKOUT_PATH)
@Tag(name = "Checkout", description = "Guest or signed-in customer checkout: fulfillment options, server-side quote and payment start")
public class CheckoutController {

    private final CheckoutService checkoutService;

    @GetMapping(CheckoutConstants.OPTIONS_PATH)
    @Operation(summary = "List the enabled fulfillment methods, the currency and the active payment provider")
    @ApiResponse(responseCode = "200", description = "Checkout options")
    @Parameter(in = ParameterIn.HEADER, name = HttpHeaders.ACCEPT_LANGUAGE,
            description = LocalizationConstants.ACCEPT_LANGUAGE_DESCRIPTION,
            schema = @Schema(type = "string", example = LocalizationConstants.ACCEPT_LANGUAGE_EXAMPLE))
    public ResponseEntity<CheckoutOptionsResponse> getCheckoutOptions(Locale locale) {
        return noStore(checkoutService.getCheckoutOptions(locale));
    }

    @PostMapping(CheckoutConstants.QUOTE_PATH)
    @Operation(summary = "Price the cart for a fulfillment method",
            description = "Uses current catalog prices and stock. canPay is true only when every line is AVAILABLE.")
    @ApiResponse(responseCode = "200", description = "Quote")
    @ApiResponse(responseCode = "400",
            description = "VALIDATION_ERROR: missing X-Cart-Id header, missing or malformed body, or a "
                    + "fulfillmentMethod that is unknown or disabled",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "CART_NOT_FOUND",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "CART_EMPTY",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @Parameter(in = ParameterIn.HEADER, name = HttpHeaders.ACCEPT_LANGUAGE,
            description = LocalizationConstants.ACCEPT_LANGUAGE_DESCRIPTION,
            schema = @Schema(type = "string", example = LocalizationConstants.ACCEPT_LANGUAGE_EXAMPLE))
    public ResponseEntity<CheckoutQuoteResponse> quoteCheckout(
            @Parameter(description = "Cart id") @RequestHeader(CartConstants.CART_ID_HEADER) String cartId,
            @Valid @RequestBody CheckoutQuoteRequest request,
            Locale locale) {
        return noStore(checkoutService.quoteCheckout(cartId, request, locale));
    }

    @PostMapping(CheckoutConstants.PAYMENTS_PATH)
    @Operation(summary = "Start paying for the cart",
            description = "Re-prices the cart and re-checks stock, then opens a payment with the active provider. "
                    + "Send the browser to redirectUrl and keep accessToken to poll the status. Card data never "
                    + "reaches this API. Without an Authorization header this is a guest checkout; with a customer "
                    + "bearer token the order is linked to that customer and listed under /api/v1/account/orders.",
            security = @SecurityRequirement(name = SecurityConstants.BEARER_SECURITY_SCHEME))
    @ApiResponse(responseCode = "201", description = "Payment started",
            headers = @Header(name = HttpHeaders.LOCATION, description = "Status URL of the payment",
                    schema = @Schema(type = "string")))
    @ApiResponse(responseCode = "400",
            description = "VALIDATION_ERROR: missing header or body, invalid contact, address missing for DELIVERY, "
                    + "invalid address fields, unknown or disabled fulfillmentMethod, or malformed expectedTotal; "
                    + "every invalid field is listed in errors",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401",
            description = "AUTHENTICATION_REQUIRED: an Authorization header was sent with a malformed, expired or "
                    + "invalid token, or the account no longer exists or is inactive",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "ACCESS_DENIED: the bearer token belongs to an account that is not a customer",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "CART_NOT_FOUND",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409",
            description = "CART_EMPTY, CHECKOUT_ITEMS_UNAVAILABLE (with items: [{variantId, status}]) or "
                    + "CHECKOUT_TOTAL_CHANGED (with total: Money)",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<CheckoutPaymentResponse> startCheckoutPayment(
            @Parameter(description = "Cart id") @RequestHeader(CartConstants.CART_ID_HEADER) String cartId,
            @Valid @RequestBody StartCheckoutPaymentRequest request,
            @Parameter(hidden = true) Principal signedInCustomer) {
        CheckoutPaymentResponse paymentResponse = checkoutService.startCheckoutPayment(cartId, request,
                Optional.ofNullable(signedInCustomer).map(Principal::getName));
        return ResponseEntity.created(URI.create(CheckoutConstants.PAYMENT_LOCATION_FORMAT.formatted(
                        paymentResponse.paymentId())))
                .cacheControl(CacheControl.noStore())
                .body(paymentResponse);
    }

    @GetMapping(CheckoutConstants.PAYMENT_PATH)
    @Operation(summary = "Get the status of a checkout payment",
            description = "A pending payment past its expiry becomes EXPIRED. A pending payment is reconciled with "
                    + "the provider, so a missed webhook does not leave it pending. orderAccessToken is returned only "
                    + "when status is SUCCEEDED.")
    @ApiResponse(responseCode = "200", description = "Payment status")
    @ApiResponse(responseCode = "400", description = "VALIDATION_ERROR: missing X-Checkout-Token header",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "PAYMENT_NOT_FOUND: unknown or malformed id, or wrong token",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<CheckoutPaymentStatusResponse> getCheckoutPaymentStatus(
            @Parameter(description = "Checkout payment id") @PathVariable String paymentId,
            @Parameter(description = "accessToken returned when the payment was started")
            @RequestHeader(CheckoutConstants.CHECKOUT_TOKEN_HEADER) String checkoutToken) {
        return noStore(checkoutService.getCheckoutPaymentStatus(paymentId, checkoutToken));
    }

    private static <T> ResponseEntity<T> noStore(T body) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }
}
