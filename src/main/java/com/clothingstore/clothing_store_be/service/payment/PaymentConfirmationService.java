package com.clothingstore.clothing_store_be.service.payment;

import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.mapper.payment.PaymentMapper;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPayment;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPaymentStatus;
import com.clothingstore.clothing_store_be.model.payment.PaymentOutcome;
import com.clothingstore.clothing_store_be.repository.payment.CheckoutPaymentRepository;
import com.clothingstore.clothing_store_be.service.payment.confirmation.LatePaymentOutcomeHandler;
import com.clothingstore.clothing_store_be.service.payment.confirmation.OrderPlacementSaga;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentConfirmationService {

    private final CheckoutPaymentRepository checkoutPaymentRepository;
    private final OrderPlacementSaga orderPlacementSaga;
    private final LatePaymentOutcomeHandler latePaymentOutcomeHandler;
    private final PaymentMapper paymentMapper;
    private final Clock clock;

    public void applyPaymentOutcome(String providerPaymentId, PaymentOutcome paymentOutcome) {
        Optional<CheckoutPayment> checkoutPayment = Optional.ofNullable(providerPaymentId)
                .flatMap(checkoutPaymentRepository::findByProviderPaymentId);
        if (checkoutPayment.isEmpty()) {
            log.warn(LogMessages.UNKNOWN_PROVIDER_PAYMENT_IGNORED, providerPaymentId);
            return;
        }
        String checkoutPaymentId = checkoutPayment.get().id();
        CheckoutPaymentStatus claimedStatus = paymentMapper.toClaimedCheckoutPaymentStatus(paymentOutcome);
        Optional<CheckoutPayment> claimedPayment = checkoutPaymentRepository.transitionStatus(checkoutPaymentId,
                CheckoutPaymentStatus.PENDING, claimedStatus, clock.instant());

        if (claimedPayment.isEmpty()) {
            latePaymentOutcomeHandler.handle(checkoutPaymentId, paymentOutcome);
            return;
        }

        log.info(LogMessages.CHECKOUT_PAYMENT_TRANSITIONED, checkoutPaymentId, CheckoutPaymentStatus.PENDING,
                claimedStatus);
        if (paymentOutcome == PaymentOutcome.SUCCEEDED) {
            orderPlacementSaga.placeOrder(claimedPayment.get());
        }
    }
}
