package com.clothingstore.clothing_store_be.repository.payment;

import com.clothingstore.clothing_store_be.constants.DocumentFieldConstants;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPayment;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPaymentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class CheckoutPaymentStatusRepositoryImpl implements CheckoutPaymentStatusRepository {

    private final MongoTemplate mongoTemplate;

    @Override
    public Optional<CheckoutPayment> transitionStatus(String checkoutPaymentId, CheckoutPaymentStatus expectedStatus,
            CheckoutPaymentStatus newStatus, Instant updatedAt) {
        return updateWhenInStatus(checkoutPaymentId, expectedStatus, statusUpdate(newStatus, updatedAt));
    }

    @Override
    public Optional<CheckoutPayment> markSucceeded(String checkoutPaymentId, String orderId, String orderNumber,
            String orderAccessToken, Instant updatedAt) {
        Update succeeded = statusUpdate(CheckoutPaymentStatus.SUCCEEDED, updatedAt)
                .set(DocumentFieldConstants.ORDER_ID, orderId)
                .set(DocumentFieldConstants.ORDER_NUMBER, orderNumber)
                .set(DocumentFieldConstants.ORDER_ACCESS_TOKEN, orderAccessToken);
        return updateWhenInStatus(checkoutPaymentId, CheckoutPaymentStatus.CONFIRMING, succeeded);
    }

    private Optional<CheckoutPayment> updateWhenInStatus(String checkoutPaymentId, CheckoutPaymentStatus expectedStatus,
            Update update) {
        Query paymentInExpectedStatus = Query.query(Criteria.where(DocumentFieldConstants.ID).is(checkoutPaymentId)
                .and(DocumentFieldConstants.STATUS).is(expectedStatus));
        return Optional.ofNullable(mongoTemplate.findAndModify(paymentInExpectedStatus, update,
                FindAndModifyOptions.options().returnNew(true), CheckoutPayment.class));
    }

    private static Update statusUpdate(CheckoutPaymentStatus newStatus, Instant updatedAt) {
        return new Update()
                .set(DocumentFieldConstants.STATUS, newStatus)
                .set(DocumentFieldConstants.UPDATED_AT, updatedAt)
                .inc(DocumentFieldConstants.VERSION, 1);
    }
}
