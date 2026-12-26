package com.clothingstore.clothing_store_be.validation;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CatalogLocalizedTextKind {
    NAME(true),
    DESCRIPTION(false),
    IMAGE_ALT(false),
    COLOR_NAME(true);

    private final boolean requiredInEveryLanguage;
}
