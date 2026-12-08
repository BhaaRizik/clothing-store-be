package com.clothingstore.clothing_store_be.mapper.order;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.dto.common.PageResponse;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderContactResponse;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderDetailsResponse;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderItemResponse;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderPaymentResponse;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderSummaryResponse;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapper;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapper;
import com.clothingstore.clothing_store_be.mapper.product.ProductVariantMapper;
import com.clothingstore.clothing_store_be.model.order.AdminOrderFilter;
import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import com.clothingstore.clothing_store_be.model.order.Order;
import com.clothingstore.clothing_store_be.model.order.OrderContact;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import com.clothingstore.clothing_store_be.model.order.OrderItem;
import org.mapstruct.BeanMapping;
import org.mapstruct.Context;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.NullValueMappingStrategy;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        uses = {MoneyMapper.class, LocalizedTextMapper.class, ProductVariantMapper.class, OrderMapper.class})
public interface AdminOrderMapper {

    @BeanMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    AdminOrderFilter toAdminOrderFilter(OrderFulfillmentStatus fulfillmentStatus, FulfillmentMethod fulfillmentMethod,
            String orderNumber, Instant createdFrom, Instant createdTo);

    @Mapping(target = "contactName", source = "contact.fullName")
    @Mapping(target = "fulfillmentMethod", source = "fulfillment.method")
    @Mapping(target = "itemCount", source = "items", qualifiedByName = "sumItemQuantities")
    AdminOrderSummaryResponse toAdminOrderSummaryResponse(Order order, @Context StoreProperties storeProperties);

    @Mapping(target = "items", source = ".", qualifiedByName = "toAdminOrderSummaryItems")
    @Mapping(target = "page", source = "number")
    @Mapping(target = "size", source = "size")
    @Mapping(target = "totalItems", source = "totalElements")
    @Mapping(target = "totalPages", source = "totalPages")
    PageResponse<AdminOrderSummaryResponse> toAdminOrderSummaryPageResponse(Page<Order> orderPage,
            @Context StoreProperties storeProperties);

    @Mapping(target = "orderNumber", source = "order.orderNumber")
    @Mapping(target = "createdAt", source = "order.createdAt")
    @Mapping(target = "updatedAt", source = "order.updatedAt")
    @Mapping(target = "version", source = "order.version")
    @Mapping(target = "contact", source = "order.contact")
    @Mapping(target = "fulfillment", source = "order.fulfillment")
    @Mapping(target = "items", source = "order.items")
    @Mapping(target = "subtotal", source = "order.subtotal")
    @Mapping(target = "discountTotal", source = "order.discountTotal")
    @Mapping(target = "deliveryFee", source = "order.deliveryFee")
    @Mapping(target = "total", source = "order.total")
    @Mapping(target = "paymentStatus", source = "order.paymentStatus")
    @Mapping(target = "fulfillmentStatus", source = "order.fulfillmentStatus")
    @Mapping(target = "payment", source = "order")
    @Mapping(target = "allowedNextStatuses", source = "allowedNextStatuses")
    AdminOrderDetailsResponse toAdminOrderDetailsResponse(Order order, List<OrderFulfillmentStatus> allowedNextStatuses,
            @Context StoreProperties storeProperties, @Context Locale locale, @Context I18nProperties i18nProperties);

    AdminOrderContactResponse toAdminOrderContactResponse(OrderContact orderContact);

    AdminOrderPaymentResponse toAdminOrderPaymentResponse(Order order);

    AdminOrderItemResponse toAdminOrderItemResponse(OrderItem orderItem, @Context StoreProperties storeProperties,
            @Context Locale locale, @Context I18nProperties i18nProperties);

    @Named("sumItemQuantities")
    default int sumItemQuantities(List<OrderItem> orderItems) {
        return Optional.ofNullable(orderItems)
                .orElseGet(List::of)
                .stream()
                .mapToInt(OrderItem::quantity)
                .sum();
    }

    @Named("toAdminOrderSummaryItems")
    default List<AdminOrderSummaryResponse> toAdminOrderSummaryItems(Page<Order> orderPage,
            @Context StoreProperties storeProperties) {
        return Optional.ofNullable(orderPage.getContent())
                .orElseGet(List::of)
                .stream()
                .map(order -> toAdminOrderSummaryResponse(order, storeProperties))
                .toList();
    }
}
