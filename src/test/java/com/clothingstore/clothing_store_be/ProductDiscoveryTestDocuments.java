package com.clothingstore.clothing_store_be;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static com.clothingstore.clothing_store_be.LocalizedTestDocuments.localized;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class ProductDiscoveryTestDocuments {

    static final Instant BASE = Instant.parse("2026-06-01T00:00:00Z");

    static final ObjectId TOPS = new ObjectId("690000000000000000000a01");
    static final ObjectId BOTTOMS = new ObjectId("690000000000000000000a02");
    static final ObjectId ARCHIVE = new ObjectId("690000000000000000000a03");

    static final ObjectId OXFORD_SHIRT = new ObjectId("690000000000000000000b01");
    static final ObjectId LINEN_SHIRT = new ObjectId("690000000000000000000b02");
    static final ObjectId BASIC_TEE = new ObjectId("690000000000000000000b03");
    static final ObjectId GRAPHIC_TEE = new ObjectId("690000000000000000000b04");
    static final ObjectId SLIM_JEANS = new ObjectId("690000000000000000000b05");
    static final ObjectId CHINO_PANTS = new ObjectId("690000000000000000000b06");
    static final ObjectId RETIRED_SHIRT = new ObjectId("690000000000000000000b07");

    static final Document WHITE = color("white", localized("White", "לבן", "أبيض"), "#FFFFFF");
    static final Document NAVY = color("navy", localized("Navy", "כחול כהה", "كحلي"), "#1F2A44");
    static final Document RED = color("red", localized("Red", "אדום", "أحمر"), "#C0392B");
    static final Document BLUE = color("blue", localized("Blue", "כחול", "أزرق"), "#2E86C1");
    static final Document GREEN = color("green", localized("Green", "ירוק", "أخضر"), "#27AE60");
    static final Document BLACK = color("black", localized("Black", "שחור", "أسود"), "#000000");
    static final Document YELLOW = color("yellow", localized("Yellow", "צהוב", "أصفر"), "#F1C40F");
    static final Document GREY = color("grey", localized("Grey", "אפור", "رمادي"), "#808080");
    static final Document PURPLE = color("purple", localized("Purple", "סגול", "بنفسجي"), "#8E44AD");

    static List<Document> categories() {
        return List.of(
                category(TOPS, "tops", localized("Tops", "חולצות", "بلوزات"), 1, true),
                category(BOTTOMS, "bottoms", localized("Bottoms", "מכנסיים", "بناطيل"), 2, true),
                category(ARCHIVE, "archive", localized("Archive", "ארכיון", "أرشيف"), 3, false));
    }

    static List<Document> products() {
        return List.of(
                product(OXFORD_SHIRT, "oxford-shirt", TOPS,
                        localized("Oxford Shirt", "חולצת אוקספורד", "قميص أكسفورد"), "Northline", "120.00", "80.00",
                        true, 6),
                product(LINEN_SHIRT, "linen-shirt", TOPS, localized("Linen Shirt", "חולצת פשתן", "قميص كتان"),
                        "Coastal", "90.00", null, true, 5),
                product(BASIC_TEE, "basic-tee", TOPS, localized("Basic Tee", "טישרט בסיסי", "تيشيرت أساسي"),
                        "Northline", "40.00", null, true, 4),
                product(GRAPHIC_TEE, "graphic-tee", TOPS, localized("Graphic Tee", "טישרט מודפס", "تيشيرت مطبوع"),
                        "Urban", "100.00", "35.00", true, 3),
                product(SLIM_JEANS, "slim-jeans", BOTTOMS, localized("Slim Jeans", "גינס צר", "جينز ضيق"),
                        "Denim (Co.)", "150.00", null, true, 2),
                product(CHINO_PANTS, "chino-pants", BOTTOMS, localized("Chino Pants", "מכנסי צינו", "بنطال تشينو"),
                        "Coastal", "90.00", null, true, 1),
                product(RETIRED_SHIRT, "retired-shirt", TOPS,
                        localized("Retired Oxford Shirt", "חולצת אוקספורד ישנה", "قميص أكسفورد قديم"), "Northline",
                        "10.00", null, false, 7));
    }

    static List<Document> variants() {
        return List.of(
                variant(OXFORD_SHIRT, "OXF-M-WHT", "M", WHITE, 5, true),
                variant(OXFORD_SHIRT, "OXF-L-NVY", "L", NAVY, 3, true),
                variant(OXFORD_SHIRT, "OXF-S-WHT", "S", WHITE, 0, true),
                variant(OXFORD_SHIRT, "OXF-XL-YLW", "XL", YELLOW, 5, false),
                variant(LINEN_SHIRT, "LIN-L-WHT", "L", WHITE, 1, true),
                variant(LINEN_SHIRT, "LIN-S-NVY", "S", NAVY, 2, true),
                variant(BASIC_TEE, "TEE-M-RED", "M", RED, 4, true),
                variant(BASIC_TEE, "TEE-L-BLU", "L", BLUE, 4, true),
                variant(GRAPHIC_TEE, "GFX-ONE-RED", "One Size", RED, 6, true),
                variant(GRAPHIC_TEE, "GFX-NOSIZE-GRN", null, GREEN, 2, true),
                variant(SLIM_JEANS, "JNS-32-BLU", "32", BLUE, 2, true),
                variant(SLIM_JEANS, "JNS-30-BLU", "30", BLUE, 1, true),
                variant(SLIM_JEANS, "JNS-34-GRY", "34", GREY, 0, true),
                variant(CHINO_PANTS, "CHN-8-BLK", "8", BLACK, 3, true),
                variant(CHINO_PANTS, "CHN-TALL-BLK", "tall", BLACK, 1, true),
                variant(RETIRED_SHIRT, "RET-XS-PRP", "XS", PURPLE, 5, true));
    }

    private static Document color(String code, Document name, String hexCode) {
        return new Document("code", code).append("name", name).append("hexCode", hexCode);
    }

    private static Document category(ObjectId id, String slug, Document name, int displayOrder, boolean active) {
        Date created = Date.from(BASE);
        return new Document("_id", id).append("slug", slug).append("name", name).append("description", null)
                .append("parentId", null).append("imageUrl", null).append("displayOrder", displayOrder)
                .append("active", active).append("createdAt", created).append("updatedAt", created);
    }

    private static Document product(ObjectId id, String slug, ObjectId categoryId, Document name, String brand,
            String basePrice, String salePrice, boolean active, int ageDays) {
        Date created = Date.from(BASE.minus(Duration.ofDays(ageDays)));
        return new Document("_id", id).append("slug", slug).append("name", name)
                .append("description", localized("About " + slug, "על " + slug, "حول " + slug))
                .append("categoryId", categoryId).append("brand", brand).append("images", List.of())
                .append("basePrice", Decimal128.parse(basePrice))
                .append("salePrice", Optional.ofNullable(salePrice).map(Decimal128::parse).orElse(null))
                .append("active", active).append("featured", false)
                .append("createdAt", created).append("updatedAt", created);
    }

    private static Document variant(ObjectId productId, String sku, String size, Document color, int stockQuantity,
            boolean active) {
        Date created = Date.from(BASE);
        return new Document("_id", new ObjectId()).append("productId", productId).append("sku", sku)
                .append("size", size).append("color", color).append("stockQuantity", stockQuantity)
                .append("active", active).append("displayOrder", 0)
                .append("createdAt", created).append("updatedAt", created);
    }
}
