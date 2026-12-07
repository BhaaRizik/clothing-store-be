package com.clothingstore.clothing_store_be.repository.payment;

import com.clothingstore.clothing_store_be.model.payment.CheckoutPayment;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPaymentStatus;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface CheckoutPaymentStatusRepository {

    Optional<CheckoutPayment> transitionStatus(String checkoutPaymentId, CheckoutPaymentStatus expectedStatus,
            CheckoutPaymentStatus newStatus, Instant updatedAt);

    Optional<CheckoutPayment> markSucceeded(String checkoutPaymentId, String orderId, String orderNumber,
            String orderAccessToken, Instant updatedAt);
}
