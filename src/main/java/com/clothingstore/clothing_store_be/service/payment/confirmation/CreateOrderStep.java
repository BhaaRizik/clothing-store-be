package com.clothingstore.clothing_store_be.service.payment.confirmation;

import com.clothingstore.clothing_store_be.model.order.IssuedOrder;
import com.clothingstore.clothing_store_be.model.payment.ConfirmationStepResult;
import com.clothingstore.clothing_store_be.model.payment.PaymentConfirmation;
import com.clothingstore.clothing_store_be.service.order.OrderService;
import com.clothingstore.clothing_store_be.service.product.StockReservationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CreateOrderStep implements PaymentConfirmationStep {

    private final OrderService orderService;
    private final StockReservationService stockReservationService;

    @Override
    public ConfirmationStepResult execute(PaymentConfirmation confirmation) {
        if (confirmation.getIssuedOrder().isPresent()) {
            return ConfirmationStepResult.CONTINUE;
        }
        IssuedOrder issuedOrder = orderService.createOrder(confirmation.getCheckoutPayment());
        boolean orderCreatedByConcurrentConfirmation = issuedOrder.accessToken().isEmpty();
        if (orderCreatedByConcurrentConfirmation) {
            stockReservationService.release(confirmation.getReservedItems());
        }
        confirmation.setReservedItems(List.of());
        confirmation.setIssuedOrder(Optional.of(issuedOrder));
        return ConfirmationStepResult.CONTINUE;
    }
}
