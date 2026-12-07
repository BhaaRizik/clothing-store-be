package com.clothingstore.clothing_store_be;

import com.clothingstore.clothing_store_be.exception.payment.InvalidPaymentSignatureException;
import com.clothingstore.clothing_store_be.model.payment.PaymentEvent;
import com.clothingstore.clothing_store_be.model.payment.PaymentRequest;
import com.clothingstore.clothing_store_be.model.payment.PaymentSession;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentDetails;
import com.clothingstore.clothing_store_be.service.payment.PaymentGateway;

import java.util.Map;
import java.util.Optional;

public class StubPaymentGateway implements PaymentGateway {

    static final String PROVIDER_NAME = "stub";
    static final String REDIRECT_URL_PREFIX = "https://pay.stub.example.test/";

    @Override
    public String providerName() {
        return PROVIDER_NAME;
    }

    @Override
    public PaymentSession createPayment(PaymentRequest paymentRequest) {
        String providerPaymentId = PROVIDER_NAME + "_" + paymentRequest.checkoutPaymentId();
        return new PaymentSession(providerPaymentId, REDIRECT_URL_PREFIX + providerPaymentId);
    }

    @Override
    public PaymentEvent verifyWebhook(byte[] rawPayload, Map<String, String> headers) {
        throw new InvalidPaymentSignatureException();
    }

    @Override
    public Optional<ProviderPaymentDetails> fetchPaymentDetails(String providerPaymentId) {
        return Optional.empty();
    }

    @Override
    public void refundPayment(String providerPaymentId) {
    }
}
