package com.clothingstore.clothing_store_be.controller.order;

import com.clothingstore.clothing_store_be.config.SecurityConfig;
import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.dto.common.PageResponse;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderContactResponse;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderDetailsResponse;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderPaymentResponse;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderSummaryResponse;
import com.clothingstore.clothing_store_be.dto.order.OrderFulfillmentResponse;
import com.clothingstore.clothing_store_be.dto.order.UpdateOrderFulfillmentStatusRequest;
import com.clothingstore.clothing_store_be.exception.order.OrderConflictException;
import com.clothingstore.clothing_store_be.exception.order.OrderNotFoundException;
import com.clothingstore.clothing_store_be.exception.order.OrderStatusTransitionNotAllowedException;
import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import com.clothingstore.clothing_store_be.model.order.OrderPaymentStatus;
import com.clothingstore.clothing_store_be.service.auth.ActiveAccountAuthenticationService;
import com.clothingstore.clothing_store_be.service.auth.ActiveAdminAuthenticationService;
import com.clothingstore.clothing_store_be.service.order.AdminOrderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@Import(SecurityConfig.class)
@WebMvcTest(controllers = AdminOrderController.class, properties = {
        "app.admin.orders.pagination.max-page=3",
        "app.admin.orders.pagination.max-page-size=5",
        "app.admin.orders.pagination.default-page-size=4"})
class AdminOrderControllerTest {

    private static final String ORDERS_PATH = "/api/v1/admin/orders";
    private static final String ORDER_NUMBER = "CS-20261204-ABCDEF";
    private static final String ADMIN_ID = "650000000000000000000001";
    private static final AdminOrderDetailsResponse DETAILS = new AdminOrderDetailsResponse(ORDER_NUMBER,
            Instant.parse("2026-12-04T10:00:00Z"), Instant.parse("2026-12-05T10:00:00Z"), 1,
            new AdminOrderContactResponse("Dana Levi", "dana@example.test", "+972501234567"),
            new OrderFulfillmentResponse(FulfillmentMethod.PICKUP, null, "Pick up at Sarona"), List.of(),
            new Money("100.00", "ILS"), new Money("0.00", "ILS"), new Money("0.00", "ILS"), new Money("100.00", "ILS"),
            OrderPaymentStatus.PAID, OrderFulfillmentStatus.PROCESSING, new AdminOrderPaymentResponse("mock", "mock-1"),
            List.of(OrderFulfillmentStatus.READY_FOR_PICKUP));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminOrderService adminOrderService;

    @MockitoBean
    private ActiveAdminAuthenticationService activeAdminAuthenticationService;

    @MockitoBean
    private ActiveAccountAuthenticationService activeAccountAuthenticationService;

