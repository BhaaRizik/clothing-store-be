package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.config.CatalogFilterProperties;
import com.clothingstore.clothing_store_be.config.CatalogSearchProperties;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductFilterValidatorsTest {

    private final ConfiguredSearchQueryValidator searchQueryValidator =
            new ConfiguredSearchQueryValidator(new CatalogSearchProperties(5));
    private final CatalogFilterProperties filterProperties = new CatalogFilterProperties(3, List.of("S", "M"));
    private final ProductSizeSelectionValidator sizeSelectionValidator =
            new ProductSizeSelectionValidator(filterProperties);
    private final ProductColorSelectionValidator colorSelectionValidator =
            new ProductColorSelectionValidator(filterProperties);

    private ConstraintValidatorContext context;

    @BeforeEach
    void createContext() {
        context = mock(ConstraintValidatorContext.class);
        when(context.buildConstraintViolationWithTemplate(anyString())).thenReturn(mock(ConstraintViolationBuilder.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "abcde", "  abcde  ", ".*(", "שלום"})
    void searchQueryWithinConfiguredLengthAfterTrimmingIsValid(String q) {
        assertThat(searchQueryValidator.isValid(q, context)).isTrue();
        verify(context, never()).buildConstraintViolationWithTemplate(anyString());
    }

    @Test
    void missingSearchQueryIsValid() {
        assertThat(searchQueryValidator.isValid(null, context)).isTrue();
    }

    @Test
    void searchQueryLongerThanConfiguredMaximumNamesTheLimit() {
        assertThat(searchQueryValidator.isValid("abcdef", context)).isFalse();
        verify(context).buildConstraintViolationWithTemplate("must be at most 5 characters");
    }

    @Test
    void sizeSelectionAcceptsUpToConfiguredCountOfNonBlankShortSizes() {
        assertThat(sizeSelectionValidator.isValid(null, context)).isTrue();
        assertThat(sizeSelectionValidator.isValid(List.of(), context)).isTrue();
        assertThat(sizeSelectionValidator.isValid(List.of("M", "42", "a".repeat(20)), context)).isTrue();
    }

    @Test
    void sizeSelectionRejectsBlankTooLongNullOrTooManySizes() {
        assertThat(sizeSelectionValidator.isValid(List.of(" "), context)).isFalse();
        assertThat(sizeSelectionValidator.isValid(List.of("a".repeat(21)), context)).isFalse();
        assertThat(sizeSelectionValidator.isValid(Arrays.asList("M", null), context)).isFalse();
        assertThat(sizeSelectionValidator.isValid(List.of("S", "M", "L", "XL"), context)).isFalse();
        verify(context, times(4)).buildConstraintViolationWithTemplate(
                "must list at most 3 non-blank sizes of at most 20 characters each");
    }

    @Test
    void colorSelectionAcceptsKebabCaseCodesUpToConfiguredCount() {
        assertThat(colorSelectionValidator.isValid(null, context)).isTrue();
        assertThat(colorSelectionValidator.isValid(List.of("navy", "light-blue", "a".repeat(50)), context)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Navy", "navy_blue", "-navy", "navy-", "light--blue", " navy", "", "{$ne:1}"})
    void colorSelectionRejectsMalformedCodes(String colorCode) {
        assertThat(colorSelectionValidator.isValid(List.of(colorCode), context)).isFalse();
        verify(context).buildConstraintViolationWithTemplate(
                "must list at most 3 lowercase kebab-case color codes of at most 50 characters each");
    }

    @Test
    void colorSelectionRejectsTooLongOrTooManyCodes() {
        assertThat(colorSelectionValidator.isValid(List.of("a".repeat(51)), context)).isFalse();
        List<String> tooManyColors = IntStream.rangeClosed(1, 4).mapToObj(index -> "c" + index).toList();
        assertThat(colorSelectionValidator.isValid(tooManyColors, context)).isFalse();
    }
}
