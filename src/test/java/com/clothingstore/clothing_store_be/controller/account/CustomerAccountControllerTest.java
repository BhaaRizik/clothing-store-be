package com.clothingstore.clothing_store_be.controller.account;

import com.clothingstore.clothing_store_be.config.SecurityConfig;
import com.clothingstore.clothing_store_be.dto.account.CustomerOrderSummaryResponse;
import com.clothingstore.clothing_store_be.dto.account.CustomerProfileResponse;
import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.dto.common.PageResponse;
import com.clothingstore.clothing_store_be.exception.auth.AuthenticationRequiredException;
import com.clothingstore.clothing_store_be.exception.order.OrderNotFoundException;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import com.clothingstore.clothing_store_be.model.order.OrderPaymentStatus;
import com.clothingstore.clothing_store_be.service.account.CustomerAccountService;
import com.clothingstore.clothing_store_be.service.account.CustomerOrderService;
import com.clothingstore.clothing_store_be.service.auth.ActiveAccountAuthenticationService;
import com.clothingstore.clothing_store_be.service.auth.ActiveAdminAuthenticationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@Import(SecurityConfig.class)
@WebMvcTest(CustomerAccountController.class)
class CustomerAccountControllerTest {

    private static final String CUSTOMER_ID = "650000000000000000000002";
    private static final String ORDER_NUMBER = "CS-20261204-ABCDEF";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerAccountService customerAccountService;

    @MockitoBean
    private CustomerOrderService customerOrderService;

    @MockitoBean
    private ActiveAdminAuthenticationService activeAdminAuthenticationService;

    @MockitoBean
    private ActiveAccountAuthenticationService activeAccountAuthenticationService;

    private static RequestPostProcessor tokenWithRole(String role) {
        return jwt().jwt(token -> token.subject(CUSTOMER_ID)).authorities(new SimpleGrantedAuthority(role));
    }

    @Test
    void returnsTheProfileOfTheCustomerTokenWithNoStore() throws Exception {
        when(customerAccountService.getCurrentCustomerProfile(CUSTOMER_ID))
                .thenReturn(new CustomerProfileResponse("Dana Levi", "dana@example.com", null));

        mockMvc.perform(get("/api/v1/account/me").with(tokenWithRole("ROLE_CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Dana Levi"))
                .andExpect(jsonPath("$.email").value("dana@example.com"))
                .andExpect(jsonPath("$.phone").doesNotExist())
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(header().string("Cache-Control", containsString("no-store")));
    }

    @Test
    void profileOfAnAccountThatIsNoLongerACustomerReturns401() throws Exception {
        when(customerAccountService.getCurrentCustomerProfile(CUSTOMER_ID))
                .thenThrow(new AuthenticationRequiredException());

        mockMvc.perform(get("/api/v1/account/me").with(tokenWithRole("ROLE_CUSTOMER")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"))
                .andExpect(header().string("WWW-Authenticate", "Bearer"));
    }

    @Test
    void missingTokenReturns401WithoutCallingTheServices() throws Exception {
        for (String path : List.of("/api/v1/account/me", "/api/v1/account/orders", "/api/v1/account/orders/" + ORDER_NUMBER)) {
            mockMvc.perform(get(path))
                    .andExpect(status().isUnauthorized())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
        }

        verifyNoInteractions(customerAccountService, customerOrderService);
    }

    @Test
    void adminTokenReturns403WithoutCallingTheServices() throws Exception {
        for (String path : List.of("/api/v1/account/me", "/api/v1/account/orders", "/api/v1/account/orders/" + ORDER_NUMBER)) {
            mockMvc.perform(get(path).with(tokenWithRole("ROLE_ADMIN")))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        }

        verifyNoInteractions(customerAccountService, customerOrderService);
    }

    @Test
    void listsOrdersWithTheConfiguredDefaultPageSize() throws Exception {
        when(customerOrderService.listCustomerOrders(CUSTOMER_ID, 0, 20)).thenReturn(new PageResponse<>(
                List.of(new CustomerOrderSummaryResponse(ORDER_NUMBER, Instant.parse("2026-12-04T10:00:00Z"),
                        new Money("110.00", "ILS"), 3, OrderPaymentStatus.PAID, OrderFulfillmentStatus.NEW)),
                0, 20, 1, 1));

        mockMvc.perform(get("/api/v1/account/orders").with(tokenWithRole("ROLE_CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].orderNumber").value(ORDER_NUMBER))
                .andExpect(jsonPath("$.items[0].createdAt").value("2026-12-04T10:00:00Z"))
                .andExpect(jsonPath("$.items[0].total.amount").value("110.00"))
                .andExpect(jsonPath("$.items[0].total.currency").value("ILS"))
                .andExpect(jsonPath("$.items[0].itemCount").value(3))
                .andExpect(jsonPath("$.items[0].paymentStatus").value("PAID"))
                .andExpect(jsonPath("$.items[0].fulfillmentStatus").value("NEW"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(header().string("Cache-Control", containsString("no-store")));
    }

    @Test
    void passesTheRequestedPageAndSize() throws Exception {
        when(customerOrderService.listCustomerOrders(CUSTOMER_ID, 3, 50))
                .thenReturn(new PageResponse<>(List.of(), 3, 50, 0, 0));

        mockMvc.perform(get("/api/v1/account/orders?page=3&size=50").with(tokenWithRole("ROLE_CUSTOMER")))
                .andExpect(status().isOk());

        verify(customerOrderService).listCustomerOrders(CUSTOMER_ID, 3, 50);
    }

    @Test
    void outOfRangeOrMalformedPaginationIsAValidationError() throws Exception {
        for (String query : List.of("page=-1", "page=10001", "size=0", "size=51", "page=abc", "size=1.5")) {
            mockMvc.perform(get("/api/v1/account/orders?" + query).with(tokenWithRole("ROLE_CUSTOMER")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }
        mockMvc.perform(get("/api/v1/account/orders?size=51").with(tokenWithRole("ROLE_CUSTOMER")))
                .andExpect(jsonPath("$.errors[0].field").value("size"))
                .andExpect(jsonPath("$.errors[0].message").value("must be less than or equal to 50"));

        verify(customerOrderService, never()).listCustomerOrders(anyString(), anyInt(), anyInt());
    }

    @Test
    void unknownOrForeignOrderReturns404() throws Exception {
        when(customerOrderService.getCustomerOrder(CUSTOMER_ID, ORDER_NUMBER, Locale.forLanguageTag("en")))
                .thenThrow(new OrderNotFoundException());

        mockMvc.perform(get("/api/v1/account/orders/" + ORDER_NUMBER).header("Accept-Language", "en")
                        .with(tokenWithRole("ROLE_CUSTOMER")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
    }
}
