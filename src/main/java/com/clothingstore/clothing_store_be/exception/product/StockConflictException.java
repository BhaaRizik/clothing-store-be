package com.clothingstore.clothing_store_be.exception.product;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.exception.common.ConflictException;
import com.clothingstore.clothing_store_be.exception.common.ErrorCode;

import java.util.Map;

public class StockConflictException extends ConflictException {

    public StockConflictException(int currentStockQuantity) {
        super(ErrorCode.STOCK_CONFLICT, ErrorMessages.STOCK_CONFLICT_DETAIL,
                Map.of(ErrorMessages.CURRENT_STOCK_QUANTITY_PROPERTY, currentStockQuantity));
    }
}
