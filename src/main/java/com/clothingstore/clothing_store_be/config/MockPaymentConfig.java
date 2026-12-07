package com.clothingstore.clothing_store_be.config;

import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.constants.PaymentConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Optional;
import java.util.function.Predicate;

@Slf4j
@Configuration
@RequiredArgsConstructor
@ConditionalOnProperty(name = PaymentConstants.PROVIDER_PROPERTY, havingValue = PaymentConstants.MOCK_PROVIDER)
public class MockPaymentConfig {

    private final PaymentProperties paymentProperties;

    @Bean
    SecretKey mockWebhookSigningKey() {
        byte[] keyBytes = Optional.ofNullable(paymentProperties.mock())
                .map(MockPaymentProperties::webhookSecret)
                .filter(Predicate.not(String::isBlank))
                .map(secret -> secret.getBytes(StandardCharsets.UTF_8))
                .orElseGet(MockPaymentConfig::generatePerBootKey);
        return new SecretKeySpec(keyBytes, PaymentConstants.HMAC_ALGORITHM);
    }

    @EventListener(ApplicationReadyEvent.class)
    void warnThatPaymentsAreSimulated() {
        log.warn(LogMessages.MOCK_PAYMENTS_ACTIVE);
    }

    private static byte[] generatePerBootKey() {
        log.info(LogMessages.MOCK_PAYMENT_PER_BOOT_KEY);
        byte[] keyBytes = new byte[PaymentConstants.MOCK_WEBHOOK_KEY_BYTES];
        new SecureRandom().nextBytes(keyBytes);
        return keyBytes;
    }
}
