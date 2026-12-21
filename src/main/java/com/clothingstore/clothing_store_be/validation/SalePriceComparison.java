package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import jakarta.validation.ConstraintValidatorContext;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Optional;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class SalePriceComparison {

    static boolean isSalePriceBelowBasePrice(BigDecimal basePrice, BigDecimal salePrice,
            ConstraintValidatorContext context) {
        boolean belowBasePrice = Optional.ofNullable(salePrice)
                .flatMap(sale -> Optional.ofNullable(basePrice).map(base -> sale.compareTo(base) < 0))
                .orElse(true);
        if (!belowBasePrice) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(ValidationConstants.SALE_PRICE_MESSAGE)
                    .addPropertyNode(ValidationConstants.SALE_PRICE_FIELD)
                    .addConstraintViolation();
        }
        return belowBasePrice;
    }
}
