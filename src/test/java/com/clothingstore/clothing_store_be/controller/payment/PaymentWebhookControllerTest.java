package com.clothingstore.clothing_store_be.controller.payment;

import com.clothingstore.clothing_store_be.exception.payment.InvalidPaymentSignatureException;
import com.clothingstore.clothing_store_be.service.payment.PaymentWebhookService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.AdditionalMatchers.aryEq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@WebMvcTest(PaymentWebhookController.class)
class PaymentWebhookControllerTest {

    private static final String PAYLOAD = "{\"eventId\":\"evt_1\",\"providerPaymentId\":\"mock_abc\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentWebhookService paymentWebhookService;

    @Test
    void rawBodyAndHeadersAreHandedToTheService() throws Exception {
        mockMvc.perform(post("/api/v1/payments/webhooks").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Mock-Signature", "abc").content(PAYLOAD))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"));

        verify(paymentWebhookService).handlePaymentWebhook(aryEq(PAYLOAD.getBytes(StandardCharsets.UTF_8)),
                argThat((Map<String, String> headers) -> headers.entrySet().stream().anyMatch(header ->
                        header.getKey().equalsIgnoreCase("X-Mock-Signature") && header.getValue().equals("abc"))));
    }

    @Test
    void badSignatureIsUnauthorizedWithStableCode() throws Exception {
        doThrow(new InvalidPaymentSignatureException()).when(paymentWebhookService)
                .handlePaymentWebhook(any(byte[].class), anyMap());

        String body = mockMvc.perform(post("/api/v1/payments/webhooks").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Mock-Signature", "forged").content(PAYLOAD))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_PAYMENT_SIGNATURE"))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain("Exception").doesNotContain("forged");
    }

    @Test
    void missingBodyIsAValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/payments/webhooks").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void failureWhileApplyingTheEventIsA500SoTheProviderRetries() throws Exception {
        doThrow(new IllegalStateException("order store unavailable")).when(paymentWebhookService)
                .handlePaymentWebhook(any(byte[].class), anyMap());

        String body = mockMvc.perform(post("/api/v1/payments/webhooks").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Mock-Signature", "abc").content(PAYLOAD))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain("order store unavailable");
    }
}
