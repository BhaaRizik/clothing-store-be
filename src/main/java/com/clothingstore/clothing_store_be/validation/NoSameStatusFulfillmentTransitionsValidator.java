package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.config.OrderFulfillmentTransitionProperties;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public class NoSameStatusFulfillmentTransitionsValidator
        implements ConstraintValidator<NoSameStatusFulfillmentTransitions, OrderFulfillmentTransitionProperties> {

    @Override
    public boolean isValid(OrderFulfillmentTransitionProperties properties, ConstraintValidatorContext context) {
        List<String> selfTransitions = Optional.ofNullable(properties)
                .map(OrderFulfillmentTransitionProperties::fulfillmentTransitions)
                .orElseGet(Map::of)
                .entrySet().stream()
                .flatMap(methodTransitions -> Optional.ofNullable(methodTransitions.getValue())
                        .orElseGet(Map::of)
                        .entrySet().stream()
                        .filter(statusTransitions -> Optional.ofNullable(statusTransitions.getValue())
                                .orElseGet(List::of)
                                .contains(statusTransitions.getKey()))
                        .map(statusTransitions -> ValidationConstants.SAME_STATUS_TRANSITION_MESSAGE_FORMAT
                                .formatted(methodTransitions.getKey(), statusTransitions.getKey())))
                .toList();
        if (!selfTransitions.isEmpty()) {
            context.disableDefaultConstraintViolation();
            selfTransitions.forEach(message -> context.buildConstraintViolationWithTemplate(message)
                    .addPropertyNode(ValidationConstants.FULFILLMENT_TRANSITIONS_PROPERTY)
                    .addConstraintViolation());
        }
        return selfTransitions.isEmpty();
    }
}
