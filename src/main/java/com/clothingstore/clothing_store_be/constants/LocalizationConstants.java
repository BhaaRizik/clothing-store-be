package com.clothingstore.clothing_store_be.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class LocalizationConstants {

    public static final String LOCALIZED_PROPERTY_FORMAT = "%s.%s";
    public static final String LOCALE_CHANGE_UNSUPPORTED_MESSAGE =
            "The response language is resolved from the Accept-Language header and cannot be changed";
    public static final String ACCEPT_LANGUAGE_DESCRIPTION = "Preferred response languages, for example he, ar or "
            + "\"ar;q=0.9,en;q=0.8\". Supported: he, en, ar; anything else, or no header, falls back to en. "
            + "Successful responses return the resolved language in Content-Language; every response varies by "
            + "Accept-Language.";
    public static final String ACCEPT_LANGUAGE_EXAMPLE = "he";
}
