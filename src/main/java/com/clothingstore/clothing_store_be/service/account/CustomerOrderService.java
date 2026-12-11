package com.clothingstore.clothing_store_be.service.account;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.constants.DocumentFieldConstants;
import com.clothingstore.clothing_store_be.constants.OrderConstants;
import com.clothingstore.clothing_store_be.dto.account.CustomerOrderSummaryResponse;
import com.clothingstore.clothing_store_be.dto.common.PageResponse;
import com.clothingstore.clothing_store_be.dto.order.OrderResponse;
import com.clothingstore.clothing_store_be.exception.auth.AuthenticationRequiredException;
import com.clothingstore.clothing_store_be.exception.order.OrderNotFoundException;
import com.clothingstore.clothing_store_be.mapper.account.CustomerOrderMapper;
import com.clothingstore.clothing_store_be.mapper.order.OrderMapper;
import com.clothingstore.clothing_store_be.model.order.Order;
import com.clothingstore.clothing_store_be.repository.order.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;

@Service
@RequiredArgsConstructor
public class CustomerOrderService {

    private final OrderRepository orderRepository;
    private final CustomerOrderMapper customerOrderMapper;
    private final OrderMapper orderMapper;
    private final StoreProperties storeProperties;
    private final I18nProperties i18nProperties;

    public PageResponse<CustomerOrderSummaryResponse> listCustomerOrders(String customerId, int page, int size) {
        PageRequest newestFirst = PageRequest.of(page, size, Sort.by(
                Sort.Order.desc(DocumentFieldConstants.CREATED_AT), Sort.Order.desc(DocumentFieldConstants.ID)));
        String ownerId = Optional.ofNullable(customerId)
                .filter(Predicate.not(String::isBlank))
                .orElseThrow(AuthenticationRequiredException::new);
        return customerOrderMapper.toCustomerOrderSummaryPageResponse(
                orderRepository.findByCustomerId(ownerId, newestFirst), storeProperties);
    }

    public OrderResponse getCustomerOrder(String customerId, String orderNumber, Locale locale) {
        Order order = Optional.ofNullable(orderNumber)
                .filter(number -> OrderConstants.ORDER_NUMBER_PATTERN.matcher(number).matches())
                .flatMap(number -> Optional.ofNullable(customerId)
                        .flatMap(ownerId -> orderRepository.findByOrderNumberAndCustomerId(number, ownerId)))
                .orElseThrow(OrderNotFoundException::new);
        return orderMapper.toOrderResponse(order, storeProperties, locale, i18nProperties);
    }
}
