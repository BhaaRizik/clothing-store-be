package com.clothingstore.clothing_store_be;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.bson.Document;

import java.util.Optional;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class LocalizedTestDocuments {

    static Document english(String text) {
        return Optional.ofNullable(text).map(value -> new Document("en", value)).orElse(null);
    }

    static Document localized(String english, String hebrew, String arabic) {
        return new Document("en", english).append("he", hebrew).append("ar", arabic);
    }

    static Document color(String code, String englishName, String hexCode) {
        return new Document("code", code).append("name", english(englishName)).append("hexCode", hexCode);
    }
}
