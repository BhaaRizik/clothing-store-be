package com.clothingstore.clothing_store_be.service.order;

import com.clothingstore.clothing_store_be.AdminOrderTestDocuments;
import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.OrderFulfillmentTransitionProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.dto.common.PageResponse;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderDetailsResponse;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderSummaryResponse;
import com.clothingstore.clothing_store_be.dto.order.UpdateOrderFulfillmentStatusRequest;
import com.clothingstore.clothing_store_be.exception.order.OrderConflictException;
import com.clothingstore.clothing_store_be.exception.order.OrderNotFoundException;
import com.clothingstore.clothing_store_be.exception.order.OrderStatusTransitionNotAllowedException;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapperImpl;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapperImpl;
import com.clothingstore.clothing_store_be.mapper.order.AdminOrderMapperImpl;
import com.clothingstore.clothing_store_be.mapper.order.AdminOrderSortMapperImpl;
import com.clothingstore.clothing_store_be.mapper.order.OrderMapperImpl;
import com.clothingstore.clothing_store_be.mapper.product.ProductVariantMapperImpl;
import com.clothingstore.clothing_store_be.model.order.AdminOrderFilter;
import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import com.clothingstore.clothing_store_be.model.order.Order;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import com.clothingstore.clothing_store_be.repository.order.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminOrderServiceTest {

    private static final String ORDER_NUMBER = "CS-20261204-ABCDEF";
    private static final String ADMIN_ID = "650000000000000000000001";
    private static final Instant CREATED_AT = Instant.parse("2026-12-04T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-08T12:00:00Z");
    private static final OrderFulfillmentTransitionProperties TRANSITIONS = new OrderFulfillmentTransitionProperties(Map.of(
            FulfillmentMethod.DELIVERY, Map.of(
                    OrderFulfillmentStatus.NEW, List.of(OrderFulfillmentStatus.PROCESSING),
                    OrderFulfillmentStatus.PROCESSING, List.of(OrderFulfillmentStatus.SHIPPED),
                    OrderFulfillmentStatus.SHIPPED, List.of(OrderFulfillmentStatus.DELIVERED)),
            FulfillmentMethod.PICKUP, Map.of(
                    OrderFulfillmentStatus.NEW, List.of(OrderFulfillmentStatus.PROCESSING),
                    OrderFulfillmentStatus.PROCESSING, List.of(OrderFulfillmentStatus.READY_FOR_PICKUP),
                    OrderFulfillmentStatus.READY_FOR_PICKUP, List.of(OrderFulfillmentStatus.PICKED_UP))));

    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private AdminOrderService adminOrderService;

    @BeforeEach
    void createService() {
        LocalizedTextMapperImpl localizedTextMapper = new LocalizedTextMapperImpl();
        MoneyMapperImpl moneyMapper = new MoneyMapperImpl();
        ProductVariantMapperImpl productVariantMapper = new ProductVariantMapperImpl(localizedTextMapper);
        adminOrderService = new AdminOrderService(orderRepository,
                new AdminOrderMapperImpl(moneyMapper, localizedTextMapper, productVariantMapper,
                        new OrderMapperImpl(moneyMapper, localizedTextMapper, productVariantMapper)),
                new AdminOrderSortMapperImpl(), TRANSITIONS, new StoreProperties("ILS"),
                new I18nProperties(List.of(Locale.ENGLISH, Locale.of("he")), Locale.ENGLISH),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static Order order(FulfillmentMethod method, OrderFulfillmentStatus status, long version) {
        return AdminOrderTestDocuments.order(ORDER_NUMBER, method, status, CREATED_AT, "130.00", version);
    }

    private void storedOrder(Order order) {
        when(orderRepository.findByOrderNumber(ORDER_NUMBER)).thenReturn(Optional.of(order));
    }

    private static Stream<Arguments> allowedTransitions() {
        return Stream.of(
                Arguments.of(FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, OrderFulfillmentStatus.PROCESSING),
                Arguments.of(FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.PROCESSING, OrderFulfillmentStatus.SHIPPED),
                Arguments.of(FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.SHIPPED, OrderFulfillmentStatus.DELIVERED),
                Arguments.of(FulfillmentMethod.PICKUP, OrderFulfillmentStatus.NEW, OrderFulfillmentStatus.PROCESSING),
                Arguments.of(FulfillmentMethod.PICKUP, OrderFulfillmentStatus.PROCESSING, OrderFulfillmentStatus.READY_FOR_PICKUP),
                Arguments.of(FulfillmentMethod.PICKUP, OrderFulfillmentStatus.READY_FOR_PICKUP, OrderFulfillmentStatus.PICKED_UP));
    }

    @ParameterizedTest
    @MethodSource("allowedTransitions")
    void allowedTransitionIsSavedAtomicallyAndReturned(FulfillmentMethod method, OrderFulfillmentStatus from,
            OrderFulfillmentStatus to) {
        storedOrder(order(method, from, 3));
        Order updated = order(method, to, 4);
        when(orderRepository.updateFulfillmentStatusIfUnchanged(ORDER_NUMBER, 3, from, to, NOW))
                .thenReturn(Optional.of(updated));

        AdminOrderDetailsResponse response = adminOrderService.updateFulfillmentStatus(ORDER_NUMBER,
                new UpdateOrderFulfillmentStatusRequest(to, 3L), ADMIN_ID, Locale.ENGLISH);

        assertThat(response.fulfillmentStatus()).isEqualTo(to);
        assertThat(response.version()).isEqualTo(4);
        verify(orderRepository).updateFulfillmentStatusIfUnchanged(ORDER_NUMBER, 3, from, to, NOW);
    }

    private static Stream<Arguments> disallowedTransitions() {
        return Stream.of(
                Arguments.of(FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, OrderFulfillmentStatus.SHIPPED),
                Arguments.of(FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, OrderFulfillmentStatus.READY_FOR_PICKUP),
                Arguments.of(FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.PROCESSING, OrderFulfillmentStatus.NEW),
                Arguments.of(FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.PROCESSING, OrderFulfillmentStatus.READY_FOR_PICKUP),
                Arguments.of(FulfillmentMethod.PICKUP, OrderFulfillmentStatus.PROCESSING, OrderFulfillmentStatus.SHIPPED),
                Arguments.of(FulfillmentMethod.PICKUP, OrderFulfillmentStatus.NEW, OrderFulfillmentStatus.PICKED_UP),
                Arguments.of(FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, OrderFulfillmentStatus.NEW),
                Arguments.of(FulfillmentMethod.PICKUP, OrderFulfillmentStatus.PROCESSING, OrderFulfillmentStatus.PROCESSING),
                Arguments.of(FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.DELIVERED, OrderFulfillmentStatus.SHIPPED),
                Arguments.of(FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.DELIVERED, OrderFulfillmentStatus.DELIVERED),
                Arguments.of(FulfillmentMethod.PICKUP, OrderFulfillmentStatus.PICKED_UP, OrderFulfillmentStatus.NEW));
    }

    @ParameterizedTest
    @MethodSource("disallowedTransitions")
    void disallowedSameOrFinalStatusTransitionIsRejectedWithoutWriting(FulfillmentMethod method,
            OrderFulfillmentStatus from, OrderFulfillmentStatus to) {
        storedOrder(order(method, from, 0));

        assertThatThrownBy(() -> adminOrderService.updateFulfillmentStatus(ORDER_NUMBER,
                new UpdateOrderFulfillmentStatusRequest(to, 0L), ADMIN_ID, Locale.ENGLISH))
                .isInstanceOf(OrderStatusTransitionNotAllowedException.class);
        verify(orderRepository, never()).updateFulfillmentStatusIfUnchanged(anyString(), anyLong(), any(), any(), any());
    }

    @Test
    void staleVersionIsAConflictCheckedBeforeTheTransition() {
        storedOrder(order(FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.PROCESSING, 2));

        assertThatThrownBy(() -> adminOrderService.updateFulfillmentStatus(ORDER_NUMBER,
                new UpdateOrderFulfillmentStatusRequest(OrderFulfillmentStatus.PROCESSING, 1L), ADMIN_ID, Locale.ENGLISH))
                .isInstanceOf(OrderConflictException.class);
        verify(orderRepository, never()).updateFulfillmentStatusIfUnchanged(anyString(), anyLong(), any(), any(), any());
    }

    @Test
    void concurrentChangeBetweenReadAndWriteIsAConflict() {
        storedOrder(order(FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.NEW, 0));
        when(orderRepository.updateFulfillmentStatusIfUnchanged(ORDER_NUMBER, 0, OrderFulfillmentStatus.NEW,
                OrderFulfillmentStatus.PROCESSING, NOW)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminOrderService.updateFulfillmentStatus(ORDER_NUMBER,
                new UpdateOrderFulfillmentStatusRequest(OrderFulfillmentStatus.PROCESSING, 0L), ADMIN_ID, Locale.ENGLISH))
                .isInstanceOf(OrderConflictException.class);
    }

    @Test
    void unknownOrderIsNotFoundForDetailsAndUpdates() {
        when(orderRepository.findByOrderNumber(ORDER_NUMBER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminOrderService.getOrder(ORDER_NUMBER, Locale.ENGLISH))
                .isInstanceOf(OrderNotFoundException.class);
        assertThatThrownBy(() -> adminOrderService.updateFulfillmentStatus(ORDER_NUMBER,
                new UpdateOrderFulfillmentStatusRequest(OrderFulfillmentStatus.PROCESSING, 0L), ADMIN_ID, Locale.ENGLISH))
                .isInstanceOf(OrderNotFoundException.class);
    }

    @Test
    void detailsListTheConfiguredNextStatusesAndNoneForFinalStatuses() {
        storedOrder(order(FulfillmentMethod.PICKUP, OrderFulfillmentStatus.PROCESSING, 1));
        assertThat(adminOrderService.getOrder(ORDER_NUMBER, Locale.ENGLISH).allowedNextStatuses())
                .containsExactly(OrderFulfillmentStatus.READY_FOR_PICKUP);

        storedOrder(order(FulfillmentMethod.DELIVERY, OrderFulfillmentStatus.DELIVERED, 3));
        assertThat(adminOrderService.getOrder(ORDER_NUMBER, Locale.ENGLISH).allowedNextStatuses()).isEmpty();

        storedOrder(order(FulfillmentMethod.PICKUP, OrderFulfillmentStatus.PICKED_UP, 3));
        assertThat(adminOrderService.getOrder(ORDER_NUMBER, Locale.ENGLISH).allowedNextStatuses()).isEmpty();
    }

    @Test
    void listPassesTheFilterAndASortWithAnIdTieBreaker() {
        AdminOrderFilter filter = new AdminOrderFilter(OrderFulfillmentStatus.NEW, FulfillmentMethod.PICKUP, null,
                null, null);
        Order stored = order(FulfillmentMethod.PICKUP, OrderFulfillmentStatus.NEW, 0);
        when(orderRepository.findOrdersByAdminFilter(eq(filter), any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<>(List.of(stored), invocation.getArgument(1), 41));

        PageResponse<AdminOrderSummaryResponse> page = adminOrderService.listOrders(OrderFulfillmentStatus.NEW,
                FulfillmentMethod.PICKUP, null, null, null, 2, 20, "total_asc");

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(orderRepository).findOrdersByAdminFilter(eq(filter), pageable.capture());
        assertThat(pageable.getValue()).isEqualTo(PageRequest.of(2, 20,
                Sort.by(Sort.Order.asc("total"), Sort.Order.asc("id"))));
        assertThat(page.page()).isEqualTo(2);
        assertThat(page.size()).isEqualTo(20);
        assertThat(page.totalItems()).isEqualTo(41);
        assertThat(page.totalPages()).isEqualTo(3);
        assertThat(page.items()).singleElement().satisfies(summary -> {
            assertThat(summary.orderNumber()).isEqualTo(ORDER_NUMBER);
            assertThat(summary.itemCount()).isEqualTo(3);
        });
    }

    @Test
    void listWithoutFiltersUsesAnEmptyFilterAndTheNewestSort() {
        AdminOrderFilter noFilter = new AdminOrderFilter(null, null, null, null, null);
        when(orderRepository.findOrdersByAdminFilter(eq(noFilter), any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<>(List.of(), invocation.getArgument(1), 0));

        PageResponse<AdminOrderSummaryResponse> page = adminOrderService.listOrders(null, null, null, null, null, 0,
                20, "newest");

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(orderRepository).findOrdersByAdminFilter(eq(noFilter), pageable.capture());
        assertThat(pageable.getValue().getSort())
                .isEqualTo(Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        assertThat(page.items()).isEmpty();
        assertThat(page.totalPages()).isZero();
    }
}
