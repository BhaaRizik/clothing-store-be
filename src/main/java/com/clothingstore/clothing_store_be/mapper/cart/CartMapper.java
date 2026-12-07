package com.clothingstore.clothing_store_be.mapper.cart;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.dto.cart.CartItemResponse;
import com.clothingstore.clothing_store_be.dto.cart.CartResponse;
import com.clothingstore.clothing_store_be.dto.common.ImageResponse;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapper;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapper;
import com.clothingstore.clothing_store_be.mapper.product.ProductVariantMapper;
import com.clothingstore.clothing_store_be.model.cart.PricedCart;
import com.clothingstore.clothing_store_be.model.cart.PricedCartItem;
import com.clothingstore.clothing_store_be.model.product.Product;
import com.clothingstore.clothing_store_be.model.product.ProductColor;
import com.clothingstore.clothing_store_be.model.product.ProductImage;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import org.mapstruct.Context;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        uses = {MoneyMapper.class, LocalizedTextMapper.class, ProductVariantMapper.class})
public interface CartMapper {

    CartResponse toCartResponse(PricedCart pricedCart, @Context StoreProperties storeProperties, @Context Locale locale,
            @Context I18nProperties i18nProperties);

    @Mapping(target = "variantId", source = "item.variantId")
    @Mapping(target = "productId", source = "item.productId")
    @Mapping(target = "productSlug", source = "product.slug")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "image", source = ".", qualifiedByName = "toCartItemImage")
    @Mapping(target = "size", source = "variant.size")
    @Mapping(target = "color", source = "variant.color")
    @Mapping(target = "quantity", source = "item.quantity")
    CartItemResponse toCartItemResponse(PricedCartItem pricedCartItem, @Context StoreProperties storeProperties,
            @Context Locale locale, @Context I18nProperties i18nProperties);

    ImageResponse toCartItemImageResponse(ProductImage productImage, @Context Locale locale,
            @Context I18nProperties i18nProperties);

    default List<CartItemResponse> toCartItemResponses(List<PricedCartItem> pricedCartItems,
            @Context StoreProperties storeProperties, @Context Locale locale, @Context I18nProperties i18nProperties) {
        return Optional.ofNullable(pricedCartItems)
                .orElseGet(List::of)
                .stream()
                .map(pricedCartItem -> toCartItemResponse(pricedCartItem, storeProperties, locale, i18nProperties))
                .toList();
    }

    @Named("toCartItemImage")
    default ImageResponse toCartItemImage(PricedCartItem pricedCartItem, @Context Locale locale,
            @Context I18nProperties i18nProperties) {
        return Optional.ofNullable(selectCartItemImage(pricedCartItem))
                .map(productImage -> toCartItemImageResponse(productImage, locale, i18nProperties))
                .orElse(null);
    }

    @Named("selectCartItemImage")
    default ProductImage selectCartItemImage(PricedCartItem pricedCartItem) {
        List<ProductImage> images = Optional.ofNullable(pricedCartItem.product())
                .map(Product::images)
                .orElseGet(List::of)
                .stream()
                .filter(Objects::nonNull)
                .toList();
        Optional<String> variantColorCode = Optional.ofNullable(pricedCartItem.variant())
                .map(ProductVariant::color)
                .map(ProductColor::code);
        return variantColorCode
                .flatMap(colorCode -> images.stream().filter(image -> colorCode.equals(image.color())).findFirst())
                .or(() -> images.stream().filter(image -> image.color() == null).findFirst())
                .or(() -> images.stream().findFirst())
                .orElse(null);
    }
}
