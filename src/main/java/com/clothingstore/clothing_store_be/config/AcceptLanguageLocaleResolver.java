package com.clothingstore.clothing_store_be.config;

import com.clothingstore.clothing_store_be.constants.LocalizationConstants;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.web.servlet.LocaleResolver;

import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;

@RequiredArgsConstructor
public class AcceptLanguageLocaleResolver implements LocaleResolver {

    private final I18nProperties i18nProperties;

    @Override
    public Locale resolveLocale(HttpServletRequest request) {
        return Optional.ofNullable(request.getHeader(HttpHeaders.ACCEPT_LANGUAGE))
                .filter(Predicate.not(String::isBlank))
                .flatMap(this::findBestSupportedLanguage)
                .orElseGet(i18nProperties::fallbackLanguage);
    }

    @Override
    public void setLocale(HttpServletRequest request, HttpServletResponse response, Locale locale) {
        throw new UnsupportedOperationException(LocalizationConstants.LOCALE_CHANGE_UNSUPPORTED_MESSAGE);
    }

    private Optional<Locale> findBestSupportedLanguage(String acceptLanguage) {
        try {
            return Optional.ofNullable(Locale.lookup(Locale.LanguageRange.parse(acceptLanguage),
                    i18nProperties.supportedLanguages()));
        } catch (IllegalArgumentException malformedAcceptLanguage) {
            return Optional.empty();
        }
    }
}
