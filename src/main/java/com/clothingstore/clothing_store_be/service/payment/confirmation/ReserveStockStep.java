package com.clothingstore.clothing_store_be.service.payment.confirmation;

import com.clothingstore.clothing_store_be.model.order.OrderItem;
import com.clothingstore.clothing_store_be.model.payment.ConfirmationStepResult;
import com.clothingstore.clothing_store_be.model.payment.PaymentConfirmation;
import com.clothingstore.clothing_store_be.service.product.StockReservationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ReserveStockStep implements PaymentConfirmationStep {

    private final StockReservationService stockReservationService;

    @Override
    public ConfirmationStepResult execute(PaymentConfirmation confirmation) {
        if (confirmation.getIssuedOrder().isPresent()) {
            return ConfirmationStepResult.CONTINUE;
        }
        List<OrderItem> orderedItems = Optional.ofNullable(confirmation.getCheckoutPayment().items())
                .orElseGet(List::of);
        Optional<OrderItem> outOfStockItem = stockReservationService.reserve(orderedItems);
        if (outOfStockItem.isPresent()) {
            confirmation.setOutOfStockItem(outOfStockItem);
            return ConfirmationStepResult.REFUND;
        }
        confirmation.setReservedItems(orderedItems);
        return ConfirmationStepResult.CONTINUE;
    }

    @Override
    public void compensate(PaymentConfirmation confirmation) {
        stockReservationService.release(confirmation.getReservedItems());
        confirmation.setReservedItems(List.of());
    }
}
