package com.clothingstore.clothing_store_be.service.account;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.dto.order.OrderResponse;
import com.clothingstore.clothing_store_be.exception.auth.AuthenticationRequiredException;
import com.clothingstore.clothing_store_be.exception.order.OrderNotFoundException;
import com.clothingstore.clothing_store_be.mapper.account.CustomerOrderMapperImpl;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapperImpl;
import com.clothingstore.clothing_store_be.mapper.order.OrderMapper;
import com.clothingstore.clothing_store_be.model.order.Order;
import com.clothingstore.clothing_store_be.repository.order.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerOrderServiceTest {

    private static final String CUSTOMER_ID = "650000000000000000000002";
    private static final String ORDER_NUMBER = "CS-20261204-ABCDEF";

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderMapper orderMapper;

    private final StoreProperties storeProperties = new StoreProperties("ILS");
    private final I18nProperties i18nProperties = mock(I18nProperties.class);

    private CustomerOrderService customerOrderService;

    @BeforeEach
    void createService() {
        customerOrderService = new CustomerOrderService(orderRepository, new CustomerOrderMapperImpl(new MoneyMapperImpl()),
                orderMapper, storeProperties, i18nProperties);
    }

    @Test
    void listsOnlyTheCustomersOrdersNewestFirstWithTheRequestedPage() {
        when(orderRepository.findByCustomerId(eq(CUSTOMER_ID), any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<Order>(List.of(), invocation.getArgument(1), 0));

        assertThat(customerOrderService.listCustomerOrders(CUSTOMER_ID, 2, 5).items()).isEmpty();

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(orderRepository).findByCustomerId(eq(CUSTOMER_ID), pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isEqualTo(2);
        assertThat(pageable.getValue().getPageSize()).isEqualTo(5);
        assertThat(pageable.getValue().getSort())
                .isEqualTo(Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
    }

    @Test
    void returnsAnOrderOwnedByTheCustomer() {
        Order order = mock(Order.class);
        OrderResponse response = mock(OrderResponse.class);
        when(orderRepository.findByOrderNumberAndCustomerId(ORDER_NUMBER, CUSTOMER_ID)).thenReturn(Optional.of(order));
        when(orderMapper.toOrderResponse(order, storeProperties, Locale.ENGLISH, i18nProperties)).thenReturn(response);

        assertThat(customerOrderService.getCustomerOrder(CUSTOMER_ID, ORDER_NUMBER, Locale.ENGLISH)).isSameAs(response);
    }

    @Test
    void orderOfAnotherCustomerOrAGuestIsNotFound() {
        when(orderRepository.findByOrderNumberAndCustomerId(ORDER_NUMBER, CUSTOMER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerOrderService.getCustomerOrder(CUSTOMER_ID, ORDER_NUMBER, Locale.ENGLISH))
                .isInstanceOf(OrderNotFoundException.class);
    }

    @Test
    void malformedOrderNumberIsNotFoundWithoutQuerying() {
        assertThatThrownBy(() -> customerOrderService.getCustomerOrder(CUSTOMER_ID, "not-an-order", Locale.ENGLISH))
                .isInstanceOf(OrderNotFoundException.class);

        verifyNoInteractions(orderRepository, orderMapper);
    }

    @Test
    void listingWithoutACustomerIdRequiresAuthenticationWithoutQuerying() {
        for (String missingCustomerId : Arrays.asList(null, "", "   ")) {
            assertThatThrownBy(() -> customerOrderService.listCustomerOrders(missingCustomerId, 0, 20))
                    .isInstanceOf(AuthenticationRequiredException.class);
        }

        verifyNoInteractions(orderRepository);
    }
}
