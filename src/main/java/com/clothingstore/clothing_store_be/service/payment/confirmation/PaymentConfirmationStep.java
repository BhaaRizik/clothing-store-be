package com.clothingstore.clothing_store_be.service.payment.confirmation;

import com.clothingstore.clothing_store_be.model.payment.ConfirmationStepResult;
import com.clothingstore.clothing_store_be.model.payment.PaymentConfirmation;

public interface PaymentConfirmationStep {

    ConfirmationStepResult execute(PaymentConfirmation confirmation);

    default void compensate(PaymentConfirmation confirmation) {
    }
}
