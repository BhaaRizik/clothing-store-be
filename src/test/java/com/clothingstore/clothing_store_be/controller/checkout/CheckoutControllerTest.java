package com.clothingstore.clothing_store_be.controller.checkout;

import com.clothingstore.clothing_store_be.dto.checkout.CheckoutOptionsResponse;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutPaymentResponse;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutPaymentStatusResponse;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutQuoteItemResponse;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutQuoteRequest;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutQuoteResponse;
import com.clothingstore.clothing_store_be.dto.checkout.ClientPaymentStatus;
import com.clothingstore.clothing_store_be.dto.checkout.FulfillmentOptionResponse;
import com.clothingstore.clothing_store_be.dto.checkout.StartCheckoutPaymentRequest;
import com.clothingstore.clothing_store_be.dto.checkout.UnavailableCheckoutItemResponse;
import com.clothingstore.clothing_store_be.dto.common.ImageResponse;
import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.dto.product.ProductColorResponse;
import com.clothingstore.clothing_store_be.exception.cart.CartNotFoundException;
import com.clothingstore.clothing_store_be.exception.checkout.CartEmptyException;
import com.clothingstore.clothing_store_be.exception.checkout.CheckoutItemsUnavailableException;
import com.clothingstore.clothing_store_be.exception.checkout.CheckoutTotalChangedException;
import com.clothingstore.clothing_store_be.exception.payment.PaymentNotFoundException;
import com.clothingstore.clothing_store_be.model.cart.CartItemStatus;
import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import com.clothingstore.clothing_store_be.service.checkout.CheckoutService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@WebMvcTest(CheckoutController.class)
class CheckoutControllerTest {