    private static RequestPostProcessor admin() {
        return jwt().jwt(token -> token.subject(ADMIN_ID)).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private static String updateBody(String status, String version) {
        return "{\"status\":" + status + ",\"version\":" + version + "}";
    }

    @Test
    void listUsesTheConfiguredDefaultsAndReturnsThePage() throws Exception {
        when(adminOrderService.listOrders(null, null, null, null, null, 0, 4, "newest")).thenReturn(new PageResponse<>(
                List.of(new AdminOrderSummaryResponse(ORDER_NUMBER, Instant.parse("2026-12-04T10:00:00Z"), "Dana Levi",
                        FulfillmentMethod.DELIVERY, 3, new Money("130.00", "ILS"), OrderPaymentStatus.PAID,
                        OrderFulfillmentStatus.NEW)), 0, 4, 1, 1));

        mockMvc.perform(get(ORDERS_PATH).with(admin()))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")))
                .andExpect(jsonPath("$.items[0].orderNumber").value(ORDER_NUMBER))
                .andExpect(jsonPath("$.items[0].createdAt").value("2026-12-04T10:00:00Z"))
                .andExpect(jsonPath("$.items[0].contactName").value("Dana Levi"))
                .andExpect(jsonPath("$.items[0].fulfillmentMethod").value("DELIVERY"))
                .andExpect(jsonPath("$.items[0].itemCount").value(3))
                .andExpect(jsonPath("$.items[0].total.amount").value("130.00"))
                .andExpect(jsonPath("$.items[0].paymentStatus").value("PAID"))
                .andExpect(jsonPath("$.items[0].fulfillmentStatus").value("NEW"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(4))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void listPassesEveryFilterAndTheSort() throws Exception {
        Instant from = Instant.parse("2026-12-01T00:00:00Z");
        Instant to = Instant.parse("2026-12-08T00:00:00Z");
        when(adminOrderService.listOrders(OrderFulfillmentStatus.READY_FOR_PICKUP, FulfillmentMethod.PICKUP,
                ORDER_NUMBER, from, to, 3, 5, "total_asc"))
                .thenReturn(new PageResponse<>(List.of(), 3, 5, 0, 0));

        mockMvc.perform(get(ORDERS_PATH).with(admin()).param("page", "3").param("size", "5")
                        .param("sort", "total_asc").param("fulfillmentStatus", "READY_FOR_PICKUP")
                        .param("fulfillmentMethod", "PICKUP").param("orderNumber", ORDER_NUMBER)
                        .param("createdFrom", "2026-12-01T00:00:00Z").param("createdTo", "2026-12-08T00:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty());

        verify(adminOrderService).listOrders(OrderFulfillmentStatus.READY_FOR_PICKUP, FulfillmentMethod.PICKUP,
                ORDER_NUMBER, from, to, 3, 5, "total_asc");
    }

    @ParameterizedTest
    @CsvSource({
            "page,-1", "page,4", "page,abc", "size,0", "size,6", "sort,price_asc", "sort,NEWEST",
            "fulfillmentStatus,CANCELLED", "fulfillmentStatus,new", "fulfillmentMethod,COURIER",
            "orderNumber,CS-123", "orderNumber,cs-20261204-abcdef", "createdFrom,yesterday",
            "createdTo,2026-13-01T00:00:00Z"})
    void invalidListParameterIsAValidationError(String parameter, String value) throws Exception {
        mockMvc.perform(get(ORDERS_PATH).with(admin()).param(parameter, value))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[0].field").value(parameter));

        verifyNoInteractions(adminOrderService);
    }

    @ParameterizedTest
    @CsvSource({"2026-12-08T00:00:00Z,2026-12-01T00:00:00Z", "2026-12-01T00:00:00Z,2026-12-01T00:00:00Z"})
    void createdFromNotBeforeCreatedToIsAValidationError(String createdFrom, String createdTo) throws Exception {
        mockMvc.perform(get(ORDERS_PATH).with(admin()).param("createdFrom", createdFrom).param("createdTo", createdTo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("createdFrom"))
                .andExpect(jsonPath("$.errors[0].message").value("must be earlier than createdTo"));

        verifyNoInteractions(adminOrderService);
    }

    @Test
    void openEndedCreatedRangeIsAccepted() throws Exception {
        when(adminOrderService.listOrders(null, null, null, Instant.parse("2026-12-01T00:00:00Z"), null, 0, 4,
                "newest"))
                .thenReturn(new PageResponse<>(List.of(), 0, 4, 0, 0));

        mockMvc.perform(get(ORDERS_PATH).with(admin()).param("createdFrom", "2026-12-01T00:00:00Z"))
                .andExpect(status().isOk());
    }

    @Test
    void pageLimitsAboveTheConfiguredMaximumsAreReportedTogether() throws Exception {
        mockMvc.perform(get(ORDERS_PATH).with(admin()).param("page", "4").param("size", "6"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(2))
                .andExpect(jsonPath("$.errors[0].field").value("page"))
                .andExpect(jsonPath("$.errors[0].message").value("must be less than or equal to 3"))
                .andExpect(jsonPath("$.errors[1].field").value("size"))
                .andExpect(jsonPath("$.errors[1].message").value("must be less than or equal to 5"));
    }

    @Test
    void detailsAreReturnedInTheRequestedLanguage() throws Exception {
        when(adminOrderService.getOrder(ORDER_NUMBER, Locale.of("he"))).thenReturn(DETAILS);

        mockMvc.perform(get(ORDERS_PATH + "/" + ORDER_NUMBER).with(admin()).header(HttpHeaders.ACCEPT_LANGUAGE, "he"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")))
                .andExpect(jsonPath("$.orderNumber").value(ORDER_NUMBER))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.contact.email").value("dana@example.test"))
                .andExpect(jsonPath("$.payment.provider").value("mock"))
                .andExpect(jsonPath("$.payment.providerPaymentId").value("mock-1"))
                .andExpect(jsonPath("$.allowedNextStatuses[0]").value("READY_FOR_PICKUP"))
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.checkoutPaymentId").doesNotExist())
                .andExpect(jsonPath("$.accessTokenHash").doesNotExist());
    }

    @Test
    void malformedOrderNumberIsAValidationErrorAndUnknownIsNotFound() throws Exception {
        mockMvc.perform(get(ORDERS_PATH + "/not-an-order").with(admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[0].field").value("orderNumber"));
        verifyNoInteractions(adminOrderService);

        when(adminOrderService.getOrder(ORDER_NUMBER, Locale.ENGLISH)).thenThrow(new OrderNotFoundException());
        mockMvc.perform(get(ORDERS_PATH + "/" + ORDER_NUMBER).with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
    }

    @Test
    void statusUpdatePassesTheAdminIdAndReturnsTheUpdatedDetails() throws Exception {
        UpdateOrderFulfillmentStatusRequest request =
                new UpdateOrderFulfillmentStatusRequest(OrderFulfillmentStatus.READY_FOR_PICKUP, 1L);
        when(adminOrderService.updateFulfillmentStatus(ORDER_NUMBER, request, ADMIN_ID, Locale.ENGLISH))
                .thenReturn(DETAILS);

        mockMvc.perform(patch(ORDERS_PATH + "/" + ORDER_NUMBER + "/fulfillment-status").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(updateBody("\"READY_FOR_PICKUP\"", "1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderNumber").value(ORDER_NUMBER));

        verify(adminOrderService).updateFulfillmentStatus(ORDER_NUMBER, request, ADMIN_ID, Locale.ENGLISH);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "{\"version\":1}|status",
            "{\"status\":null,\"version\":1}|status",
            "{\"status\":\"CANCELLED\",\"version\":1}|status",
            "{\"status\":\"PROCESSING\"}|version",
            "{\"status\":\"PROCESSING\",\"version\":-1}|version",
            "{\"status\":\"PROCESSING\",\"version\":\"1\"}|version",
            "{\"status\":\"PROCESSING\",\"version\":1.5}|version"})
    void invalidStatusUpdateBodyIsAValidationError(String body, String field) throws Exception {
        mockMvc.perform(patch(ORDERS_PATH + "/" + ORDER_NUMBER + "/fulfillment-status").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[0].field").value(field));

        verifyNoInteractions(adminOrderService);
    }

    @Test
    void malformedBodyAndMalformedOrderNumberAreValidationErrors() throws Exception {
        mockMvc.perform(patch(ORDERS_PATH + "/" + ORDER_NUMBER + "/fulfillment-status").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(patch(ORDERS_PATH + "/CS-1/fulfillment-status").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(updateBody("\"PROCESSING\"", "0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[0].field").value("orderNumber"));

        verifyNoInteractions(adminOrderService);
    }

    @Test
    void notAllowedTransitionAndStaleVersionAreDistinctConflicts() throws Exception {
        when(adminOrderService.updateFulfillmentStatus(eq(ORDER_NUMBER),
                eq(new UpdateOrderFulfillmentStatusRequest(OrderFulfillmentStatus.DELIVERED, 0L)), eq(ADMIN_ID), any()))
                .thenThrow(new OrderStatusTransitionNotAllowedException());
        when(adminOrderService.updateFulfillmentStatus(eq(ORDER_NUMBER),
                eq(new UpdateOrderFulfillmentStatusRequest(OrderFulfillmentStatus.PROCESSING, 7L)), eq(ADMIN_ID), any()))
                .thenThrow(new OrderConflictException());

        mockMvc.perform(patch(ORDERS_PATH + "/" + ORDER_NUMBER + "/fulfillment-status").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(updateBody("\"DELIVERED\"", "0")))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("ORDER_STATUS_TRANSITION_NOT_ALLOWED"));
        mockMvc.perform(patch(ORDERS_PATH + "/" + ORDER_NUMBER + "/fulfillment-status").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(updateBody("\"PROCESSING\"", "7")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ORDER_CONFLICT"));
    }

    @Test
    void missingTokenIs401AndNonAdminIs403WithoutCallingTheService() throws Exception {
        mockMvc.perform(get(ORDERS_PATH))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
        mockMvc.perform(get(ORDERS_PATH + "/" + ORDER_NUMBER)
                        .with(jwt().jwt(token -> token.subject(ADMIN_ID)).authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        mockMvc.perform(patch(ORDERS_PATH + "/" + ORDER_NUMBER + "/fulfillment-status")
                        .contentType(MediaType.APPLICATION_JSON).content(updateBody("\"PROCESSING\"", "0")))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(adminOrderService);
    }
}
