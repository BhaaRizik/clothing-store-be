package com.clothingstore.clothing_store_be.service.order;

import com.clothingstore.clothing_store_be.config.CheckoutProperties;
import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.constants.OrderConstants;
import com.clothingstore.clothing_store_be.dto.order.OrderResponse;
import com.clothingstore.clothing_store_be.exception.order.OrderNotFoundException;
import com.clothingstore.clothing_store_be.mapper.order.OrderMapper;
import com.clothingstore.clothing_store_be.model.order.IssuedOrder;
import com.clothingstore.clothing_store_be.model.order.Order;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPayment;
import com.clothingstore.clothing_store_be.repository.order.OrderRepository;
import com.clothingstore.clothing_store_be.service.common.GuestAccessTokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.Locale;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final OrderNumberGenerator orderNumberGenerator;
    private final GuestAccessTokenService guestAccessTokenService;
    private final CheckoutProperties checkoutProperties;
    private final StoreProperties storeProperties;
    private final I18nProperties i18nProperties;
    private final Clock clock;

    public Optional<Order> findOrderForCheckoutPayment(String checkoutPaymentId) {
        return orderRepository.findByCheckoutPaymentId(checkoutPaymentId);
    }

    public IssuedOrder createOrder(CheckoutPayment checkoutPayment) {
        for (int attempt = 1; attempt <= checkoutProperties.orderNumberMaxAttempts(); attempt++) {
            String accessToken = guestAccessTokenService.generateAccessToken();
            Order order = orderMapper.toOrder(checkoutPayment, orderNumberGenerator.generateOrderNumber(),
                    guestAccessTokenService.hashAccessToken(accessToken), clock.instant());
            try {
                Order createdOrder = orderRepository.insert(order);
                log.info(LogMessages.ORDER_CREATED, createdOrder.orderNumber(), checkoutPayment.id());
                return new IssuedOrder(createdOrder, Optional.of(accessToken));
            } catch (DuplicateKeyException duplicateKey) {
                Optional<Order> existingOrder = orderRepository.findByCheckoutPaymentId(checkoutPayment.id());
                if (existingOrder.isPresent()) {
                    log.warn(LogMessages.EXISTING_ORDER_REUSED, checkoutPayment.id(), existingOrder.get().orderNumber());
                    return new IssuedOrder(existingOrder.get(), Optional.empty());
                }
                log.warn(LogMessages.ORDER_NUMBER_COLLISION, attempt);
            }
        }
        throw new IllegalStateException(ErrorMessages.ORDER_NUMBER_GENERATION_FAILED);
    }

    public OrderResponse getOrder(String orderNumber, String accessToken, Locale locale) {
        Order order = Optional.ofNullable(orderNumber)
                .filter(number -> OrderConstants.ORDER_NUMBER_PATTERN.matcher(number).matches())
                .flatMap(orderRepository::findByOrderNumber)
                .filter(foundOrder -> guestAccessTokenService.matchesHash(accessToken, foundOrder.accessTokenHash()))
                .orElseThrow(OrderNotFoundException::new);
        return orderMapper.toOrderResponse(order, storeProperties, locale, i18nProperties);
    }
}
