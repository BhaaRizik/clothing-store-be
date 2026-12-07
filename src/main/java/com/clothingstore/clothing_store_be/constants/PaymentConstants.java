package com.clothingstore.clothing_store_be.constants;

import lombok.AccessLevel;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPaymentStatus;
import lombok.NoArgsConstructor;

import java.util.Set;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class PaymentConstants {

    public static final String PAYMENTS_PATH = "/api/v1/payments";
    public static final String WEBHOOKS_PATH = "/webhooks";
    public static final String MOCK_PAYMENT_PATH = "/mock/{providerPaymentId}";
    public static final String MOCK_PAYMENT_COMPLETION_PATH = "/mock/{providerPaymentId}/complete";
    public static final String MOCK_PAYMENTS_CORS_PATH_PATTERN = PAYMENTS_PATH + "/mock/**";
    public static final String PROVIDER_PROPERTY = "app.payment.provider";
    public static final String MOCK_PROVIDER = "mock";
    public static final String MOCK_SIGNATURE_HEADER = "X-Mock-Signature";
    public static final String HMAC_ALGORITHM = "HmacSHA256";
    public static final int MOCK_WEBHOOK_KEY_BYTES = 32;
    public static final int MOCK_IDENTIFIER_RANDOM_BYTES = 16;
    public static final String MOCK_PAYMENT_ID_PREFIX = "mock_";
    public static final String MOCK_EVENT_ID_PREFIX = "evt_";
    public static final Set<CheckoutPaymentStatus> LATE_SUCCESS_REFUNDABLE_STATUSES = Set.of(
            CheckoutPaymentStatus.EXPIRED, CheckoutPaymentStatus.FAILED, CheckoutPaymentStatus.CANCELLED);
    public static final String MOCK_REDIRECT_URL_FORMAT = "%s/checkout/mock-payment/%s";
}
