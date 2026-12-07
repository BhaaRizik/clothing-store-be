package com.clothingstore.clothing_store_be.controller.payment;

import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.dto.payment.CompleteMockPaymentRequest;
import com.clothingstore.clothing_store_be.dto.payment.MockPaymentCompletionResponse;
import com.clothingstore.clothing_store_be.dto.payment.MockPaymentResponse;
import com.clothingstore.clothing_store_be.exception.payment.PaymentExpiredException;
import com.clothingstore.clothing_store_be.exception.payment.PaymentNotFoundException;
import com.clothingstore.clothing_store_be.model.payment.PaymentOutcome;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentStatus;
import com.clothingstore.clothing_store_be.service.payment.MockPaymentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@WebMvcTest(MockPaymentController.class)
class MockPaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MockPaymentService mockPaymentService;

    @Test
    void mockPaymentDetailsAreReturned() throws Exception {
        when(mockPaymentService.getMockPayment("mock_abc")).thenReturn(new MockPaymentResponse(
                new Money("109.80", "ILS"), ProviderPaymentStatus.PENDING, Instant.parse("2026-12-04T10:30:00Z")));

        mockMvc.perform(get("/api/v1/payments/mock/mock_abc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount.amount").value("109.80"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.expiresAt").value("2026-12-04T10:30:00Z"));
    }

    @Test
    void unknownMockPaymentIsPaymentNotFound() throws Exception {
        when(mockPaymentService.getMockPayment("mock_unknown")).thenThrow(new PaymentNotFoundException());

        mockMvc.perform(get("/api/v1/payments/mock/mock_unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PAYMENT_NOT_FOUND"));
    }

    @Test
    void completionReturnsTheReturnUrl() throws Exception {
        when(mockPaymentService.completeMockPayment("mock_abc", new CompleteMockPaymentRequest(PaymentOutcome.FAILED)))
                .thenReturn(new MockPaymentCompletionResponse("http://localhost:5173/checkout/result/p1"));

        mockMvc.perform(post("/api/v1/payments/mock/mock_abc/complete").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"outcome\":\"FAILED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.returnUrl").value("http://localhost:5173/checkout/result/p1"));
    }

    @Test
    void expiredCompletionIsAConflict() throws Exception {
        when(mockPaymentService.completeMockPayment("mock_abc", new CompleteMockPaymentRequest(PaymentOutcome.SUCCEEDED)))
                .thenThrow(new PaymentExpiredException());

        mockMvc.perform(post("/api/v1/payments/mock/mock_abc/complete").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"outcome\":\"SUCCEEDED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PAYMENT_EXPIRED"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"outcome\":\"PAID\"}", "{\"outcome\":null}", ""})
    void invalidOutcomeIsAValidationError(String body) throws Exception {
        mockMvc.perform(post("/api/v1/payments/mock/mock_abc/complete").contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        verifyNoInteractions(mockPaymentService);
    }
}
