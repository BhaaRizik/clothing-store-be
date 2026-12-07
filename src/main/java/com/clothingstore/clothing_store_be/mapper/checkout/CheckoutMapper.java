package com.clothingstore.clothing_store_be.mapper.checkout;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutAddressRequest;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutContactRequest;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutOptionsResponse;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutPaymentResponse;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutPaymentStatusResponse;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutQuoteItemResponse;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutQuoteResponse;
import com.clothingstore.clothing_store_be.dto.checkout.ClientPaymentStatus;
import com.clothingstore.clothing_store_be.dto.checkout.FulfillmentOptionResponse;
import com.clothingstore.clothing_store_be.dto.checkout.UnavailableCheckoutItemResponse;
import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.dto.common.MoneyRequest;
import com.clothingstore.clothing_store_be.mapper.cart.CartMapper;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapper;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapper;
import com.clothingstore.clothing_store_be.mapper.product.ProductVariantMapper;
import com.clothingstore.clothing_store_be.model.cart.PricedCartItem;
import com.clothingstore.clothing_store_be.model.checkout.CheckoutOptions;
import com.clothingstore.clothing_store_be.model.checkout.CheckoutQuote;
import com.clothingstore.clothing_store_be.model.checkout.FulfillmentOption;
import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import com.clothingstore.clothing_store_be.model.order.OrderAddress;
import com.clothingstore.clothing_store_be.model.order.OrderContact;
import com.clothingstore.clothing_store_be.model.order.OrderItem;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPayment;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPaymentStatus;
import org.mapstruct.Context;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ValueMapping;

import java.util.List;
import java.util.Locale;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        uses = {MoneyMapper.class, LocalizedTextMapper.class, ProductVariantMapper.class, CartMapper.class})
public interface CheckoutMapper {

    @ValueMapping(source = MappingConstants.ANY_REMAINING, target = MappingConstants.THROW_EXCEPTION)
    FulfillmentMethod toFulfillmentMethod(String fulfillmentMethod);

    CheckoutOptionsResponse toCheckoutOptionsResponse(CheckoutOptions checkoutOptions,
            @Context StoreProperties storeProperties, @Context Locale locale, @Context I18nProperties i18nProperties);

    FulfillmentOptionResponse toFulfillmentOptionResponse(FulfillmentOption fulfillmentOption,
            @Context StoreProperties storeProperties, @Context Locale locale, @Context I18nProperties i18nProperties);

    CheckoutQuoteResponse toCheckoutQuoteResponse(CheckoutQuote checkoutQuote, @Context StoreProperties storeProperties,
            @Context Locale locale, @Context I18nProperties i18nProperties);

    @Mapping(target = "variantId", source = "item.variantId")
    @Mapping(target = "productId", source = "item.productId")
    @Mapping(target = "productSlug", source = "product.slug")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "image", source = ".", qualifiedByName = "toCartItemImage")
    @Mapping(target = "size", source = "variant.size")
    @Mapping(target = "color", source = "variant.color")
    @Mapping(target = "quantity", source = "item.quantity")
    CheckoutQuoteItemResponse toCheckoutQuoteItemResponse(PricedCartItem pricedCartItem,
            @Context StoreProperties storeProperties, @Context Locale locale, @Context I18nProperties i18nProperties);

    @Mapping(target = "variantId", source = "item.variantId")
    UnavailableCheckoutItemResponse toUnavailableCheckoutItemResponse(PricedCartItem pricedCartItem);

    List<UnavailableCheckoutItemResponse> toUnavailableCheckoutItemResponses(List<PricedCartItem> pricedCartItems);

    OrderContact toOrderContact(CheckoutContactRequest contactRequest);

    OrderAddress toOrderAddress(CheckoutAddressRequest addressRequest);

    @Mapping(target = "productId", source = "item.productId")
    @Mapping(target = "variantId", source = "item.variantId")
    @Mapping(target = "sku", source = "variant.sku")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "productSlug", source = "product.slug")
    @Mapping(target = "image", source = ".", qualifiedByName = "selectCartItemImage")
    @Mapping(target = "size", source = "variant.size")
    @Mapping(target = "color", source = "variant.color")
    @Mapping(target = "quantity", source = "item.quantity")
    OrderItem toOrderItem(PricedCartItem pricedCartItem);

    List<OrderItem> toOrderItems(List<PricedCartItem> pricedCartItems);

    @ValueMapping(source = "CONFIRMING", target = "PENDING")
    ClientPaymentStatus toClientPaymentStatus(CheckoutPaymentStatus checkoutPaymentStatus);

    @Mapping(target = "paymentId", source = "checkoutPayment.id")
    @Mapping(target = "accessToken", source = "accessToken")
    @Mapping(target = "status", source = "checkoutPayment.status")
    @Mapping(target = "redirectUrl", source = "checkoutPayment.redirectUrl")
    @Mapping(target = "expiresAt", source = "checkoutPayment.expiresAt")
    CheckoutPaymentResponse toCheckoutPaymentResponse(CheckoutPayment checkoutPayment, String accessToken);

    CheckoutPaymentStatusResponse toCheckoutPaymentStatusResponse(CheckoutPayment checkoutPayment);

    Money toMoney(MoneyRequest moneyRequest);
}
