package com.clothingstore.clothing_store_be.service.product;

import com.clothingstore.clothing_store_be.model.order.OrderItem;
import com.clothingstore.clothing_store_be.repository.product.ProductVariantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class StockReservationService {

    private final ProductVariantRepository productVariantRepository;
    private final Clock clock;

    public Optional<OrderItem> reserve(List<OrderItem> items) {
        Instant now = clock.instant();
        List<OrderItem> reservedItems = new ArrayList<>();
        for (OrderItem item : items) {
            if (!productVariantRepository.decrementStockIfAvailable(item.variantId(), item.quantity(), now)) {
                release(reservedItems);
                return Optional.of(item);
            }
            reservedItems.add(item);
        }
        return Optional.empty();
    }

    public void release(List<OrderItem> items) {
        Instant now = clock.instant();
        items.forEach(item -> productVariantRepository.restoreStock(item.variantId(), item.quantity(), now));
    }
}
