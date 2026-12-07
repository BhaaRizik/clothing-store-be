package com.clothingstore.clothing_store_be.service.payment.confirmation;

import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.model.order.IssuedOrder;
import com.clothingstore.clothing_store_be.model.order.Order;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPayment;
import com.clothingstore.clothing_store_be.model.payment.ConfirmationStepResult;
import com.clothingstore.clothing_store_be.model.payment.PaymentConfirmation;
import com.clothingstore.clothing_store_be.repository.cart.CartRepository;
import com.clothingstore.clothing_store_be.repository.payment.CheckoutPaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CompletePaymentStep implements PaymentConfirmationStep {

    private final CheckoutPaymentRepository checkoutPaymentRepository;
    private final CartRepository cartRepository;
    private final Clock clock;

    @Override
    public ConfirmationStepResult execute(PaymentConfirmation confirmation) {
        CheckoutPayment checkoutPayment = confirmation.getCheckoutPayment();
        IssuedOrder issuedOrder = confirmation.getIssuedOrder().orElseThrow();
        Order order = issuedOrder.order();
        checkoutPaymentRepository.markSucceeded(checkoutPayment.id(), order.id(), order.orderNumber(),
                issuedOrder.accessToken().orElse(null), clock.instant());
        Optional.ofNullable(checkoutPayment.cartId()).ifPresent(cartRepository::deleteById);
        log.info(LogMessages.CHECKOUT_PAYMENT_SUCCEEDED, checkoutPayment.id(), order.orderNumber());
        return ConfirmationStepResult.CONTINUE;
    }
}
