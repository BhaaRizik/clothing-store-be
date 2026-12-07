package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.config.CheckoutProperties;
import com.clothingstore.clothing_store_be.config.FulfillmentMethodProperties;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class AtLeastOneFulfillmentMethodEnabledValidator
        implements ConstraintValidator<AtLeastOneFulfillmentMethodEnabled, CheckoutProperties> {

    @Override
    public boolean isValid(CheckoutProperties checkoutProperties, ConstraintValidatorContext context) {
        boolean anyMethodEnabled = Optional.ofNullable(checkoutProperties)
                .map(CheckoutProperties::fulfillment)
                .map(Map::values)
                .stream()
                .flatMap(methods -> methods.stream().filter(Objects::nonNull))
                .anyMatch(FulfillmentMethodProperties::enabled);
        if (!anyMethodEnabled) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(ValidationConstants.FULFILLMENT_METHOD_ENABLED_MESSAGE)
                    .addPropertyNode(ValidationConstants.FULFILLMENT_PROPERTY)
                    .addConstraintViolation();
        }
        return anyMethodEnabled;
    }
}
