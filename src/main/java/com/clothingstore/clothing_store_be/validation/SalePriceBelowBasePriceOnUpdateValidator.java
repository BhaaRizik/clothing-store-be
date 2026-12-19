package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.dto.product.AdminProductUpdateRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Optional;

public class SalePriceBelowBasePriceOnUpdateValidator
        implements ConstraintValidator<SalePriceBelowBasePrice, AdminProductUpdateRequest> {

    @Override
    public boolean isValid(AdminProductUpdateRequest value, ConstraintValidatorContext context) {
        return Optional.ofNullable(value)
                .map(request -> SalePriceComparison.isSalePriceBelowBasePrice(request.basePrice(),
                        request.salePrice(), context))
                .orElse(true);
    }
}
