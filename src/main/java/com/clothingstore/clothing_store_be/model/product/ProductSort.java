package com.clothingstore.clothing_store_be.model.product;

import com.clothingstore.clothing_store_be.constants.ProductSortConstants;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;

@Getter
@RequiredArgsConstructor
public enum ProductSort {
    NEWEST(ProductSortConstants.CREATED_AT_PROPERTY, Sort.Direction.DESC, false),
    NAME(ProductSortConstants.NAME_PROPERTY, Sort.Direction.ASC, true),
    PRICE_ASC(ProductSortConstants.EFFECTIVE_PRICE_PROPERTY, Sort.Direction.ASC, false),
    PRICE_DESC(ProductSortConstants.EFFECTIVE_PRICE_PROPERTY, Sort.Direction.DESC, false);

    private final String property;
    private final Sort.Direction direction;
    private final boolean localized;
}
