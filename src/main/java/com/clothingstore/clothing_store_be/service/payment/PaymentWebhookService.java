package com.clothingstore.clothing_store_be.service.payment;

import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.model.payment.PaymentEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentWebhookService {

    private final PaymentGateway paymentGateway;
    private final PaymentConfirmationService paymentConfirmationService;

    public void handlePaymentWebhook(byte[] rawPayload, Map<String, String> headers) {
        PaymentEvent paymentEvent = paymentGateway.verifyWebhook(rawPayload, headers);
        log.info(LogMessages.PAYMENT_WEBHOOK_RECEIVED, paymentEvent.eventId(), paymentEvent.providerPaymentId(),
                paymentEvent.outcome());
        paymentConfirmationService.applyPaymentOutcome(paymentEvent.providerPaymentId(), paymentEvent.outcome());
    }
}
