package com.clothingstore.clothing_store_be.exception.category;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.exception.common.ConflictException;
import com.clothingstore.clothing_store_be.exception.common.ErrorCode;

public class CategorySlugExistsException extends ConflictException {

    public CategorySlugExistsException() {
        super(ErrorCode.CATEGORY_SLUG_EXISTS, ErrorMessages.CATEGORY_SLUG_EXISTS_DETAIL);
    }
}
