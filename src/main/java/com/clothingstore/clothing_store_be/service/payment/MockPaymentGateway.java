package com.clothingstore.clothing_store_be.service.payment;

import com.clothingstore.clothing_store_be.config.PaymentProperties;
import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.constants.PaymentConstants;
import com.clothingstore.clothing_store_be.exception.payment.InvalidPaymentSignatureException;
import com.clothingstore.clothing_store_be.mapper.payment.PaymentMapper;
import com.clothingstore.clothing_store_be.model.payment.MockProviderPayment;
import com.clothingstore.clothing_store_be.model.payment.PaymentEvent;
import com.clothingstore.clothing_store_be.model.payment.PaymentRequest;
import com.clothingstore.clothing_store_be.model.payment.PaymentSession;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentDetails;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentStatus;
import com.clothingstore.clothing_store_be.repository.payment.MockProviderPaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import javax.crypto.Mac;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = PaymentConstants.PROVIDER_PROPERTY, havingValue = PaymentConstants.MOCK_PROVIDER)
public class MockPaymentGateway implements PaymentGateway {

    private final MockProviderPaymentRepository mockProviderPaymentRepository;
    private final PaymentProperties paymentProperties;
    private final SecretKey mockWebhookSigningKey;
    private final JsonMapper jsonMapper;
    private final PaymentMapper paymentMapper;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public String providerName() {
        return PaymentConstants.MOCK_PROVIDER;
    }

    @Override
    public PaymentSession createPayment(PaymentRequest paymentRequest) {
        Instant now = clock.instant();
        String providerPaymentId = PaymentConstants.MOCK_PAYMENT_ID_PREFIX + randomHex();
        mockProviderPaymentRepository.insert(new MockProviderPayment(providerPaymentId,
                paymentRequest.checkoutPaymentId(), paymentRequest.amount(), paymentRequest.currency(),
                ProviderPaymentStatus.PENDING, paymentRequest.returnUrl(), paymentRequest.expiresAt(), now, now, null));
        return new PaymentSession(providerPaymentId, PaymentConstants.MOCK_REDIRECT_URL_FORMAT.formatted(
                paymentProperties.returnBaseUrl(), providerPaymentId));
    }

    @Override
    public PaymentEvent verifyWebhook(byte[] rawPayload, Map<String, String> headers) {
        String receivedSignature = Optional.ofNullable(headers)
                .orElseGet(Map::of)
                .entrySet()
                .stream()
                .filter(header -> PaymentConstants.MOCK_SIGNATURE_HEADER.equalsIgnoreCase(header.getKey()))
                .map(Map.Entry::getValue)
                .filter(Objects::nonNull)
                .findFirst()
                .map(signature -> signature.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(InvalidPaymentSignatureException::new);
        byte[] payload = Optional.ofNullable(rawPayload).orElseThrow(InvalidPaymentSignatureException::new);
        boolean signatureMatches = MessageDigest.isEqual(
                signWebhookPayload(payload).getBytes(StandardCharsets.US_ASCII),
                receivedSignature.getBytes(StandardCharsets.US_ASCII));
        if (!signatureMatches) {
            throw new InvalidPaymentSignatureException();
        }
        return parsePaymentEvent(payload);
    }

    @Override
    public Optional<ProviderPaymentDetails> fetchPaymentDetails(String providerPaymentId) {
        return Optional.ofNullable(providerPaymentId)
                .flatMap(mockProviderPaymentRepository::findById)
                .map(paymentMapper::toProviderPaymentDetails);
    }

    @Override
    public void refundPayment(String providerPaymentId) {
        mockProviderPaymentRepository.updateStatusWhenCurrent(providerPaymentId, ProviderPaymentStatus.SUCCEEDED,
                ProviderPaymentStatus.REFUNDED, clock.instant());
    }

    public String signWebhookPayload(byte[] payload) {
        try {
            Mac mac = Mac.getInstance(PaymentConstants.HMAC_ALGORITHM);
            mac.init(mockWebhookSigningKey);
            return HexFormat.of().formatHex(mac.doFinal(payload));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(ErrorMessages.WEBHOOK_SIGNING_UNAVAILABLE, exception);
        }
    }

    private PaymentEvent parsePaymentEvent(byte[] payload) {
        try {
            return Optional.ofNullable(jsonMapper.readValue(payload, PaymentEvent.class))
                    .filter(event -> event.providerPaymentId() != null && event.outcome() != null)
                    .orElseThrow(InvalidPaymentSignatureException::new);
        } catch (JacksonException exception) {
            throw new InvalidPaymentSignatureException(exception);
        }
    }

    private String randomHex() {
        byte[] randomBytes = new byte[PaymentConstants.MOCK_IDENTIFIER_RANDOM_BYTES];
        secureRandom.nextBytes(randomBytes);
        return HexFormat.of().formatHex(randomBytes);
    }
}