    private static final String CART_ID = "3f2b8c1e-9a4d-4e7b-8c2a-1d5e6f7a8b9c";
    private static final String PAYMENT_ID = "11111111-2222-4333-8444-555555555555";
    private static final String VARIANT_ID = "650000000000000000000c01";
    private static final String VALID_PAYMENT_BODY = """
            {"contact":{"fullName":"Dana Levi","email":"dana@example.com","phone":"+972 50-123-4567"},
             "fulfillmentMethod":"DELIVERY",
             "address":{"city":"Haifa","street":"Herzl","houseNumber":"12"},
             "expectedTotal":{"amount":"109.80","currency":"ILS"}}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CheckoutService checkoutService;

    private static void expectProblem(ResultActions result, int status, String code) throws Exception {
        result.andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value(code));
    }

    private ResultActions postPayment(String body) throws Exception {
        return mockMvc.perform(post("/api/v1/checkout/payments").header("X-Cart-Id", CART_ID)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void optionsReturnEnabledMethodsWithoutCaching() throws Exception {
        when(checkoutService.getCheckoutOptions(Locale.ENGLISH)).thenReturn(new CheckoutOptionsResponse(List.of(
                new FulfillmentOptionResponse(FulfillmentMethod.DELIVERY, new Money("30.00", "ILS"), null),
                new FulfillmentOptionResponse(FulfillmentMethod.PICKUP, new Money("0.00", "ILS"), "Pick up")),
                "ILS", "mock"));

        mockMvc.perform(get("/api/v1/checkout/options"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.fulfillmentMethods[0].method").value("DELIVERY"))
                .andExpect(jsonPath("$.fulfillmentMethods[0].fee.amount").value("30.00"))
                .andExpect(jsonPath("$.fulfillmentMethods[0].instructions").doesNotExist())
                .andExpect(jsonPath("$.fulfillmentMethods[1].instructions").value("Pick up"))
                .andExpect(jsonPath("$.currency").value("ILS"))
                .andExpect(jsonPath("$.paymentProvider").value("mock"));
    }

    @Test
    void quoteReturnsCartShapedItemsAndTotals() throws Exception {
        CheckoutQuoteItemResponse line = new CheckoutQuoteItemResponse(VARIANT_ID, "650000000000000000000b01",
                "oxford-shirt", "Oxford Shirt", new ImageResponse("/img/blue.svg", "Blue"), "M",
                new ProductColorResponse("blue", "Blue", "#0000FF"), 2, new Money("39.90", "ILS"), null,
                new Money("79.80", "ILS"), CartItemStatus.AVAILABLE, false);
        when(checkoutService.quoteCheckout(CART_ID, new CheckoutQuoteRequest("DELIVERY"), Locale.ENGLISH))
                .thenReturn(new CheckoutQuoteResponse(List.of(line), new Money("79.80", "ILS"),
                        new Money("30.00", "ILS"), new Money("109.80", "ILS"), true));

        mockMvc.perform(post("/api/v1/checkout/quote").header("X-Cart-Id", CART_ID)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"fulfillmentMethod\":\"DELIVERY\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.items[0].variantId").value(VARIANT_ID))
                .andExpect(jsonPath("$.items[0].productSlug").value("oxford-shirt"))
                .andExpect(jsonPath("$.items[0].productName").value("Oxford Shirt"))
                .andExpect(jsonPath("$.items[0].image.url").value("/img/blue.svg"))
                .andExpect(jsonPath("$.items[0].color.code").value("blue"))
                .andExpect(jsonPath("$.items[0].status").value("AVAILABLE"))
                .andExpect(jsonPath("$.items[0].priceChanged").value(false))
                .andExpect(jsonPath("$.subtotal.amount").value("79.80"))
                .andExpect(jsonPath("$.deliveryFee.amount").value("30.00"))
                .andExpect(jsonPath("$.total.amount").value("109.80"))
                .andExpect(jsonPath("$.canPay").value(true));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"fulfillmentMethod\":\"SHIPPING\"}", "{\"fulfillmentMethod\":\"delivery\"}",
            "{\"fulfillmentMethod\":\"\"}"})
    void invalidFulfillmentMethodIsAFieldError(String body) throws Exception {
        ResultActions result = mockMvc.perform(post("/api/v1/checkout/quote").header("X-Cart-Id", CART_ID)
                .contentType(MediaType.APPLICATION_JSON).content(body));

        expectProblem(result, 400, "VALIDATION_ERROR");
        result.andExpect(jsonPath("$.errors[0].field").value("fulfillmentMethod"));
        verifyNoInteractions(checkoutService);
    }

    @Test
    void missingCartHeaderOrBodyIsAValidationError() throws Exception {
        expectProblem(mockMvc.perform(post("/api/v1/checkout/quote").contentType(MediaType.APPLICATION_JSON)
                .content("{\"fulfillmentMethod\":\"DELIVERY\"}")), 400, "VALIDATION_ERROR");
        expectProblem(mockMvc.perform(post("/api/v1/checkout/quote").header("X-Cart-Id", CART_ID)
                .contentType(MediaType.APPLICATION_JSON).content("")), 400, "VALIDATION_ERROR");
        expectProblem(mockMvc.perform(post("/api/v1/checkout/payments").contentType(MediaType.APPLICATION_JSON)
                .content(VALID_PAYMENT_BODY)), 400, "VALIDATION_ERROR");
        verifyNoInteractions(checkoutService);
    }

    @Test
    void quoteErrorsMapToCartCodes() throws Exception {
        when(checkoutService.quoteCheckout(anyString(), any(CheckoutQuoteRequest.class), any()))
                .thenThrow(new CartNotFoundException())
                .thenThrow(new CartEmptyException());
        String body = "{\"fulfillmentMethod\":\"PICKUP\"}";

        expectProblem(mockMvc.perform(post("/api/v1/checkout/quote").header("X-Cart-Id", CART_ID)
                .contentType(MediaType.APPLICATION_JSON).content(body)), 404, "CART_NOT_FOUND");
        expectProblem(mockMvc.perform(post("/api/v1/checkout/quote").header("X-Cart-Id", CART_ID)
                .contentType(MediaType.APPLICATION_JSON).content(body)), 409, "CART_EMPTY");
    }

    @Test
    void startPaymentReturns201WithLocationAndToken() throws Exception {
        when(checkoutService.startCheckoutPayment(anyString(), any(StartCheckoutPaymentRequest.class), any()))
                .thenReturn(new CheckoutPaymentResponse(PAYMENT_ID, "secret-token", ClientPaymentStatus.PENDING,
                        "http://localhost:5173/checkout/mock-payment/mock_abc", Instant.parse("2026-12-04T10:30:00Z")));

        postPayment(VALID_PAYMENT_BODY)
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, "/api/v1/checkout/payments/" + PAYMENT_ID))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.paymentId").value(PAYMENT_ID))
                .andExpect(jsonPath("$.accessToken").value("secret-token"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.redirectUrl").value("http://localhost:5173/checkout/mock-payment/mock_abc"))
                .andExpect(jsonPath("$.expiresAt").value("2026-12-04T10:30:00Z"));
    }

    @Test
    void pickupPaymentDoesNotNeedAnAddress() throws Exception {
        when(checkoutService.startCheckoutPayment(anyString(), any(StartCheckoutPaymentRequest.class), any()))
                .thenReturn(new CheckoutPaymentResponse(PAYMENT_ID, "t", ClientPaymentStatus.PENDING, "u", Instant.EPOCH));

        postPayment("""
                {"contact":{"fullName":"Dana Levi","email":"dana@example.com","phone":"0501234567"},
                 "fulfillmentMethod":"PICKUP","expectedTotal":{"amount":"79.80","currency":"ILS"}}
                """).andExpect(status().isCreated());
    }

    @Test
    void deliveryWithoutAddressIsAnAddressFieldError() throws Exception {
        ResultActions result = postPayment("""
                {"contact":{"fullName":"Dana Levi","email":"dana@example.com","phone":"0501234567"},
                 "fulfillmentMethod":"DELIVERY","expectedTotal":{"amount":"109.80","currency":"ILS"}}
                """);

        expectProblem(result, 400, "VALIDATION_ERROR");
        result.andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("address"))
                .andExpect(jsonPath("$.errors[0].message").value("must be provided for delivery"));
        verifyNoInteractions(checkoutService);
    }

    @Test
    void everyInvalidPaymentFieldIsListed() throws Exception {
        ResultActions result = postPayment("""
                {"contact":{"fullName":"D","email":"nope","phone":"abc"},
                 "fulfillmentMethod":"DELIVERY",
                 "address":{"city":"","street":"Herzl","houseNumber":"12","postalCode":"!"},
                 "expectedTotal":{"amount":"109.8","currency":"ILS"}}
                """);

        expectProblem(result, 400, "VALIDATION_ERROR");
        result.andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder("contact.fullName", "contact.email",
                "contact.phone", "address.city", "address.postalCode", "expectedTotal.amount")));
        verifyNoInteractions(checkoutService);
    }

    @Test
    void unavailableItemsConflictCarriesTheItems() throws Exception {
        when(checkoutService.startCheckoutPayment(anyString(), any(StartCheckoutPaymentRequest.class), any()))
                .thenThrow(new CheckoutItemsUnavailableException(List.of(
                        new UnavailableCheckoutItemResponse(VARIANT_ID, CartItemStatus.INSUFFICIENT_STOCK))));

        ResultActions result = postPayment(VALID_PAYMENT_BODY);

        expectProblem(result, 409, "CHECKOUT_ITEMS_UNAVAILABLE");
        result.andExpect(jsonPath("$.items[0].variantId").value(VARIANT_ID))
                .andExpect(jsonPath("$.items[0].status").value("INSUFFICIENT_STOCK"));
    }

    @Test
    void changedTotalConflictCarriesTheCurrentTotal() throws Exception {
        when(checkoutService.startCheckoutPayment(anyString(), any(StartCheckoutPaymentRequest.class), any()))
                .thenThrow(new CheckoutTotalChangedException(new Money("119.80", "ILS")));

        ResultActions result = postPayment(VALID_PAYMENT_BODY);

        expectProblem(result, 409, "CHECKOUT_TOTAL_CHANGED");
        result.andExpect(jsonPath("$.total.amount").value("119.80"))
                .andExpect(jsonPath("$.total.currency").value("ILS"));
    }

    @Test
    void paymentStatusIsReturnedWithoutCaching() throws Exception {
        when(checkoutService.getCheckoutPaymentStatus(PAYMENT_ID, "secret-token")).thenReturn(
                new CheckoutPaymentStatusResponse(ClientPaymentStatus.SUCCEEDED, "CS-20261204-ABCDEF", "order-token"));

        mockMvc.perform(get("/api/v1/checkout/payments/" + PAYMENT_ID).header("X-Checkout-Token", "secret-token"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.status").value("SUCCEEDED"))
                .andExpect(jsonPath("$.orderNumber").value("CS-20261204-ABCDEF"))
                .andExpect(jsonPath("$.orderAccessToken").value("order-token"));
    }

    @Test
    void paymentStatusErrors() throws Exception {
        when(checkoutService.getCheckoutPaymentStatus(PAYMENT_ID, "wrong")).thenThrow(new PaymentNotFoundException());

        expectProblem(mockMvc.perform(get("/api/v1/checkout/payments/" + PAYMENT_ID)
                .header("X-Checkout-Token", "wrong")), 404, "PAYMENT_NOT_FOUND");
        ResultActions missingToken = mockMvc.perform(get("/api/v1/checkout/payments/" + PAYMENT_ID));
        expectProblem(missingToken, 400, "VALIDATION_ERROR");
        missingToken.andExpect(jsonPath("$.errors[0].field").value("X-Checkout-Token"));
    }

    @Test
    void signedInCustomerIsPassedToTheServiceAndGuestsAreNot() throws Exception {
        when(checkoutService.startCheckoutPayment(anyString(), any(StartCheckoutPaymentRequest.class), any()))
                .thenReturn(new CheckoutPaymentResponse(PAYMENT_ID, "t", ClientPaymentStatus.PENDING, "u", Instant.EPOCH));
        Principal signedInCustomer = () -> "650000000000000000000002";

        mockMvc.perform(post("/api/v1/checkout/payments").header("X-Cart-Id", CART_ID).principal(signedInCustomer)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_PAYMENT_BODY))
                .andExpect(status().isCreated());
        postPayment(VALID_PAYMENT_BODY).andExpect(status().isCreated());

        verify(checkoutService).startCheckoutPayment(eq(CART_ID), any(StartCheckoutPaymentRequest.class),
                eq(Optional.of("650000000000000000000002")));
        verify(checkoutService).startCheckoutPayment(eq(CART_ID), any(StartCheckoutPaymentRequest.class),
                eq(Optional.empty()));
    }
}
