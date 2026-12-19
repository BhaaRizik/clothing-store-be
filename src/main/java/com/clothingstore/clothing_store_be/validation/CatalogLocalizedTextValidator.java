package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.config.CatalogContentProperties;
import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@RequiredArgsConstructor
public class CatalogLocalizedTextValidator implements ConstraintValidator<CatalogLocalizedText, Map<String, String>> {

    private final I18nProperties i18nProperties;
    private final CatalogContentProperties catalogContentProperties;
    private CatalogLocalizedTextKind kind;

    @Override
    public void initialize(CatalogLocalizedText constraintAnnotation) {
        kind = constraintAnnotation.kind();
    }

    @Override
    public boolean isValid(Map<String, String> value, ConstraintValidatorContext context) {
        List<String> violationMessages = Optional.ofNullable(value)
                .map(this::findViolationMessages)
                .orElseGet(List::of);
        if (!violationMessages.isEmpty()) {
            context.disableDefaultConstraintViolation();
            violationMessages.forEach(message -> context.buildConstraintViolationWithTemplate(message)
                    .addConstraintViolation());
        }
        return violationMessages.isEmpty();
    }

    private List<String> findViolationMessages(Map<String, String> localizedText) {
        List<String> supportedLanguages = i18nProperties.supportedLanguages().stream()
                .map(Locale::getLanguage)
                .distinct()
                .toList();
        String supportedLanguageList = String.join(ValidationConstants.LANGUAGE_SEPARATOR, supportedLanguages);
        int maxLength = findMaxLength();
        List<String> violationMessages = new ArrayList<>();
        boolean hasUnsupportedLanguage = localizedText.keySet().stream()
                .anyMatch(language -> !supportedLanguages.contains(language));
        if (hasUnsupportedLanguage) {
            violationMessages.add(ValidationConstants.LOCALIZED_TEXT_UNSUPPORTED_LANGUAGES_FORMAT
                    .formatted(supportedLanguageList));
        }
        boolean missingRequiredLanguage = kind.isRequiredInEveryLanguage() && supportedLanguages.stream()
                .map(localizedText::get)
                .anyMatch(text -> Objects.isNull(text) || text.isBlank());
        if (missingRequiredLanguage) {
            violationMessages.add(ValidationConstants.LOCALIZED_TEXT_MISSING_LANGUAGES_FORMAT
                    .formatted(supportedLanguageList));
        } else if (localizedText.values().stream().anyMatch(Objects::isNull)) {
            violationMessages.add(ValidationConstants.LOCALIZED_TEXT_NULL_VALUE_MESSAGE);
        }
        boolean tooLong = localizedText.values().stream()
                .filter(Objects::nonNull)
                .anyMatch(text -> text.length() > maxLength);
        if (tooLong) {
            violationMessages.add(ValidationConstants.LOCALIZED_TEXT_LENGTH_FORMAT.formatted(maxLength));
        }
        return violationMessages;
    }

    private int findMaxLength() {
        return switch (kind) {
            case NAME, COLOR_NAME -> catalogContentProperties.maxNameLength();
            case DESCRIPTION -> catalogContentProperties.maxDescriptionLength();
            case IMAGE_ALT -> catalogContentProperties.maxImageAltLength();
        };
    }
}
