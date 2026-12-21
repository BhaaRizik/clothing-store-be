package com.clothingstore.clothing_store_be.mapper.common;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Named;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

@Mapper(componentModel = "spring")
public interface LocalizedTextMapper {

    default String toLocalizedText(Map<String, String> localizedText, @Context Locale locale,
            @Context I18nProperties i18nProperties) {
        Map<String, String> translations = Optional.ofNullable(localizedText).orElseGet(Map::of);
        Predicate<String> hasText = text -> Objects.nonNull(text) && !text.isBlank();
        Stream<String> preferredLanguages = Stream.of(Optional.ofNullable(locale), Optional.ofNullable(i18nProperties)
                        .map(I18nProperties::fallbackLanguage))
                .flatMap(Optional::stream)
                .map(Locale::getLanguage);
        return preferredLanguages
                .map(translations::get)
                .filter(hasText)
                .findFirst()
                .or(() -> translations.values().stream().filter(hasText).findFirst())
                .orElse(null);
    }

    @Named("toLocalizedTextOrEmpty")
    default Map<String, String> toLocalizedTextOrEmpty(Map<String, String> localizedText) {
        return Optional.ofNullable(localizedText).orElseGet(Map::of);
    }
}
