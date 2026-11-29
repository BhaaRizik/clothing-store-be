package com.clothingstore.clothing_store_be.mapper.cart;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.dto.cart.CartItemResponse;
import com.clothingstore.clothing_store_be.dto.cart.CartResponse;
import com.clothingstore.clothing_store_be.dto.common.ImageResponse;
import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.dto.product.ProductColorResponse;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapperImpl;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapperImpl;
import com.clothingstore.clothing_store_be.mapper.product.ProductVariantMapperImpl;
import com.clothingstore.clothing_store_be.model.cart.CartItem;
import com.clothingstore.clothing_store_be.model.cart.CartItemStatus;
import com.clothingstore.clothing_store_be.model.cart.PricedCart;
import com.clothingstore.clothing_store_be.model.cart.PricedCartItem;
import com.clothingstore.clothing_store_be.model.product.Product;
import com.clothingstore.clothing_store_be.model.product.ProductColor;
import com.clothingstore.clothing_store_be.model.product.ProductImage;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CartMapperTest {

    private static final StoreProperties STORE = new StoreProperties("ILS");
    private static final Locale HEBREW = Locale.of("he");
    private static final I18nProperties I18N = new I18nProperties(
            List.of(HEBREW, Locale.ENGLISH, Locale.of("ar")), Locale.ENGLISH);
    private static final CartItem ITEM = new CartItem("p1", "v1", 2, new BigDecimal("40.00"), Instant.EPOCH);

    private final LocalizedTextMapperImpl localizedTextMapper = new LocalizedTextMapperImpl();
    private final CartMapper cartMapper = new CartMapperImpl(new MoneyMapperImpl(), localizedTextMapper,
            new ProductVariantMapperImpl(localizedTextMapper));

    private static Product product(List<ProductImage> images) {
        return new Product("p1", "oxford-shirt", Map.of("en", "Oxford Shirt", "he", "חולצת אוקספורד"),
                Map.of("en", "Desc"), "c1", null, images, new BigDecimal("50"), new BigDecimal("40"), true, false,
                Instant.EPOCH, Instant.EPOCH);
    }

    private static ProductImage image(String url, String alt, String colorCode) {
        return new ProductImage(url, Map.of("en", alt), colorCode);
    }

    private static ProductColor color(String code, String englishName) {
        return new ProductColor(code, Map.of("en", englishName), null);
    }

    private static ProductVariant variant(ProductColor color) {
        return new ProductVariant("v1", "p1", "SKU", "M", color, 5, true, 1, Instant.EPOCH, Instant.EPOCH);
    }

    private static PricedCartItem pricedItem(Product product, ProductVariant variant) {
        return new PricedCartItem(ITEM, product, variant, new BigDecimal("40"), new BigDecimal("50"),
                new BigDecimal("80"), CartItemStatus.AVAILABLE, true);
    }

    private CartItemResponse toEnglishResponse(PricedCartItem pricedCartItem) {
        return cartMapper.toCartItemResponse(pricedCartItem, STORE, Locale.ENGLISH, I18N);
    }

    @Test
    void mapsEveryCartItemField() {
        Product product = product(List.of(image("/img/blue.svg", "Blue shirt", "blue")));
        CartItemResponse response = toEnglishResponse(
                pricedItem(product, variant(new ProductColor("blue", Map.of("en", "Blue"), "#0000FF"))));

        assertThat(response).isEqualTo(new CartItemResponse("v1", "p1", "oxford-shirt", "Oxford Shirt",
                new ImageResponse("/img/blue.svg", "Blue shirt"), "M", new ProductColorResponse("blue", "Blue", "#0000FF"),
                2, new Money("40.00", "ILS"), new Money("50.00", "ILS"), new Money("80.00", "ILS"),
                CartItemStatus.AVAILABLE, true));
    }

    @Test
    void productNameAndColorNameAreReturnedInTheRequestedLanguageWithEnglishFallback() {
        Product product = product(List.of(new ProductImage("/img/light-blue.svg",
                Map.of("en", "Light blue shirt", "he", "חולצה בתכלת"), "light-blue")));
        ProductColor lightBlue = new ProductColor("light-blue", Map.of("en", "Light blue", "he", "תכלת"), "#9DB9D8");

        CartItemResponse hebrew = cartMapper.toCartItemResponse(pricedItem(product, variant(lightBlue)), STORE, HEBREW,
                I18N);
        CartItemResponse arabic = cartMapper.toCartItemResponse(pricedItem(product, variant(lightBlue)), STORE,
                Locale.of("ar"), I18N);

        assertThat(hebrew.productName()).isEqualTo("חולצת אוקספורד");
        assertThat(hebrew.color()).isEqualTo(new ProductColorResponse("light-blue", "תכלת", "#9DB9D8"));
        assertThat(hebrew.image()).isEqualTo(new ImageResponse("/img/light-blue.svg", "חולצה בתכלת"));
        assertThat(arabic.productName()).isEqualTo("Oxford Shirt");
        assertThat(arabic.color().name()).isEqualTo("Light blue");
    }

    @Test
    void imagePrefersVariantColorCodeThenUntaggedThenFirst() {
        ProductImage red = image("/img/red.svg", "Red", "red");
        ProductImage untagged = image("/img/plain.svg", "Plain", null);
        ProductImage blue = image("/img/blue.svg", "Blue", "blue");
        ProductVariant blueVariant = variant(color("blue", "Blue"));

        assertThat(toEnglishResponse(pricedItem(product(List.of(red, untagged, blue)), blueVariant)).image().url())
                .isEqualTo("/img/blue.svg");
        assertThat(toEnglishResponse(pricedItem(product(List.of(red, untagged)), blueVariant)).image().url())
                .isEqualTo("/img/plain.svg");
        assertThat(toEnglishResponse(pricedItem(product(List.of(red)), blueVariant)).image().url())
                .isEqualTo("/img/red.svg");
    }

    @Test
    void imageIsMatchedByColorCodeNotByColorName() {
        ProductImage taggedWithName = image("/img/name.svg", "Light blue", "Light blue");
        ProductImage taggedWithCode = image("/img/code.svg", "Light blue", "light-blue");

        assertThat(toEnglishResponse(pricedItem(product(List.of(taggedWithName, taggedWithCode)),
                variant(color("light-blue", "Light blue")))).image().url()).isEqualTo("/img/code.svg");
    }

    @Test
    void variantWithoutColorUsesUntaggedImage() {
        ProductImage red = image("/img/red.svg", "Red", "red");
        ProductImage untagged = image("/img/plain.svg", "Plain", null);

        assertThat(toEnglishResponse(pricedItem(product(List.of(red, untagged)), variant(null))).image().url())
                .isEqualTo("/img/plain.svg");
    }

    @Test
    void imageIsNullWhenProductHasNoImages() {
        assertThat(toEnglishResponse(pricedItem(product(null), variant(null))).image()).isNull();
        assertThat(toEnglishResponse(pricedItem(product(List.of()), variant(null))).image()).isNull();
    }

    @Test
    void missingProductAndVariantMapToNullDetails() {
        PricedCartItem missing = new PricedCartItem(ITEM, null, null, null, null, null, CartItemStatus.UNAVAILABLE, false);

        assertThat(toEnglishResponse(missing)).isEqualTo(new CartItemResponse("v1", "p1", null, null,
                null, null, null, 2, null, null, null, CartItemStatus.UNAVAILABLE, false));
    }

    @Test
    void mapsCartEnvelopeWithFormattedSubtotal() {
        CartResponse response = cartMapper.toCartResponse(
                new PricedCart("cart-1", List.of(), 0, BigDecimal.ZERO, 10), STORE, Locale.ENGLISH, I18N);

        assertThat(response).isEqualTo(new CartResponse("cart-1", List.of(), 0, new Money("0.00", "ILS"), 10));
    }

    @Test
    void nullItemListMapsToEmptyList() {
        assertThat(cartMapper.toCartResponse(new PricedCart("cart-1", null, 0, BigDecimal.ONE, 10), STORE,
                Locale.ENGLISH, I18N).items()).isNotNull().isEmpty();
    }
}
