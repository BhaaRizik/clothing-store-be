package com.clothingstore.clothing_store_be;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Arrays;
import java.util.stream.Collectors;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AdminCatalogTestBodies {

    public static String quoted(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }

    public static String localized(String english) {
        return "{\"he\":\"" + english + " HE\",\"en\":\"" + english + "\",\"ar\":\"" + english + " AR\"}";
    }

    public static String categoryBody(String slug, String englishName, int displayOrder, boolean active) {
        return "{\"slug\":" + quoted(slug) + ",\"name\":" + localized(englishName)
                + ",\"description\":" + localized(englishName + " description")
                + ",\"imageUrl\":\"/images/catalog/category-" + slug + ".svg\",\"displayOrder\":" + displayOrder
                + ",\"active\":" + active + "}";
    }

    public static String categoryBodyWithName(String slug, String nameJson, String imageUrl) {
        return "{\"slug\":" + quoted(slug) + ",\"name\":" + nameJson + ",\"imageUrl\":" + quoted(imageUrl)
                + ",\"displayOrder\":1,\"active\":true}";
    }

    public static String categoryUpdateBody(String englishName, int displayOrder) {
        return "{\"name\":" + localized(englishName) + ",\"displayOrder\":" + displayOrder + "}";
    }

    public static String image(String url) {
        return "{\"url\":" + quoted(url) + "}";
    }

    public static String images(String... urls) {
        return Arrays.stream(urls).map(AdminCatalogTestBodies::image).collect(Collectors.joining(",", "[", "]"));
    }

    public static String productBody(String slug, String categoryId, String englishName, String basePrice,
            String salePrice, String imagesJson) {
        return "{\"slug\":" + quoted(slug) + "," + productFields(categoryId, englishName, basePrice, salePrice,
                imagesJson) + "}";
    }

    public static String productBody(String slug, String categoryId) {
        return productBody(slug, categoryId, "Product " + slug, "120.00", null,
                images("/images/catalog/" + slug + ".svg"));
    }

    public static String productUpdateBody(String categoryId, String englishName, String basePrice, String salePrice,
            String imagesJson) {
        return "{" + productFields(categoryId, englishName, basePrice, salePrice, imagesJson) + "}";
    }

    public static String productUpdateBodyWithSlug(String slug, String categoryId, String englishName) {
        return "{\"slug\":" + quoted(slug) + "," + productFields(categoryId, englishName, "120.00", null, "[]") + "}";
    }

    private static String productFields(String categoryId, String englishName, String basePrice, String salePrice,
            String imagesJson) {
        return "\"name\":" + localized(englishName) + ",\"description\":" + localized(englishName + " description")
                + ",\"categoryId\":" + quoted(categoryId) + ",\"brand\":\"Northline\",\"images\":" + imagesJson
                + ",\"basePrice\":" + basePrice + ",\"salePrice\":" + (salePrice == null ? "null" : salePrice)
                + ",\"featured\":false";
    }

    public static String color(String code) {
        return "{\"code\":" + quoted(code) + ",\"name\":" + localized("Color " + code) + ",\"hexCode\":\"#1E3A8A\"}";
    }

    public static String variantBody(String sku, String size, String colorCode, int stockQuantity, int displayOrder,
            boolean active) {
        return "{\"sku\":" + quoted(sku) + ",\"size\":" + quoted(size) + ",\"color\":" + color(colorCode)
                + ",\"stockQuantity\":" + stockQuantity + ",\"displayOrder\":" + displayOrder + ",\"active\":" + active
                + "}";
    }

    public static String variantUpdateBody(String sku, String size, String colorCode, int displayOrder) {
        return "{\"sku\":" + quoted(sku) + ",\"size\":" + quoted(size) + ",\"color\":" + color(colorCode)
                + ",\"displayOrder\":" + displayOrder + "}";
    }

    public static String statusBody(boolean active) {
        return "{\"active\":" + active + "}";
    }

    public static String stockBody(int stockQuantity, int expectedStockQuantity) {
        return "{\"stockQuantity\":" + stockQuantity + ",\"expectedStockQuantity\":" + expectedStockQuantity + "}";
    }
}
