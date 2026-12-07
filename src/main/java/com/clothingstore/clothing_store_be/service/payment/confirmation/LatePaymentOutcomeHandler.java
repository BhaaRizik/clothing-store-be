package com.clothingstore.clothing_store_be.service.payment.confirmation;

import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.constants.PaymentConstants;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPayment;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPaymentStatus;
import com.clothingstore.clothing_store_be.model.payment.PaymentOutcome;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentDetails;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentStatus;
import com.clothingstore.clothing_store_be.repository.payment.CheckoutPaymentRepository;
import com.clothingstore.clothing_store_be.service.payment.PaymentGateway;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LatePaymentOutcomeHandler {

    private final CheckoutPaymentRepository checkoutPaymentRepository;
    private final PaymentGateway paymentGateway;
    private final Clock clock;

    public void handle(String checkoutPaymentId, PaymentOutcome paymentOutcome) {
        Optional<CheckoutPayment> latestPayment = checkoutPaymentRepository.findById(checkoutPaymentId);
        Optional<CheckoutPayment> closedPayment = latestPayment
                .filter(payment -> paymentOutcome == PaymentOutcome.SUCCEEDED)
                .filter(payment -> PaymentConstants.LATE_SUCCESS_REFUNDABLE_STATUSES.contains(payment.status()));
        if (closedPayment.isPresent()) {
            refundLateSuccess(closedPayment.get());
            return;
        }
        log.info(LogMessages.DUPLICATE_PAYMENT_OUTCOME_IGNORED, paymentOutcome, checkoutPaymentId,
                latestPayment.map(CheckoutPayment::status).map(Enum::name).orElse(LogMessages.UNKNOWN_PROVIDER_STATUS));
    }

    private void refundLateSuccess(CheckoutPayment closedPayment) {
        boolean providerReportsSuccess = paymentGateway.fetchPaymentDetails(closedPayment.providerPaymentId())
                .map(ProviderPaymentDetails::status)
                .filter(ProviderPaymentStatus.SUCCEEDED::equals)
                .isPresent();
        if (!providerReportsSuccess) {
            log.info(LogMessages.DUPLICATE_PAYMENT_OUTCOME_IGNORED, PaymentOutcome.SUCCEEDED, closedPayment.id(),
                    closedPayment.status());
            return;
        }
        paymentGateway.refundPayment(closedPayment.providerPaymentId());
        checkoutPaymentRepository.transitionStatus(closedPayment.id(), closedPayment.status(),
                        CheckoutPaymentStatus.REFUNDED, clock.instant())
                .ifPresent(refundedPayment -> log.warn(LogMessages.LATE_SUCCESS_REFUNDED, closedPayment.id(),
                        closedPayment.status(), closedPayment.providerPaymentId()));
    }
}
