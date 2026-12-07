package com.clothingstore.clothing_store_be.service.payment.confirmation;

import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.model.order.OrderItem;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPayment;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPaymentStatus;
import com.clothingstore.clothing_store_be.model.payment.ConfirmationStepResult;
import com.clothingstore.clothing_store_be.model.payment.PaymentConfirmation;
import com.clothingstore.clothing_store_be.repository.payment.CheckoutPaymentRepository;
import com.clothingstore.clothing_store_be.service.payment.PaymentGateway;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderPlacementSaga {

    private final VerifyProviderPaymentStep verifyProviderPaymentStep;
    private final FindExistingOrderStep findExistingOrderStep;
    private final ReserveStockStep reserveStockStep;
    private final CreateOrderStep createOrderStep;
    private final CompletePaymentStep completePaymentStep;
    private final CheckoutPaymentRepository checkoutPaymentRepository;
    private final PaymentGateway paymentGateway;
    private final Clock clock;

    public void placeOrder(CheckoutPayment confirmingPayment) {
        List<PaymentConfirmationStep> steps = List.of(
                verifyProviderPaymentStep,
                findExistingOrderStep,
                reserveStockStep,
                createOrderStep,
                completePaymentStep);
        PaymentConfirmation confirmation = new PaymentConfirmation(confirmingPayment);
        Deque<PaymentConfirmationStep> completedSteps = new ArrayDeque<>();
        PaymentConfirmationStep currentStep = steps.getFirst();
        try {
            for (PaymentConfirmationStep step : steps) {
                currentStep = step;
                ConfirmationStepResult result = step.execute(confirmation);
                completedSteps.push(step);
                if (result == ConfirmationStepResult.RETRY_LATER) {
                    undo(completedSteps, confirmation);
                    return;
                }
                if (result == ConfirmationStepResult.REFUND) {
                    refund(confirmation);
                    return;
                }
            }
        } catch (RuntimeException stepFailure) {
            log.error(LogMessages.PAYMENT_CONFIRMATION_STEP_FAILED, currentStep.getClass().getSimpleName(),
                    confirmingPayment.id(), stepFailure);
            undo(completedSteps, confirmation);
            throw stepFailure;
        }
    }

    private void undo(Deque<PaymentConfirmationStep> completedSteps, PaymentConfirmation confirmation) {
        completedSteps.forEach(step -> step.compensate(confirmation));
        checkoutPaymentRepository.transitionStatus(confirmation.getCheckoutPayment().id(),
                CheckoutPaymentStatus.CONFIRMING, CheckoutPaymentStatus.PENDING, clock.instant());
    }

    private void refund(PaymentConfirmation confirmation) {
        CheckoutPayment checkoutPayment = confirmation.getCheckoutPayment();
        paymentGateway.refundPayment(checkoutPayment.providerPaymentId());
        checkoutPaymentRepository.transitionStatus(checkoutPayment.id(), CheckoutPaymentStatus.CONFIRMING,
                CheckoutPaymentStatus.REFUNDED, clock.instant());
        log.warn(LogMessages.CHECKOUT_PAYMENT_REFUNDED, checkoutPayment.id(),
                confirmation.getOutOfStockItem().map(OrderItem::variantId).orElse(null));
    }
}
