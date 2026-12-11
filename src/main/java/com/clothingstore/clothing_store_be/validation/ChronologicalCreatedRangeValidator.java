package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.constants.AdminOrderConstants;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import jakarta.validation.ConstraintDeclarationException;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.constraintvalidation.SupportedValidationTarget;
import jakarta.validation.constraintvalidation.ValidationTarget;
import org.hibernate.validator.constraintvalidation.HibernateCrossParameterConstraintValidatorContext;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@SupportedValidationTarget(ValidationTarget.PARAMETERS)
public class ChronologicalCreatedRangeValidator implements ConstraintValidator<ChronologicalCreatedRange, Object[]> {

    @Override
    public boolean isValid(Object[] parameters, ConstraintValidatorContext context) {
        List<String> parameterNames = context.unwrap(HibernateCrossParameterConstraintValidatorContext.class)
                .getMethodParameterNames();
        int createdFromIndex = parameterNames.indexOf(AdminOrderConstants.CREATED_FROM_PARAMETER);
        int createdToIndex = parameterNames.indexOf(AdminOrderConstants.CREATED_TO_PARAMETER);
        if (createdFromIndex < 0 || createdToIndex < 0) {
            throw new ConstraintDeclarationException(ValidationConstants.CREATED_RANGE_PARAMETERS_MISSING_MESSAGE);
        }
        Optional<Instant> createdFrom = Optional.ofNullable(parameters[createdFromIndex])
                .filter(Instant.class::isInstance)
                .map(Instant.class::cast);
        Optional<Instant> createdTo = Optional.ofNullable(parameters[createdToIndex])
                .filter(Instant.class::isInstance)
                .map(Instant.class::cast);
        boolean chronological = createdFrom
                .flatMap(from -> createdTo.map(from::isBefore))
                .orElse(true);
        if (!chronological) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addParameterNode(createdFromIndex)
                    .addConstraintViolation();
        }
        return chronological;
    }
}
