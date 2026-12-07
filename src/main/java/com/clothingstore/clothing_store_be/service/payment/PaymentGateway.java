package com.clothingstore.clothing_store_be.service.payment;

import com.clothingstore.clothing_store_be.model.payment.PaymentEvent;
import com.clothingstore.clothing_store_be.model.payment.PaymentRequest;
import com.clothingstore.clothing_store_be.model.payment.PaymentSession;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentDetails;

import java.util.Map;
import java.util.Optional;

public interface PaymentGateway {

    String providerName();

    PaymentSession createPayment(PaymentRequest paymentRequest);

    PaymentEvent verifyWebhook(byte[] rawPayload, Map<String, String> headers);

    Optional<ProviderPaymentDetails> fetchPaymentDetails(String providerPaymentId);

    void refundPayment(String providerPaymentId);
}
