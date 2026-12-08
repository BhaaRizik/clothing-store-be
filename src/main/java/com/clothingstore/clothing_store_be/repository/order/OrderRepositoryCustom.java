package com.clothingstore.clothing_store_be.repository.order;

import com.clothingstore.clothing_store_be.model.order.AdminOrderFilter;
import com.clothingstore.clothing_store_be.model.order.Order;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface OrderRepositoryCustom {

    Page<Order> findOrdersByAdminFilter(AdminOrderFilter adminOrderFilter, Pageable pageable);

    Optional<Order> updateFulfillmentStatusIfUnchanged(String orderNumber, long expectedVersion,
            OrderFulfillmentStatus expectedStatus, OrderFulfillmentStatus newStatus, Instant updatedAt);
}
