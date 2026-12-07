package com.clothingstore.clothing_store_be.service.payment.confirmation;

import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.model.order.IssuedOrder;
import com.clothingstore.clothing_store_be.model.payment.ConfirmationStepResult;
import com.clothingstore.clothing_store_be.model.payment.PaymentConfirmation;
import com.clothingstore.clothing_store_be.service.order.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class FindExistingOrderStep implements PaymentConfirmationStep {

    private final OrderService orderService;

    @Override
    public ConfirmationStepResult execute(PaymentConfirmation confirmation) {
        String checkoutPaymentId = confirmation.getCheckoutPayment().id();
        orderService.findOrderForCheckoutPayment(checkoutPaymentId).ifPresent(existingOrder -> {
            log.warn(LogMessages.EXISTING_ORDER_REUSED, checkoutPaymentId, existingOrder.orderNumber());
            confirmation.setIssuedOrder(Optional.of(new IssuedOrder(existingOrder, Optional.empty())));
        });
        return ConfirmationStepResult.CONTINUE;
    }
}
