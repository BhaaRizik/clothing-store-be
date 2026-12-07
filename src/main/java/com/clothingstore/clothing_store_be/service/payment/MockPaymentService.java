package com.clothingstore.clothing_store_be.service.payment;

import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.constants.PaymentConstants;
import com.clothingstore.clothing_store_be.dto.payment.CompleteMockPaymentRequest;
import com.clothingstore.clothing_store_be.dto.payment.MockPaymentCompletionResponse;
import com.clothingstore.clothing_store_be.dto.payment.MockPaymentResponse;
import com.clothingstore.clothing_store_be.exception.payment.PaymentExpiredException;
import com.clothingstore.clothing_store_be.exception.payment.PaymentNotFoundException;
import com.clothingstore.clothing_store_be.mapper.payment.PaymentMapper;
import com.clothingstore.clothing_store_be.model.payment.MockProviderPayment;
import com.clothingstore.clothing_store_be.model.payment.PaymentEvent;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentStatus;
import com.clothingstore.clothing_store_be.repository.payment.MockProviderPaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = PaymentConstants.PROVIDER_PROPERTY, havingValue = PaymentConstants.MOCK_PROVIDER)
public class MockPaymentService {

    private final MockProviderPaymentRepository mockProviderPaymentRepository;
    private final MockPaymentGateway mockPaymentGateway;
    private final PaymentWebhookService paymentWebhookService;
    private final PaymentMapper paymentMapper;
    private final StoreProperties storeProperties;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    public MockPaymentResponse getMockPayment(String providerPaymentId) {
        return paymentMapper.toMockPaymentResponse(requireMockPayment(providerPaymentId), storeProperties);
    }

    public MockPaymentCompletionResponse completeMockPayment(String providerPaymentId,
            CompleteMockPaymentRequest request) {
        MockProviderPayment mockPayment = requireMockPayment(providerPaymentId);
        MockPaymentCompletionResponse completionResponse = paymentMapper.toMockPaymentCompletionResponse(mockPayment);
        if (mockPayment.status() != ProviderPaymentStatus.PENDING) {
            return completionResponse;
        }
        Instant now = clock.instant();
        if (now.isAfter(mockPayment.expiresAt())) {
            throw new PaymentExpiredException();
        }
        long completedPayments = mockProviderPaymentRepository.updateStatusWhenCurrent(providerPaymentId,
                ProviderPaymentStatus.PENDING, paymentMapper.toProviderPaymentStatus(request.outcome()), now);
        if (completedPayments == 0) {
            return completionResponse;
        }
        log.info(LogMessages.MOCK_PAYMENT_COMPLETED, providerPaymentId, request.outcome());
        byte[] webhookPayload = jsonMapper.writeValueAsBytes(new PaymentEvent(
                PaymentConstants.MOCK_EVENT_ID_PREFIX + UUID.randomUUID(), providerPaymentId, request.outcome(), now));
        paymentWebhookService.handlePaymentWebhook(webhookPayload,
                Map.of(PaymentConstants.MOCK_SIGNATURE_HEADER, mockPaymentGateway.signWebhookPayload(webhookPayload)));
        return completionResponse;
    }

    private MockProviderPayment requireMockPayment(String providerPaymentId) {
        return Optional.ofNullable(providerPaymentId)
                .flatMap(mockProviderPaymentRepository::findById)
                .orElseThrow(PaymentNotFoundException::new);
    }
}
