package com.clothingstore.clothing_store_be.mapper.account;

import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.dto.account.CustomerOrderSummaryResponse;
import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.dto.common.PageResponse;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapperImpl;
import com.clothingstore.clothing_store_be.model.order.Order;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import com.clothingstore.clothing_store_be.model.order.OrderItem;
import com.clothingstore.clothing_store_be.model.order.OrderPaymentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CustomerOrderMapperTest {

    private static final Instant CREATED_AT = Instant.parse("2026-12-04T10:00:00Z");

    private final CustomerOrderMapper customerOrderMapper = new CustomerOrderMapperImpl(new MoneyMapperImpl());
    private final StoreProperties storeProperties = new StoreProperties("ILS");

    private static OrderItem item(int quantity) {
        return new OrderItem("650000000000000000000b01", "650000000000000000000c01", "SKU", Map.of("en", "Shirt"),
                "shirt", null, "M", null, quantity, new BigDecimal("40.00"),
                new BigDecimal("40.00").multiply(BigDecimal.valueOf(quantity)));
    }

    private static Order order(String orderNumber, List<OrderItem> items) {
        return new Order("670000000000000000000d01", orderNumber, "payment", "650000000000000000000002", null, null,
                items, new BigDecimal("120"), new BigDecimal("0.00"), new BigDecimal("0.00"), new BigDecimal("120"), "ILS",
                OrderPaymentStatus.PAID, OrderFulfillmentStatus.NEW, "mock", "mock_1", "hash", CREATED_AT, CREATED_AT, 0L);
    }

    @Test
    void summaryCountsTheQuantitiesOfAllLinesAndFormatsTheTotal() {
        CustomerOrderSummaryResponse summary = customerOrderMapper.toCustomerOrderSummaryResponse(
                order("CS-20261204-ABCDEF", List.of(item(2), item(1))), storeProperties);

        assertThat(summary).isEqualTo(new CustomerOrderSummaryResponse("CS-20261204-ABCDEF", CREATED_AT,
                new Money("120.00", "ILS"), 3, OrderPaymentStatus.PAID, OrderFulfillmentStatus.NEW));
    }

    @Test
    void missingItemsCountAsZero() {
        assertThat(customerOrderMapper.toCustomerOrderSummaryResponse(order("CS-20261204-ABCDEF", null), storeProperties)
                .itemCount()).isZero();
    }

    @Test
    void pageKeepsTheOrderAndPaginationMetadata() {
        PageResponse<CustomerOrderSummaryResponse> page = customerOrderMapper.toCustomerOrderSummaryPageResponse(
                new PageImpl<>(List.of(order("CS-20261204-AAAAAA", List.of(item(1))),
                        order("CS-20261204-BBBBBB", List.of(item(4)))), PageRequest.of(1, 2), 5), storeProperties);

        assertThat(page.items()).extracting(CustomerOrderSummaryResponse::orderNumber)
                .containsExactly("CS-20261204-AAAAAA", "CS-20261204-BBBBBB");
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(2);
        assertThat(page.totalItems()).isEqualTo(5);
        assertThat(page.totalPages()).isEqualTo(3);
    }
}
