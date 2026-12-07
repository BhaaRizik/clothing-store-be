package com.clothingstore.clothing_store_be.mapper.order;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.dto.common.ImageResponse;
import com.clothingstore.clothing_store_be.dto.order.OrderAddressResponse;
import com.clothingstore.clothing_store_be.dto.order.OrderFulfillmentResponse;
import com.clothingstore.clothing_store_be.dto.order.OrderItemResponse;
import com.clothingstore.clothing_store_be.dto.order.OrderResponse;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapper;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapper;
import com.clothingstore.clothing_store_be.mapper.product.ProductVariantMapper;
import com.clothingstore.clothing_store_be.model.order.Order;
import com.clothingstore.clothing_store_be.model.order.OrderAddress;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillment;
import com.clothingstore.clothing_store_be.model.order.OrderItem;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPayment;
import com.clothingstore.clothing_store_be.model.product.ProductImage;
import org.mapstruct.Context;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.Instant;
import java.util.Locale;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        uses = {MoneyMapper.class, LocalizedTextMapper.class, ProductVariantMapper.class})
public interface OrderMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "orderNumber", source = "orderNumber")
    @Mapping(target = "checkoutPaymentId", source = "checkoutPayment.id")
    @Mapping(target = "discountTotal", constant = "0.00")
    @Mapping(target = "paymentStatus", constant = "PAID")
    @Mapping(target = "fulfillmentStatus", constant = "NEW")
    @Mapping(target = "accessTokenHash", source = "accessTokenHash")
    @Mapping(target = "createdAt", source = "createdAt")
    @Mapping(target = "updatedAt", source = "createdAt")
    Order toOrder(CheckoutPayment checkoutPayment, String orderNumber, String accessTokenHash, Instant createdAt);

    @Mapping(target = "contactName", source = "contact.fullName")
    OrderResponse toOrderResponse(Order order, @Context StoreProperties storeProperties, @Context Locale locale,
            @Context I18nProperties i18nProperties);

    OrderItemResponse toOrderItemResponse(OrderItem orderItem, @Context StoreProperties storeProperties,
            @Context Locale locale, @Context I18nProperties i18nProperties);

    ImageResponse toOrderItemImageResponse(ProductImage productImage, @Context Locale locale,
            @Context I18nProperties i18nProperties);

    OrderFulfillmentResponse toOrderFulfillmentResponse(OrderFulfillment orderFulfillment, @Context Locale locale,
            @Context I18nProperties i18nProperties);

    OrderAddressResponse toOrderAddressResponse(OrderAddress orderAddress);
}
