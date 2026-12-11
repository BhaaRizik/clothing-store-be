package com.clothingstore.clothing_store_be.mapper.order;

import com.clothingstore.clothing_store_be.AdminOrderTestDocuments;
import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.dto.common.ImageResponse;
import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderContactResponse;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderDetailsResponse;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderItemResponse;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderPaymentResponse;
import com.clothingstore.clothing_store_be.dto.order.AdminOrderSummaryResponse;
import com.clothingstore.clothing_store_be.dto.product.ProductColorResponse;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapperImpl;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapperImpl;
import com.clothingstore.clothing_store_be.mapper.product.ProductVariantMapperImpl;
import com.clothingstore.clothing_store_be.model.order.AdminOrderFilter;
import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import com.clothingstore.clothing_store_be.model.order.Order;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import com.clothingstore.clothing_store_be.model.order.OrderPaymentStatus;
import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class AdminOrderMapperTest {

    private static final StoreProperties STORE = new StoreProperties("ILS");
    private static final Locale HEBREW = Locale.of("he");
    private static final I18nProperties I18N = new I18nProperties(List.of(HEBREW, Locale.ENGLISH), Locale.ENGLISH);
    private static final Instant CREATED_AT = Instant.parse("2026-12-04T10:00:00Z");
    private static final String ORDER_NUMBER = "CS-20261204-ABCDEF";

    private final LocalizedTextMapperImpl localizedTextMapper = new LocalizedTextMapperImpl();
    private final MoneyMapperImpl moneyMapper = new MoneyMapperImpl();
    private final ProductVariantMapperImpl productVariantMapper = new ProductVariantMapperImpl(localizedTextMapper);
    private final AdminOrderMapper adminOrderMapper = new AdminOrderMapperImpl(moneyMapper, localizedTextMapper,
            productVariantMapper, new OrderMapperImpl(moneyMapper, localizedTextMapper, productVariantMapper));

    @Test
    void summaryHasTheContactNameOnlyAndSumsItemQuantities() {
        Order order = AdminOrderTestDocuments.order(ORDER_NUMBER, FulfillmentMethod.DELIVERY,
                OrderFulfillmentStatus.SHIPPED, CREATED_AT, "130.00", 2L);

        AdminOrderSummaryResponse summary = adminOrderMapper.toAdminOrderSummaryResponse(order, STORE);

        assertThat(summary).isEqualTo(new AdminOrderSummaryResponse(ORDER_NUMBER, CREATED_AT, "Dana Levi",
                FulfillmentMethod.DELIVERY, 3, new Money("130.00", "ILS"), OrderPaymentStatus.PAID,
                OrderFulfillmentStatus.SHIPPED));
    }

    @Test
    void itemCountIsZeroWithoutItems() {
        assertThat(adminOrderMapper.sumItemQuantities(null)).isZero();
        assertThat(adminOrderMapper.sumItemQuantities(List.of())).isZero();
    }

    @Test
    void detailsCarryContactFulfillmentSnapshotsTotalsPaymentAndNextStatusesInTheRequestedLanguage() {
        Order order = AdminOrderTestDocuments.order(ORDER_NUMBER, FulfillmentMethod.PICKUP,
                OrderFulfillmentStatus.PROCESSING, CREATED_AT, "100.00", 5L);

        AdminOrderDetailsResponse details = adminOrderMapper.toAdminOrderDetailsResponse(order,
                List.of(OrderFulfillmentStatus.READY_FOR_PICKUP), STORE, HEBREW, I18N);

        assertThat(details.orderNumber()).isEqualTo(ORDER_NUMBER);
        assertThat(details.createdAt()).isEqualTo(CREATED_AT);
        assertThat(details.updatedAt()).isEqualTo(CREATED_AT);
        assertThat(details.version()).isEqualTo(5);
        assertThat(details.contact()).isEqualTo(new AdminOrderContactResponse("Dana Levi", "dana@example.test",
                "+972501234567"));
        assertThat(details.fulfillment().method()).isEqualTo(FulfillmentMethod.PICKUP);
        assertThat(details.fulfillment().address()).isNull();
        assertThat(details.fulfillment().pickupInstructions()).isEqualTo("איסוף משרונה");
        assertThat(details.items()).containsExactly(
                new AdminOrderItemResponse(AdminOrderTestDocuments.SHIRT_VARIANT_ID,
                        AdminOrderTestDocuments.SHIRT_PRODUCT_ID, "oxford-shirt", "חולצת אוקספורד", "SHIRT-M-BLUE",
                        new ImageResponse("/img/shirt-blue.svg", "חולצה כחולה"), "M",
                        new ProductColorResponse("blue", "כחול", "#0000FF"), 2, new Money("40.00", "ILS"),
                        new Money("80.00", "ILS")),
                new AdminOrderItemResponse(AdminOrderTestDocuments.SCARF_VARIANT_ID,
                        AdminOrderTestDocuments.SCARF_PRODUCT_ID, "wool-scarf", "Wool Scarf", "SCARF-OS-RED",
                        new ImageResponse("/img/scarf-red.svg", "Red scarf"), "ONE",
                        new ProductColorResponse("red", "Red", "#FF0000"), 1, new Money("20.00", "ILS"),
                        new Money("20.00", "ILS")));
        assertThat(details.subtotal()).isEqualTo(new Money("100.00", "ILS"));
        assertThat(details.discountTotal()).isEqualTo(new Money("0.00", "ILS"));
        assertThat(details.deliveryFee()).isEqualTo(new Money("0.00", "ILS"));
        assertThat(details.total()).isEqualTo(new Money("100.00", "ILS"));
        assertThat(details.paymentStatus()).isEqualTo(OrderPaymentStatus.PAID);
        assertThat(details.fulfillmentStatus()).isEqualTo(OrderFulfillmentStatus.PROCESSING);
        assertThat(details.payment()).isEqualTo(new AdminOrderPaymentResponse("mock", "mock-payment-" + ORDER_NUMBER));
        assertThat(details.allowedNextStatuses()).containsExactly(OrderFulfillmentStatus.READY_FOR_PICKUP);
    }

    @Test
    void deliveryDetailsCarryTheAddressAndAnEmptyNextStatusListWhenFinal() {
        Order order = AdminOrderTestDocuments.order(ORDER_NUMBER, FulfillmentMethod.DELIVERY,
                OrderFulfillmentStatus.DELIVERED, CREATED_AT, "130.00", 3L);

        AdminOrderDetailsResponse details = adminOrderMapper.toAdminOrderDetailsResponse(order, List.of(), STORE,
                Locale.ENGLISH, I18N);

        assertThat(details.fulfillment().address().city()).isEqualTo("Tel Aviv");
        assertThat(details.fulfillment().pickupInstructions()).isNull();
        assertThat(details.deliveryFee()).isEqualTo(new Money("30.00", "ILS"));
        assertThat(details.items().getFirst().productName()).isEqualTo("Oxford Shirt");
        assertThat(details.allowedNextStatuses()).isEmpty();
    }

    @Test
    void responsesNeverDeclareInternalOrderFields() {
        List<String> internalFields = List.of("id", "checkoutPaymentId", "accessTokenHash", "currency");
        for (Class<?> responseType : List.of(AdminOrderSummaryResponse.class, AdminOrderDetailsResponse.class,
                AdminOrderPaymentResponse.class, AdminOrderContactResponse.class, AdminOrderItemResponse.class)) {
            assertThat(Arrays.stream(responseType.getRecordComponents()).map(RecordComponent::getName))
                    .as(responseType.getSimpleName())
                    .doesNotContainAnyElementsOf(internalFields);
        }
    }

    @Test
    void filterIsCreatedEvenWithoutAnyCriteria() {
        assertThat(adminOrderMapper.toAdminOrderFilter(null, null, null, null, null))
                .isEqualTo(new AdminOrderFilter(null, null, null, null, null));
        Instant from = Instant.parse("2026-12-01T00:00:00Z");
        Instant to = Instant.parse("2026-12-08T00:00:00Z");
        assertThat(adminOrderMapper.toAdminOrderFilter(OrderFulfillmentStatus.NEW, FulfillmentMethod.PICKUP,
                ORDER_NUMBER, from, to))
                .isEqualTo(new AdminOrderFilter(OrderFulfillmentStatus.NEW, FulfillmentMethod.PICKUP, ORDER_NUMBER,
                        from, to));
    }
}
