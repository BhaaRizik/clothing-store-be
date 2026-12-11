package com.clothingstore.clothing_store_be.mapper.account;

import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.dto.account.CustomerOrderSummaryResponse;
import com.clothingstore.clothing_store_be.dto.common.PageResponse;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapper;
import com.clothingstore.clothing_store_be.model.order.Order;
import com.clothingstore.clothing_store_be.model.order.OrderItem;
import org.mapstruct.Context;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.Optional;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR, uses = MoneyMapper.class)
public interface CustomerOrderMapper {

    @Mapping(target = "itemCount", source = "items", qualifiedByName = "toItemCount")
    CustomerOrderSummaryResponse toCustomerOrderSummaryResponse(Order order, @Context StoreProperties storeProperties);

    @Mapping(target = "items", source = ".", qualifiedByName = "toCustomerOrderSummaryItems")
    @Mapping(target = "page", source = "number")
    @Mapping(target = "size", source = "size")
    @Mapping(target = "totalItems", source = "totalElements")
    @Mapping(target = "totalPages", source = "totalPages")
    PageResponse<CustomerOrderSummaryResponse> toCustomerOrderSummaryPageResponse(Page<Order> orderPage,
            @Context StoreProperties storeProperties);

    @Named("toCustomerOrderSummaryItems")
    default List<CustomerOrderSummaryResponse> toCustomerOrderSummaryItems(Page<Order> orderPage,
            @Context StoreProperties storeProperties) {
        return Optional.ofNullable(orderPage.getContent())
                .orElseGet(List::of)
                .stream()
                .map(order -> toCustomerOrderSummaryResponse(order, storeProperties))
                .toList();
    }

    @Named("toItemCount")
    default int toItemCount(List<OrderItem> items) {
        return Optional.ofNullable(items)
                .orElseGet(List::of)
                .stream()
                .mapToInt(OrderItem::quantity)
                .sum();
    }
}
