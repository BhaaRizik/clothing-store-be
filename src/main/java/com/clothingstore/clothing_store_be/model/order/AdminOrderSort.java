package com.clothingstore.clothing_store_be.model.order;

import com.clothingstore.clothing_store_be.constants.DocumentFieldConstants;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;

@Getter
@RequiredArgsConstructor
public enum AdminOrderSort {
    NEWEST(DocumentFieldConstants.CREATED_AT, Sort.Direction.DESC),
    OLDEST(DocumentFieldConstants.CREATED_AT, Sort.Direction.ASC),
    TOTAL_DESC(DocumentFieldConstants.TOTAL, Sort.Direction.DESC),
    TOTAL_ASC(DocumentFieldConstants.TOTAL, Sort.Direction.ASC);

    private final String property;
    private final Sort.Direction direction;
}
