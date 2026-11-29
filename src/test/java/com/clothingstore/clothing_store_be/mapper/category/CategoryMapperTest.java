package com.clothingstore.clothing_store_be.mapper.category;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.dto.category.CategoryReferenceResponse;
import com.clothingstore.clothing_store_be.dto.category.CategoryResponse;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapperImpl;
import com.clothingstore.clothing_store_be.model.category.Category;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryMapperTest {

    private static final Locale HEBREW = Locale.of("he");
    private static final Locale ARABIC = Locale.of("ar");
    private static final I18nProperties I18N = new I18nProperties(List.of(HEBREW, Locale.ENGLISH, ARABIC),
            Locale.ENGLISH);

    private final CategoryMapper categoryMapper = new CategoryMapperImpl(new LocalizedTextMapperImpl());

    private final Category men = new Category("c1", "men", Map.of("en", "Men", "he", "גברים", "ar", "رجال"),
            Map.of("en", "Clothing for men.", "he", "בגדים לגברים."), "parent-1", "/images/men.svg",
            3, true, Instant.EPOCH, Instant.EPOCH);

    @Test
    void mapsCategoryToPublicResponseWithoutInternalFields() {
        assertThat(categoryMapper.toCategoryResponse(men, Locale.ENGLISH, I18N))
                .isEqualTo(new CategoryResponse("c1", "men", "Men", "Clothing for men.", "/images/men.svg", 3));
    }

    @Test
    void mapsLocalizedFieldsInTheRequestedLanguage() {
        assertThat(categoryMapper.toCategoryResponse(men, HEBREW, I18N))
                .isEqualTo(new CategoryResponse("c1", "men", "גברים", "בגדים לגברים.", "/images/men.svg", 3));
    }

    @Test
    void missingTranslationFallsBackToEnglishPerField() {
        assertThat(categoryMapper.toCategoryResponse(men, ARABIC, I18N))
                .isEqualTo(new CategoryResponse("c1", "men", "رجال", "Clothing for men.", "/images/men.svg", 3));
    }

    @Test
    void mapsCategoryListInOrder() {
        Category kids = new Category("c2", "kids", Map.of("en", "Kids"), null, null, null, 4, true, Instant.EPOCH,
                Instant.EPOCH);

        assertThat(categoryMapper.toCategoryResponses(List.of(men, kids), Locale.ENGLISH, I18N))
                .extracting(CategoryResponse::slug).containsExactly("men", "kids");
    }

    @Test
    void mapsCategoryReferenceToSlugAndName() {
        assertThat(categoryMapper.toCategoryReferenceResponse(men, HEBREW, I18N))
                .isEqualTo(new CategoryReferenceResponse("men", "גברים"));
    }

    @Test
    void nullCategoryMapsToNull() {
        assertThat(categoryMapper.toCategoryResponse(null, Locale.ENGLISH, I18N)).isNull();
        assertThat(categoryMapper.toCategoryReferenceResponse(null, Locale.ENGLISH, I18N)).isNull();
    }
}
