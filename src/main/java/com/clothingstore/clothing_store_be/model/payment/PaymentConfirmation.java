package com.clothingstore.clothing_store_be.model.payment;

import com.clothingstore.clothing_store_be.model.order.IssuedOrder;
import com.clothingstore.clothing_store_be.model.order.OrderItem;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Optional;

@Getter
@Setter
@RequiredArgsConstructor
public class PaymentConfirmation {

    private final CheckoutPayment checkoutPayment;
    private List<OrderItem> reservedItems = List.of();
    private Optional<OrderItem> outOfStockItem = Optional.empty();
    private Optional<IssuedOrder> issuedOrder = Optional.empty();
}
