package com.clothingstore.clothing_store_be.mapper.common;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class LocalizedTextMapperTest {

    private static final Locale HEBREW = Locale.of("he");
    private static final Locale ARABIC = Locale.of("ar");
    private static final I18nProperties I18N = new I18nProperties(List.of(HEBREW, Locale.ENGLISH, ARABIC),
            Locale.ENGLISH);

    private final LocalizedTextMapper localizedTextMapper = new LocalizedTextMapperImpl();

    @Test
    void returnsTheRequestedLanguageWhenPresent() {
        Map<String, String> name = Map.of("en", "Light blue", "he", "תכלת", "ar", "أزرق فاتح");

        assertThat(localizedTextMapper.toLocalizedText(name, HEBREW, I18N)).isEqualTo("תכלת");
        assertThat(localizedTextMapper.toLocalizedText(name, ARABIC, I18N)).isEqualTo("أزرق فاتح");
        assertThat(localizedTextMapper.toLocalizedText(name, Locale.ENGLISH, I18N)).isEqualTo("Light blue");
    }

    @Test
    void missingRequestedLanguageFallsBackToEnglish() {
        assertThat(localizedTextMapper.toLocalizedText(Map.of("en", "Men", "ar", "رجال"), HEBREW, I18N))
                .isEqualTo("Men");
    }

    @Test
    void blankRequestedTranslationIsTreatedAsMissing() {
        Map<String, String> name = new HashMap<>();
        name.put("en", "Men");
        name.put("he", " ");
        name.put("ar", null);

        assertThat(localizedTextMapper.toLocalizedText(name, HEBREW, I18N)).isEqualTo("Men");
        assertThat(localizedTextMapper.toLocalizedText(name, ARABIC, I18N)).isEqualTo("Men");
    }

    @Test
    void missingRequestedAndEnglishFallsBackToAnyAvailableValue() {
        Map<String, String> name = new LinkedHashMap<>();
        name.put("fr", "Hommes");
        name.put("ar", "رجال");

        assertThat(localizedTextMapper.toLocalizedText(name, HEBREW, I18N)).isEqualTo("Hommes");
    }

    @Test
    void nullOrEmptyTextMapsToNull() {
        assertThat(localizedTextMapper.toLocalizedText(null, HEBREW, I18N)).isNull();
        assertThat(localizedTextMapper.toLocalizedText(Map.of(), HEBREW, I18N)).isNull();
        assertThat(localizedTextMapper.toLocalizedText(Map.of("he", "  "), HEBREW, I18N)).isNull();
    }

    @Test
    void missingLocaleUsesTheFallbackLanguage() {
        assertThat(localizedTextMapper.toLocalizedText(Map.of("en", "Men", "he", "גברים"), null, I18N)).isEqualTo("Men");
    }
}
