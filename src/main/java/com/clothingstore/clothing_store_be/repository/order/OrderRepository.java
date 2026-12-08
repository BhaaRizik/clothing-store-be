package com.clothingstore.clothing_store_be.repository.order;

import com.clothingstore.clothing_store_be.model.order.Order;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface OrderRepository extends MongoRepository<Order, String>, OrderRepositoryCustom {

    Optional<Order> findByOrderNumber(String orderNumber);

    Optional<Order> findByCheckoutPaymentId(String checkoutPaymentId);
}
