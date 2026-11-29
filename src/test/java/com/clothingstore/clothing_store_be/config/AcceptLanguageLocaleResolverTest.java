package com.clothingstore.clothing_store_be.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AcceptLanguageLocaleResolverTest {

    private static final Locale HEBREW = Locale.of("he");
    private static final Locale ARABIC = Locale.of("ar");

    private final AcceptLanguageLocaleResolver localeResolver = new AcceptLanguageLocaleResolver(
            new I18nProperties(List.of(HEBREW, Locale.ENGLISH, ARABIC), Locale.ENGLISH));

    private static MockHttpServletRequest requestWithServerDefaultArabic() {
        return new MockHttpServletRequest() {
            @Override
            public Locale getLocale() {
                return Locale.of("ar", "SA");
            }

            @Override
            public Enumeration<Locale> getLocales() {
                return Collections.enumeration(List.of(Locale.of("ar", "SA")));
            }
        };
    }

    private Locale resolve(String acceptLanguage) {
        MockHttpServletRequest request = requestWithServerDefaultArabic();
        request.addHeader(HttpHeaders.ACCEPT_LANGUAGE, acceptLanguage);
        return localeResolver.resolveLocale(request);
    }

    @ParameterizedTest(name = "Accept-Language: \"{0}\" -> {1}")
    @CsvSource(delimiter = '|', value = {
            "he | he",
            "HE | he",
            "Ar-sa | ar",
            "en | en",
            "fr | en",
            "he-IL | he",
            "he-IL,ar;q=0.9 | he",
            "ar;q=0.5,he;q=0.9 | he",
            "fr,ar;q=0.9,en;q=0.8 | ar",
            "en;q=0.1,fr;q=0.9,he;q=0.5 | he",
            "he;q=0,ar | ar",
            "he;q=0 | en",
            "* | en",
            "*;q=0.5,,, | en",
            "de-DE,de;q=0.9 | en"})
    void resolvesFromTheHeaderOnly(String acceptLanguage, String expectedLanguage) {
        assertThat(resolve(acceptLanguage)).isEqualTo(Locale.of(expectedLanguage));
    }

    @ParameterizedTest(name = "Accept-Language: \"{0}\"")
    @ValueSource(strings = {"", " ", ";;;", "q=abc", "he;q=abc", "he;q=2", "!!!,???", "12345", "-he", "he-", "en_US",
            "x-klingon-0123456789abcdef"})
    void blankOrMalformedHeaderResolvesToTheFallbackLanguage(String acceptLanguage) {
        assertThat(resolve(acceptLanguage)).isEqualTo(Locale.ENGLISH);
    }

    @Test
    void missingHeaderResolvesToTheFallbackLanguageEvenWhenTheServerDefaultIsSupported() {
        assertThat(localeResolver.resolveLocale(requestWithServerDefaultArabic())).isEqualTo(Locale.ENGLISH);
    }

    @Test
    void localeCannotBeChangedBecauseResolutionIsStateless() {
        assertThatThrownBy(() -> localeResolver.setLocale(new MockHttpServletRequest(), new MockHttpServletResponse(),
                HEBREW)).isInstanceOf(UnsupportedOperationException.class);
    }
}
