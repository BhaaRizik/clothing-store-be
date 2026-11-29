package com.clothingstore.clothing_store_be.config;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Locale;

@Validated
@ConfigurationProperties("app.i18n")
public record I18nProperties(
        @NotEmpty List<@NotNull Locale> supportedLanguages,
        @NotNull Locale fallbackLanguage) {
}
