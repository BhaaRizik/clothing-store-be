package com.clothingstore.clothing_store_be.service.order;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.OrderFulfillmentTransitionProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.dto.common.PageResponse;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderDetailsResponse;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderSummaryResponse;
import com.clothingstore.clothing_store_be.dto.order.UpdateOrderFulfillmentStatusRequest;
import com.clothingstore.clothing_store_be.exception.order.OrderConflictException;
import com.clothingstore.clothing_store_be.exception.order.OrderNotFoundException;
import com.clothingstore.clothing_store_be.exception.order.OrderStatusTransitionNotAllowedException;
import com.clothingstore.clothing_store_be.mapper.order.AdminOrderMapper;
import com.clothingstore.clothing_store_be.mapper.order.AdminOrderSortMapper;
import com.clothingstore.clothing_store_be.model.order.AdminOrderFilter;
import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import com.clothingstore.clothing_store_be.model.order.Order;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillment;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import com.clothingstore.clothing_store_be.repository.order.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminOrderService {

    private final OrderRepository orderRepository;
    private final AdminOrderMapper adminOrderMapper;
    private final AdminOrderSortMapper adminOrderSortMapper;
    private final OrderFulfillmentTransitionProperties orderFulfillmentTransitionProperties;
    private final StoreProperties storeProperties;
    private final I18nProperties i18nProperties;
    private final Clock clock;

    public PageResponse<AdminOrderSummaryResponse> listOrders(OrderFulfillmentStatus fulfillmentStatus,
            FulfillmentMethod fulfillmentMethod, String orderNumber, Instant createdFrom, Instant createdTo, int page,
            int size, String sort) {
        AdminOrderFilter adminOrderFilter = adminOrderMapper.toAdminOrderFilter(fulfillmentStatus, fulfillmentMethod,
                orderNumber, createdFrom, createdTo);
        PageRequest pageRequest = PageRequest.of(page, size,
                adminOrderSortMapper.toSort(adminOrderSortMapper.toAdminOrderSort(sort)));
        return adminOrderMapper.toAdminOrderSummaryPageResponse(
                orderRepository.findOrdersByAdminFilter(adminOrderFilter, pageRequest), storeProperties);
    }

    public AdminOrderDetailsResponse getOrder(String orderNumber, Locale locale) {
        return toAdminOrderDetailsResponse(findOrder(orderNumber), locale);
    }

    public AdminOrderDetailsResponse updateFulfillmentStatus(String orderNumber,
            UpdateOrderFulfillmentStatusRequest updateRequest, String adminUserId, Locale locale) {
        Order order = findOrder(orderNumber);
        OrderFulfillmentStatus currentStatus = order.fulfillmentStatus();
        OrderFulfillmentStatus requestedStatus = updateRequest.status();
        if (!Objects.equals(order.version(), updateRequest.version())) {
            log.info(LogMessages.ORDER_FULFILLMENT_STATUS_CONFLICT, orderNumber, adminUserId);
            throw new OrderConflictException();
        }
        if (!findAllowedNextStatuses(order).contains(requestedStatus)) {
            log.info(LogMessages.ORDER_FULFILLMENT_TRANSITION_REJECTED, orderNumber, adminUserId, currentStatus,
                    requestedStatus);
            throw new OrderStatusTransitionNotAllowedException();
        }
        Order updatedOrder = orderRepository.updateFulfillmentStatusIfUnchanged(orderNumber, updateRequest.version(),
                        currentStatus, requestedStatus, clock.instant())
                .orElseThrow(() -> {
                    log.info(LogMessages.ORDER_FULFILLMENT_STATUS_CONFLICT, orderNumber, adminUserId);
                    return new OrderConflictException();
                });
        log.info(LogMessages.ORDER_FULFILLMENT_STATUS_UPDATED, orderNumber, currentStatus, requestedStatus, adminUserId);
        return toAdminOrderDetailsResponse(updatedOrder, locale);
    }

    private Order findOrder(String orderNumber) {
        return orderRepository.findByOrderNumber(orderNumber).orElseThrow(OrderNotFoundException::new);
    }

    private AdminOrderDetailsResponse toAdminOrderDetailsResponse(Order order, Locale locale) {
        return adminOrderMapper.toAdminOrderDetailsResponse(order, findAllowedNextStatuses(order), storeProperties,
                locale, i18nProperties);
    }

    private List<OrderFulfillmentStatus> findAllowedNextStatuses(Order order) {
        Map<OrderFulfillmentStatus, List<OrderFulfillmentStatus>> methodTransitions =
                Optional.ofNullable(order.fulfillment())
                        .map(OrderFulfillment::method)
                        .map(orderFulfillmentTransitionProperties.fulfillmentTransitions()::get)
                        .orElseGet(Map::of);
        return Optional.ofNullable(order.fulfillmentStatus())
                .map(methodTransitions::get)
                .map(List::copyOf)
                .orElseGet(List::of);
    }
}
