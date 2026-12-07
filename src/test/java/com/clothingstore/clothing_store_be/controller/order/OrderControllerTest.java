package com.clothingstore.clothing_store_be.controller.order;

import com.clothingstore.clothing_store_be.dto.common.ImageResponse;
import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.dto.order.OrderFulfillmentResponse;
import com.clothingstore.clothing_store_be.dto.order.OrderItemResponse;
import com.clothingstore.clothing_store_be.dto.order.OrderResponse;
import com.clothingstore.clothing_store_be.dto.product.ProductColorResponse;
import com.clothingstore.clothing_store_be.exception.order.OrderNotFoundException;
import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import com.clothingstore.clothing_store_be.model.order.OrderPaymentStatus;
import com.clothingstore.clothing_store_be.service.order.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@WebMvcTest(OrderController.class)
class OrderControllerTest {

    private static final String ORDER_NUMBER = "CS-20261204-ABCDEF";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;

    @Test
    void orderIsReturnedInTheRequestedLanguageWithoutCaching() throws Exception {
        Locale hebrew = Locale.of("he");
        when(orderService.getOrder(ORDER_NUMBER, "order-token", hebrew)).thenReturn(new OrderResponse(ORDER_NUMBER,
                Instant.parse("2026-12-04T10:00:00Z"), List.of(new OrderItemResponse("650000000000000000000c01",
                        "650000000000000000000b01", "oxford-shirt", "חולצה", new ImageResponse("/img/blue.svg", "כחול"),
                        "M", new ProductColorResponse("blue", "כחול", "#0000FF"), 2, new Money("39.90", "ILS"),
                        new Money("79.80", "ILS"))),
                new Money("79.80", "ILS"), new Money("0.00", "ILS"), new Money("79.80", "ILS"),
                new OrderFulfillmentResponse(FulfillmentMethod.PICKUP, null, "איסוף"), "Dana Levi",
                OrderPaymentStatus.PAID));

        mockMvc.perform(get("/api/v1/orders/" + ORDER_NUMBER).header("X-Order-Token", "order-token")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "he"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.orderNumber").value(ORDER_NUMBER))
                .andExpect(jsonPath("$.items[0].productName").value("חולצה"))
                .andExpect(jsonPath("$.items[0].productSlug").value("oxford-shirt"))
                .andExpect(jsonPath("$.items[0].image.url").value("/img/blue.svg"))
                .andExpect(jsonPath("$.items[0].color.name").value("כחול"))
                .andExpect(jsonPath("$.items[0].lineTotal.amount").value("79.80"))
                .andExpect(jsonPath("$.items[0].status").doesNotExist())
                .andExpect(jsonPath("$.fulfillment.method").value("PICKUP"))
                .andExpect(jsonPath("$.fulfillment.address").doesNotExist())
                .andExpect(jsonPath("$.fulfillment.pickupInstructions").value("איסוף"))
                .andExpect(jsonPath("$.contactName").value("Dana Levi"))
                .andExpect(jsonPath("$.paymentStatus").value("PAID"));
    }

    @Test
    void wrongTokenIsOrderNotFoundAndMissingTokenIsValidationError() throws Exception {
        when(orderService.getOrder(ORDER_NUMBER, "wrong", Locale.ENGLISH)).thenThrow(new OrderNotFoundException());

        mockMvc.perform(get("/api/v1/orders/" + ORDER_NUMBER).header("X-Order-Token", "wrong"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
        mockMvc.perform(get("/api/v1/orders/" + ORDER_NUMBER))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[0].field").value("X-Order-Token"));
    }

    @Test
    void missingTokenNeverReachesTheService() throws Exception {
        mockMvc.perform(get("/api/v1/orders/" + ORDER_NUMBER)).andExpect(status().isBadRequest());
        verifyNoInteractions(orderService);
    }
}
