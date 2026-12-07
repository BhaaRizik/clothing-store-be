package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import com.clothingstore.clothing_store_be.dto.checkout.StartCheckoutPaymentRequest;
import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Optional;

public class AddressRequiredForDeliveryValidator
        implements ConstraintValidator<AddressRequiredForDelivery, StartCheckoutPaymentRequest> {

    @Override
    public boolean isValid(StartCheckoutPaymentRequest request, ConstraintValidatorContext context) {
        boolean deliveryWithoutAddress = Optional.ofNullable(request)
                .filter(checkoutRequest -> FulfillmentMethod.DELIVERY.name().equals(checkoutRequest.fulfillmentMethod()))
                .filter(checkoutRequest -> checkoutRequest.address() == null)
                .isPresent();
        if (deliveryWithoutAddress) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(ValidationConstants.ADDRESS_REQUIRED_MESSAGE)
                    .addPropertyNode(ValidationConstants.ADDRESS_FIELD)
                    .addConstraintViolation();
        }
        return !deliveryWithoutAddress;
    }
}
