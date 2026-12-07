package com.clothingstore.clothing_store_be.repository.payment;

import com.clothingstore.clothing_store_be.model.payment.CheckoutPayment;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface CheckoutPaymentRepository extends MongoRepository<CheckoutPayment, String>,
        CheckoutPaymentStatusRepository {

    Optional<CheckoutPayment> findByProviderPaymentId(String providerPaymentId);
}
