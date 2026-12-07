package com.clothingstore.clothing_store_be.service.payment;

import com.clothingstore.clothing_store_be.config.MockPaymentProperties;
import com.clothingstore.clothing_store_be.config.PaymentProperties;
import com.clothingstore.clothing_store_be.exception.payment.InvalidPaymentSignatureException;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapperImpl;
import com.clothingstore.clothing_store_be.mapper.payment.PaymentMapperImpl;
import com.clothingstore.clothing_store_be.model.payment.MockProviderPayment;
import com.clothingstore.clothing_store_be.model.payment.PaymentEvent;
import com.clothingstore.clothing_store_be.model.payment.PaymentOutcome;
import com.clothingstore.clothing_store_be.model.payment.PaymentRequest;
import com.clothingstore.clothing_store_be.model.payment.PaymentSession;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentDetails;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentStatus;
import com.clothingstore.clothing_store_be.repository.payment.MockProviderPaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MockPaymentGatewayTest {

    private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");
    private static final byte[] PAYLOAD = ("{\"eventId\":\"evt_1\",\"providerPaymentId\":\"mock_abc\","
            + "\"outcome\":\"SUCCEEDED\",\"occurredAt\":\"2026-12-04T10:00:00Z\"}").getBytes(StandardCharsets.UTF_8);

    @Mock
    private MockProviderPaymentRepository mockProviderPaymentRepository;

    private MockPaymentGateway gateway;

    @BeforeEach
    void createGateway() {
        gateway = gatewayWithSecret("test-secret");
    }

    private MockPaymentGateway gatewayWithSecret(String secret) {
        return new MockPaymentGateway(mockProviderPaymentRepository,
                new PaymentProperties("mock", "http://localhost:5173", new MockPaymentProperties(secret)),
                new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"),
                JsonMapper.builder().build(), new PaymentMapperImpl(new MoneyMapperImpl()), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void signedPayloadVerifiesToTheEvent() {
        String signature = gateway.signWebhookPayload(PAYLOAD);

        PaymentEvent event = gateway.verifyWebhook(PAYLOAD, Map.of("X-Mock-Signature", signature));

        assertThat(event).isEqualTo(new PaymentEvent("evt_1", "mock_abc", PaymentOutcome.SUCCEEDED, NOW));
        assertThat(signature).matches("[0-9a-f]{64}");
    }

    @Test
    void signatureHeaderNameIsCaseInsensitive() {
        String signature = gateway.signWebhookPayload(PAYLOAD);

        assertThat(gateway.verifyWebhook(PAYLOAD, Map.of("x-mock-signature", signature.toUpperCase())).outcome())
                .isEqualTo(PaymentOutcome.SUCCEEDED);
    }

    @Test
    void tamperedPayloadIsRejected() {
        String signature = gateway.signWebhookPayload(PAYLOAD);
        byte[] tampered = new String(PAYLOAD, StandardCharsets.UTF_8).replace("SUCCEEDED", "FAILED")
                .getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> gateway.verifyWebhook(tampered, Map.of("X-Mock-Signature", signature)))
                .isInstanceOf(InvalidPaymentSignatureException.class);
    }

    @Test
    void signatureFromAnotherKeyIsRejected() {
        String foreignSignature = gatewayWithSecret("other-secret").signWebhookPayload(PAYLOAD);

        assertThatThrownBy(() -> gateway.verifyWebhook(PAYLOAD, Map.of("X-Mock-Signature", foreignSignature)))
                .isInstanceOf(InvalidPaymentSignatureException.class);
    }

    @Test
    void missingSignatureHeaderIsRejected() {
        assertThatThrownBy(() -> gateway.verifyWebhook(PAYLOAD, Map.of("Content-Type", "application/json")))
                .isInstanceOf(InvalidPaymentSignatureException.class);
    }

    @Test
    void signedButMalformedOrIncompletePayloadIsRejected() {
        for (String text : new String[]{"not json", "{\"eventId\":\"evt_1\"}"}) {
            byte[] payload = text.getBytes(StandardCharsets.UTF_8);
            String signature = gateway.signWebhookPayload(payload);
            assertThatThrownBy(() -> gateway.verifyWebhook(payload, Map.of("X-Mock-Signature", signature)))
                    .isInstanceOf(InvalidPaymentSignatureException.class);
        }
    }

    @Test
    void createPaymentStoresPendingProviderStateAndReturnsMockRedirect() {
        when(mockProviderPaymentRepository.insert(any(MockProviderPayment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PaymentSession session = gateway.createPayment(new PaymentRequest("checkout-1", new BigDecimal("109.80"), "ILS",
                "http://localhost:5173/checkout/result/checkout-1", NOW.plusSeconds(1800)));

        ArgumentCaptor<MockProviderPayment> saved = ArgumentCaptor.forClass(MockProviderPayment.class);
        verify(mockProviderPaymentRepository).insert(saved.capture());
        assertThat(session.providerPaymentId()).matches("mock_[0-9a-f]{32}");
        assertThat(session.redirectUrl())
                .isEqualTo("http://localhost:5173/checkout/mock-payment/" + session.providerPaymentId());
        assertThat(saved.getValue().id()).isEqualTo(session.providerPaymentId());
        assertThat(saved.getValue().status()).isEqualTo(ProviderPaymentStatus.PENDING);
        assertThat(saved.getValue().checkoutPaymentId()).isEqualTo("checkout-1");
        assertThat(saved.getValue().returnUrl()).isEqualTo("http://localhost:5173/checkout/result/checkout-1");
    }

    @Test
    void fetchPaymentDetailsReturnsStoredStatusAmountAndCurrency() {
        when(mockProviderPaymentRepository.findById("mock_paid")).thenReturn(Optional.of(new MockProviderPayment(
                "mock_paid", "checkout-1", BigDecimal.TEN, "ILS", ProviderPaymentStatus.SUCCEEDED, "url", NOW, NOW, NOW,
                1L)));
        when(mockProviderPaymentRepository.findById("mock_unknown")).thenReturn(Optional.empty());

        assertThat(gateway.fetchPaymentDetails("mock_paid"))
                .contains(new ProviderPaymentDetails(ProviderPaymentStatus.SUCCEEDED, BigDecimal.TEN, "ILS"));
        assertThat(gateway.fetchPaymentDetails("mock_unknown")).isEmpty();
        assertThat(gateway.providerName()).isEqualTo("mock");
    }

    @Test
    void refundMovesSucceededProviderPaymentToRefunded() {
        gateway.refundPayment("mock_paid");

        verify(mockProviderPaymentRepository).updateStatusWhenCurrent("mock_paid", ProviderPaymentStatus.SUCCEEDED,
                ProviderPaymentStatus.REFUNDED, NOW);
    }

    @Test
    void signatureCoversTheExactBytesIncludingWhitespace() {
        byte[] reformatted = new String(PAYLOAD, StandardCharsets.UTF_8).replace(",", ", ").getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> gateway.verifyWebhook(reformatted,
                Map.of("X-Mock-Signature", gateway.signWebhookPayload(PAYLOAD))))
                .isInstanceOf(InvalidPaymentSignatureException.class);
    }
}
