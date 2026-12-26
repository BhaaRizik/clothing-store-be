package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.dto.product.AdminProductCreateRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Optional;

public class SalePriceBelowBasePriceOnCreateValidator
        implements ConstraintValidator<SalePriceBelowBasePrice, AdminProductCreateRequest> {

    @Override
    public boolean isValid(AdminProductCreateRequest value, ConstraintValidatorContext context) {
        return Optional.ofNullable(value)
                .map(request -> SalePriceComparison.isSalePriceBelowBasePrice(request.basePrice(),
                        request.salePrice(), context))
                .orElse(true);
    }
}
