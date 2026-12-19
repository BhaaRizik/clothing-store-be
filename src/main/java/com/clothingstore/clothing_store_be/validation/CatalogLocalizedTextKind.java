package com.clothingstore.clothing_store_be.validation;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CatalogLocalizedTextKind {
    NAME(true),
    DESCRIPTION(false);

    private final boolean requiredInEveryLanguage;
}
