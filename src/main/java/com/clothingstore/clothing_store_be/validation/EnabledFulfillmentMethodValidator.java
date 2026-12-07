package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.config.CheckoutProperties;
import com.clothingstore.clothing_store_be.config.FulfillmentMethodProperties;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class EnabledFulfillmentMethodValidator implements ConstraintValidator<EnabledFulfillmentMethod, String> {

    private final CheckoutProperties checkoutProperties;

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        List<FulfillmentMethod> enabledMethods = Arrays.stream(FulfillmentMethod.values())
                .filter(method -> Optional.ofNullable(checkoutProperties.fulfillment().get(method))
                        .filter(FulfillmentMethodProperties::enabled)
                        .isPresent())
                .toList();
        boolean enabled = enabledMethods.stream().anyMatch(method -> method.name().equals(value));
        if (!enabled) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(ValidationConstants.FULFILLMENT_METHOD_MESSAGE_FORMAT.formatted(
                            enabledMethods.stream().map(FulfillmentMethod::name)
                                    .collect(Collectors.joining(ValidationConstants.FULFILLMENT_METHOD_SEPARATOR))))
                    .addConstraintViolation();
        }
        return enabled;
    }
}
