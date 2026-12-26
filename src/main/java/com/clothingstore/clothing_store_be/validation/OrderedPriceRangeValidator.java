package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.constants.ProductFilterConstants;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import jakarta.validation.ConstraintDeclarationException;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.constraintvalidation.SupportedValidationTarget;
import jakarta.validation.constraintvalidation.ValidationTarget;
import org.hibernate.validator.constraintvalidation.HibernateCrossParameterConstraintValidatorContext;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@SupportedValidationTarget(ValidationTarget.PARAMETERS)
public class OrderedPriceRangeValidator implements ConstraintValidator<OrderedPriceRange, Object[]> {

    @Override
    public boolean isValid(Object[] parameters, ConstraintValidatorContext context) {
        List<String> parameterNames = context.unwrap(HibernateCrossParameterConstraintValidatorContext.class)
                .getMethodParameterNames();
        int minPriceIndex = parameterNames.indexOf(ProductFilterConstants.MIN_PRICE_PARAMETER);
        int maxPriceIndex = parameterNames.indexOf(ProductFilterConstants.MAX_PRICE_PARAMETER);
        if (minPriceIndex < 0 || maxPriceIndex < 0) {
            throw new ConstraintDeclarationException(ValidationConstants.PRICE_RANGE_PARAMETERS_MISSING_MESSAGE);
        }
        Optional<BigDecimal> minPrice = Optional.ofNullable(parameters[minPriceIndex])
                .filter(BigDecimal.class::isInstance)
                .map(BigDecimal.class::cast);
        Optional<BigDecimal> maxPrice = Optional.ofNullable(parameters[maxPriceIndex])
                .filter(BigDecimal.class::isInstance)
                .map(BigDecimal.class::cast);
        boolean ordered = minPrice
                .flatMap(minimum -> maxPrice.map(maximum -> minimum.compareTo(maximum) <= 0))
                .orElse(true);
        if (!ordered) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addParameterNode(minPriceIndex)
                    .addConstraintViolation();
        }
        return ordered;
    }
}
