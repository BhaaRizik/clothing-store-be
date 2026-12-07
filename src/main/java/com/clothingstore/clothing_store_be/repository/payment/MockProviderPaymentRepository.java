package com.clothingstore.clothing_store_be.repository.payment;

import com.clothingstore.clothing_store_be.model.payment.MockProviderPayment;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;

import java.time.Instant;

public interface MockProviderPaymentRepository extends MongoRepository<MockProviderPayment, String> {

    @Query("{ '_id': ?0, 'status': ?1 }")
    @Update("{ '$set': { 'status': ?2, 'updatedAt': ?3 }, '$inc': { 'version': 1 } }")
    long updateStatusWhenCurrent(String providerPaymentId, ProviderPaymentStatus currentStatus,
            ProviderPaymentStatus newStatus, Instant updatedAt);
}
