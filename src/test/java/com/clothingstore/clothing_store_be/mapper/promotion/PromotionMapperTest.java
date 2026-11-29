package com.clothingstore.clothing_store_be.mapper.promotion;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.dto.promotion.PromotionResponse;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapperImpl;
import com.clothingstore.clothing_store_be.model.promotion.Promotion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PromotionMapperTest {

    private static final Locale HEBREW = Locale.of("he");
    private static final I18nProperties I18N = new I18nProperties(List.of(HEBREW, Locale.ENGLISH, Locale.of("ar")),
            Locale.ENGLISH);

    private final PromotionMapper promotionMapper = new PromotionMapperImpl(new LocalizedTextMapperImpl());

    private static Map<String, String> english(String text) {
        Map<String, String> localizedText = new HashMap<>();
        localizedText.put("en", text);
        return localizedText;
    }

    private static Promotion promotionWithCallToAction(String ctaLabel, String ctaUrl) {
        return new Promotion("p1", english("New season"), english("Fresh styles"), "/images/promotions/new-season.svg",
                english("Coats"), english(ctaLabel), ctaUrl, 1, true, null, null, Instant.EPOCH, Instant.EPOCH);
    }

    @Test
    void mapsAllFieldsAndKeepsInternalPathCallToAction() {
        PromotionResponse response = promotionMapper.toPromotionResponse(
                promotionWithCallToAction("Shop women", "/categories/women"), Locale.ENGLISH, I18N);

        assertThat(response).isEqualTo(new PromotionResponse("p1", "New season", "Fresh styles",
                "/images/promotions/new-season.svg", "Coats", "Shop women", "/categories/women"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://evil.example/path", "http://shop.example/categories", "//evil.com",
            "/\\evil", "javascript:alert(1)", "categories/women", " /categories/women", "", "/\t/evil.com", "/\n/evil.com", "/categories women"})
    void dropsCallToActionWhenUrlIsNotAnInternalPath(String ctaUrl) {
        PromotionResponse response = promotionMapper.toPromotionResponse(
                promotionWithCallToAction("Shop now", ctaUrl), Locale.ENGLISH, I18N);

        assertThat(response.ctaLabel()).isNull();
        assertThat(response.ctaUrl()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/products?featured=true&sort=newest", "/categories/women#top", "/products/men-shirt"})
    void keepsCallToActionForInternalPathsWithQueryOrFragment(String ctaUrl) {
        PromotionResponse response = promotionMapper.toPromotionResponse(
                promotionWithCallToAction("Shop now", ctaUrl), Locale.ENGLISH, I18N);

        assertThat(response.ctaLabel()).isEqualTo("Shop now");
        assertThat(response.ctaUrl()).isEqualTo(ctaUrl);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/categories/women ", "/\u0000evil", "/categories\r\nSet-Cookie:x=1", "/\u007f",
            "data:text/html,<script>alert(1)</script>", "JAVASCRIPT:alert(1)", "\\evil.com", "/\\/evil.com"})
    void dropsCallToActionForControlCharactersAndNonPathSchemes(String ctaUrl) {
        PromotionResponse response = promotionMapper.toPromotionResponse(
                promotionWithCallToAction("Shop now", ctaUrl), Locale.ENGLISH, I18N);

        assertThat(response.ctaLabel()).isNull();
        assertThat(response.ctaUrl()).isNull();
    }

    @Test
    void dropsCallToActionWhenBothLabelAndUrlAreMissing() {
        PromotionResponse response = promotionMapper.toPromotionResponse(promotionWithCallToAction(null, null), Locale.ENGLISH, I18N);

        assertThat(response.ctaLabel()).isNull();
        assertThat(response.ctaUrl()).isNull();
        assertThat(response.title()).isEqualTo("New season");
        assertThat(response.imageAlt()).isEqualTo("Coats");
    }

    @Test
    void dropsCallToActionWhenUrlIsNull() {
        PromotionResponse response = promotionMapper.toPromotionResponse(promotionWithCallToAction("Shop now", null), Locale.ENGLISH, I18N);

        assertThat(response.ctaLabel()).isNull();
        assertThat(response.ctaUrl()).isNull();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void dropsCallToActionWhenLabelIsBlank(String ctaLabel) {
        PromotionResponse response = promotionMapper.toPromotionResponse(
                promotionWithCallToAction(ctaLabel, "/categories/women"), Locale.ENGLISH, I18N);

        assertThat(response.ctaLabel()).isNull();
        assertThat(response.ctaUrl()).isNull();
    }

    @Test
    void mapsLocalizedTextInTheRequestedLanguageWithPerFieldEnglishFallback() {
        Promotion promotion = new Promotion("p3", Map.of("en", "New season", "he", "חדשים לעונה"),
                Map.of("en", "Fresh styles"), "/images/promotions/new-season.svg",
                Map.of("en", "Coats", "he", "מעילים"), Map.of("en", "Shop women", "he", "לקולקציית הנשים"),
                "/categories/women", 1, true, null, null, Instant.EPOCH, Instant.EPOCH);

        assertThat(promotionMapper.toPromotionResponse(promotion, HEBREW, I18N)).isEqualTo(new PromotionResponse("p3",
                "חדשים לעונה", "Fresh styles", "/images/promotions/new-season.svg", "מעילים", "לקולקציית הנשים",
                "/categories/women"));
    }

    @Test
    void callToActionIsKeptWhenOnlyTheEnglishLabelExists() {
        PromotionResponse response = promotionMapper.toPromotionResponse(
                promotionWithCallToAction("Shop women", "/categories/women"), HEBREW, I18N);

        assertThat(response.ctaLabel()).isEqualTo("Shop women");
        assertThat(response.ctaUrl()).isEqualTo("/categories/women");
    }

    @Test
    void nullSubtitlePassesThrough() {
        Promotion promotion = new Promotion("p2", english("Accessories edit"), null,
                "/images/promotions/accessories-edit.svg", english("Scarf"), null, null, 2, true, null, null,
                Instant.EPOCH, Instant.EPOCH);

        PromotionResponse response = promotionMapper.toPromotionResponse(promotion, Locale.ENGLISH, I18N);

        assertThat(response.subtitle()).isNull();
        assertThat(response.title()).isEqualTo("Accessories edit");
    }

    @Test
    void mapsListsInOrderAndNullListToEmpty() {
        List<PromotionResponse> responses = promotionMapper.toPromotionResponses(List.of(
                promotionWithCallToAction("A", "/a"), promotionWithCallToAction("B", "/b")), Locale.ENGLISH, I18N);

        assertThat(responses).extracting(PromotionResponse::ctaUrl).containsExactly("/a", "/b");
        assertThat(promotionMapper.toPromotionResponses(null, Locale.ENGLISH, I18N)).isEmpty();
    }
}
