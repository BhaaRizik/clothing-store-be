package com.clothingstore.clothing_store_be.service.payment;

import com.clothingstore.clothing_store_be.mapper.common.MoneyMapperImpl;
import com.clothingstore.clothing_store_be.mapper.payment.PaymentMapperImpl;
import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import com.clothingstore.clothing_store_be.model.order.IssuedOrder;
import com.clothingstore.clothing_store_be.model.order.Order;
import com.clothingstore.clothing_store_be.model.order.OrderContact;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillment;
import com.clothingstore.clothing_store_be.model.order.OrderItem;
import com.clothingstore.clothing_store_be.model.order.OrderPaymentStatus;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPayment;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPaymentStatus;
import com.clothingstore.clothing_store_be.model.payment.PaymentOutcome;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentDetails;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentStatus;
import com.clothingstore.clothing_store_be.repository.cart.CartRepository;
import com.clothingstore.clothing_store_be.repository.payment.CheckoutPaymentRepository;
import com.clothingstore.clothing_store_be.repository.product.ProductVariantRepository;
import com.clothingstore.clothing_store_be.service.order.OrderService;
import com.clothingstore.clothing_store_be.service.payment.confirmation.CompletePaymentStep;
import com.clothingstore.clothing_store_be.service.payment.confirmation.CreateOrderStep;
import com.clothingstore.clothing_store_be.service.payment.confirmation.FindExistingOrderStep;
import com.clothingstore.clothing_store_be.service.payment.confirmation.LatePaymentOutcomeHandler;
import com.clothingstore.clothing_store_be.service.payment.confirmation.OrderPlacementSaga;
import com.clothingstore.clothing_store_be.service.payment.confirmation.ReserveStockStep;
import com.clothingstore.clothing_store_be.service.payment.confirmation.VerifyProviderPaymentStep;
import com.clothingstore.clothing_store_be.service.product.StockReservationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentConfirmationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");
    private static final String PAYMENT_ID = "3f2b8c1e-9a4d-4e7b-8c2a-1d5e6f7a8b9c";
    private static final String CART_ID = "11111111-2222-4333-8444-555555555555";
    private static final String PROVIDER_PAYMENT_ID = "mock_abc";
    private static final OrderItem SHIRT = item("650000000000000000000c01", 2);
    private static final OrderItem JEANS = item("650000000000000000000c02", 1);

    @Mock
    private CheckoutPaymentRepository checkoutPaymentRepository;
    @Mock
    private ProductVariantRepository productVariantRepository;
    @Mock
    private CartRepository cartRepository;
    @Mock
    private PaymentGateway paymentGateway;
    @Mock
    private OrderService orderService;

    private PaymentConfirmationService confirmationService;

    @BeforeEach
    void createService() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        StockReservationService stockReservationService = new StockReservationService(productVariantRepository, clock);
        OrderPlacementSaga orderPlacementSaga = new OrderPlacementSaga(
                new VerifyProviderPaymentStep(paymentGateway),
                new FindExistingOrderStep(orderService),
                new ReserveStockStep(stockReservationService),
                new CreateOrderStep(orderService, stockReservationService),
                new CompletePaymentStep(checkoutPaymentRepository, cartRepository, clock),
                checkoutPaymentRepository, paymentGateway, clock);
        confirmationService = new PaymentConfirmationService(checkoutPaymentRepository, orderPlacementSaga,
                new LatePaymentOutcomeHandler(checkoutPaymentRepository, paymentGateway, clock),
                new PaymentMapperImpl(new MoneyMapperImpl()), clock);
    }

    private static OrderItem item(String variantId, int quantity) {
        return new OrderItem("650000000000000000000b01", variantId, "SKU-" + variantId, Map.of("en", "Shirt"), "shirt",
                null, "M", null, quantity, new BigDecimal("40.00"), new BigDecimal("40.00").multiply(BigDecimal.valueOf(quantity)));
    }

    private static CheckoutPayment payment(CheckoutPaymentStatus status) {
        return new CheckoutPayment(PAYMENT_ID, CART_ID, null, status, "mock", PROVIDER_PAYMENT_ID, "redirect", "hash",
                new OrderContact("Dana Levi", "dana@example.com", "0501234567"),
                new OrderFulfillment(FulfillmentMethod.PICKUP, null, new BigDecimal("0.00"), Map.of()),
                List.of(SHIRT, JEANS), new BigDecimal("120.00"), new BigDecimal("0.00"), new BigDecimal("120.00"), "ILS",
                NOW.plusSeconds(600), null, null, null, NOW, NOW, 0L);
    }

    private static Order order() {
        return new Order("670000000000000000000d01", "CS-20261204-ABCDEF", PAYMENT_ID, null, null, null, List.of(SHIRT, JEANS),
                new BigDecimal("120.00"), new BigDecimal("0.00"), new BigDecimal("0.00"), new BigDecimal("120.00"), "ILS",
                OrderPaymentStatus.PAID, null, "mock", PROVIDER_PAYMENT_ID, "order-hash", NOW, NOW, 0L);
    }

    private void givenProviderReports(ProviderPaymentStatus status, String amount, String currency) {
        when(paymentGateway.fetchPaymentDetails(PROVIDER_PAYMENT_ID))
                .thenReturn(Optional.of(new ProviderPaymentDetails(status, new BigDecimal(amount), currency)));
    }

    private void givenSuccessfulConfirmationUpToOrderCreation() {
        givenPendingPaymentClaimedAs(CheckoutPaymentStatus.CONFIRMING);
        givenProviderReports(ProviderPaymentStatus.SUCCEEDED, "120.00", "ILS");
        when(orderService.findOrderForCheckoutPayment(PAYMENT_ID)).thenReturn(Optional.empty());
        when(productVariantRepository.decrementStockIfAvailable(anyString(), anyInt(), eq(NOW))).thenReturn(true);
    }

    private void givenPendingPaymentClaimedAs(CheckoutPaymentStatus claimedStatus) {
        when(checkoutPaymentRepository.findByProviderPaymentId(PROVIDER_PAYMENT_ID))
                .thenReturn(Optional.of(payment(CheckoutPaymentStatus.PENDING)));
        when(checkoutPaymentRepository.transitionStatus(PAYMENT_ID, CheckoutPaymentStatus.PENDING, claimedStatus, NOW))
                .thenReturn(Optional.of(payment(claimedStatus)));
    }

    @Test
    void successCreatesOrderDecrementsStockAndDeletesCart() {
        givenPendingPaymentClaimedAs(CheckoutPaymentStatus.CONFIRMING);
        givenProviderReports(ProviderPaymentStatus.SUCCEEDED, "120.00", "ILS");
        when(orderService.findOrderForCheckoutPayment(PAYMENT_ID)).thenReturn(Optional.empty());
        when(productVariantRepository.decrementStockIfAvailable(anyString(), anyInt(), eq(NOW))).thenReturn(true);
        when(orderService.createOrder(any(CheckoutPayment.class)))
                .thenReturn(new IssuedOrder(order(), Optional.of("order-token")));

        confirmationService.applyPaymentOutcome(PROVIDER_PAYMENT_ID, PaymentOutcome.SUCCEEDED);

        verify(productVariantRepository).decrementStockIfAvailable(SHIRT.variantId(), 2, NOW);
        verify(productVariantRepository).decrementStockIfAvailable(JEANS.variantId(), 1, NOW);
        verify(productVariantRepository, never()).restoreStock(anyString(), anyInt(), any());
        verify(checkoutPaymentRepository).markSucceeded(PAYMENT_ID, "670000000000000000000d01", "CS-20261204-ABCDEF",
                "order-token", NOW);
        verify(cartRepository).deleteById(CART_ID);
        verify(paymentGateway, never()).refundPayment(anyString());
    }

    @ParameterizedTest
    @CsvSource({"FAILED,FAILED", "CANCELLED,CANCELLED"})
    void failureOrCancellationOnlyRecordsTheStatus(PaymentOutcome outcome, CheckoutPaymentStatus expectedStatus) {
        givenPendingPaymentClaimedAs(expectedStatus);

        confirmationService.applyPaymentOutcome(PROVIDER_PAYMENT_ID, outcome);

        verify(checkoutPaymentRepository).transitionStatus(PAYMENT_ID, CheckoutPaymentStatus.PENDING, expectedStatus, NOW);
        verifyNoInteractions(productVariantRepository, cartRepository, orderService, paymentGateway);
    }

    @Test
    void duplicateEventForAlreadyClaimedPaymentIsIgnored() {
        when(checkoutPaymentRepository.findByProviderPaymentId(PROVIDER_PAYMENT_ID))
                .thenReturn(Optional.of(payment(CheckoutPaymentStatus.SUCCEEDED)));
        when(checkoutPaymentRepository.findById(PAYMENT_ID))
                .thenReturn(Optional.of(payment(CheckoutPaymentStatus.SUCCEEDED)));
        when(checkoutPaymentRepository.transitionStatus(PAYMENT_ID, CheckoutPaymentStatus.PENDING,
                CheckoutPaymentStatus.CONFIRMING, NOW)).thenReturn(Optional.empty());

        confirmationService.applyPaymentOutcome(PROVIDER_PAYMENT_ID, PaymentOutcome.SUCCEEDED);

        verifyNoInteractions(productVariantRepository, cartRepository, orderService, paymentGateway);
        verify(checkoutPaymentRepository, never()).markSucceeded(any(), any(), any(), any(), any());
    }

    @Test
    void unknownProviderPaymentIsIgnored() {
        when(checkoutPaymentRepository.findByProviderPaymentId("mock_unknown")).thenReturn(Optional.empty());

        confirmationService.applyPaymentOutcome("mock_unknown", PaymentOutcome.SUCCEEDED);

        verify(checkoutPaymentRepository, never()).transitionStatus(any(), any(), any(), any());
        verifyNoInteractions(productVariantRepository, cartRepository, orderService, paymentGateway);
    }

    @Test
    void stockShortfallRestoresReservedLinesRefundsAndMarksRefunded() {
        givenPendingPaymentClaimedAs(CheckoutPaymentStatus.CONFIRMING);
        givenProviderReports(ProviderPaymentStatus.SUCCEEDED, "120.00", "ILS");
        when(orderService.findOrderForCheckoutPayment(PAYMENT_ID)).thenReturn(Optional.empty());
        when(productVariantRepository.decrementStockIfAvailable(SHIRT.variantId(), 2, NOW)).thenReturn(true);
        when(productVariantRepository.decrementStockIfAvailable(JEANS.variantId(), 1, NOW)).thenReturn(false);

        confirmationService.applyPaymentOutcome(PROVIDER_PAYMENT_ID, PaymentOutcome.SUCCEEDED);

        verify(productVariantRepository).restoreStock(SHIRT.variantId(), 2, NOW);
        verify(productVariantRepository, never()).restoreStock(eq(JEANS.variantId()), anyInt(), any());
        verify(paymentGateway).refundPayment(PROVIDER_PAYMENT_ID);
        verify(checkoutPaymentRepository).transitionStatus(PAYMENT_ID, CheckoutPaymentStatus.CONFIRMING,
                CheckoutPaymentStatus.REFUNDED, NOW);
        verify(orderService, never()).createOrder(any());
        verifyNoInteractions(cartRepository);
    }

    @Test
    void successNotConfirmedByProviderReturnsPaymentToPending() {
        givenPendingPaymentClaimedAs(CheckoutPaymentStatus.CONFIRMING);
        givenProviderReports(ProviderPaymentStatus.PENDING, "120.00", "ILS");

        confirmationService.applyPaymentOutcome(PROVIDER_PAYMENT_ID, PaymentOutcome.SUCCEEDED);

        verify(checkoutPaymentRepository).transitionStatus(PAYMENT_ID, CheckoutPaymentStatus.CONFIRMING,
                CheckoutPaymentStatus.PENDING, NOW);
        verifyNoInteractions(productVariantRepository, cartRepository, orderService);
    }

    @Test
    void existingOrderForThePaymentIsReusedWithoutTouchingStock() {
        givenPendingPaymentClaimedAs(CheckoutPaymentStatus.CONFIRMING);
        givenProviderReports(ProviderPaymentStatus.SUCCEEDED, "120.00", "ILS");
        when(orderService.findOrderForCheckoutPayment(PAYMENT_ID)).thenReturn(Optional.of(order()));

        confirmationService.applyPaymentOutcome(PROVIDER_PAYMENT_ID, PaymentOutcome.SUCCEEDED);

        verify(orderService, never()).createOrder(any());
        verifyNoInteractions(productVariantRepository);
        verify(checkoutPaymentRepository).markSucceeded(PAYMENT_ID, "670000000000000000000d01", "CS-20261204-ABCDEF",
                null, NOW);
    }

    @Test
    void concurrentOrderInsertReleasesTheStockItReserved() {
        givenPendingPaymentClaimedAs(CheckoutPaymentStatus.CONFIRMING);
        givenProviderReports(ProviderPaymentStatus.SUCCEEDED, "120.00", "ILS");
        when(orderService.findOrderForCheckoutPayment(PAYMENT_ID)).thenReturn(Optional.empty());
        when(productVariantRepository.decrementStockIfAvailable(anyString(), anyInt(), eq(NOW))).thenReturn(true);
        when(orderService.createOrder(any(CheckoutPayment.class))).thenReturn(new IssuedOrder(order(), Optional.empty()));

        confirmationService.applyPaymentOutcome(PROVIDER_PAYMENT_ID, PaymentOutcome.SUCCEEDED);

        verify(productVariantRepository).restoreStock(SHIRT.variantId(), 2, NOW);
        verify(productVariantRepository).restoreStock(JEANS.variantId(), 1, NOW);
    }

    @ParameterizedTest
    @CsvSource({"119.99,ILS", "120.01,ILS", "120.00,USD"})
    void providerAmountOrCurrencyDifferentFromTheCheckoutTotalIsNotConfirmed(String amount, String currency) {
        givenPendingPaymentClaimedAs(CheckoutPaymentStatus.CONFIRMING);
        givenProviderReports(ProviderPaymentStatus.SUCCEEDED, amount, currency);

        confirmationService.applyPaymentOutcome(PROVIDER_PAYMENT_ID, PaymentOutcome.SUCCEEDED);

        verify(checkoutPaymentRepository).transitionStatus(PAYMENT_ID, CheckoutPaymentStatus.CONFIRMING,
                CheckoutPaymentStatus.PENDING, NOW);
        verifyNoInteractions(productVariantRepository, cartRepository, orderService);
        verify(checkoutPaymentRepository, never()).markSucceeded(any(), any(), any(), any(), any());
    }

    @Test
    void equalAmountWithDifferentScaleIsConfirmed() {
        givenSuccessfulConfirmationUpToOrderCreation();
        givenProviderReports(ProviderPaymentStatus.SUCCEEDED, "120", "ILS");
        when(orderService.createOrder(any(CheckoutPayment.class)))
                .thenReturn(new IssuedOrder(order(), Optional.of("order-token")));

        confirmationService.applyPaymentOutcome(PROVIDER_PAYMENT_ID, PaymentOutcome.SUCCEEDED);

        verify(checkoutPaymentRepository).markSucceeded(PAYMENT_ID, "670000000000000000000d01", "CS-20261204-ABCDEF",
                "order-token", NOW);
    }

    @Test
    void unknownPaymentAtTheProviderIsNotConfirmed() {
        givenPendingPaymentClaimedAs(CheckoutPaymentStatus.CONFIRMING);
        when(paymentGateway.fetchPaymentDetails(PROVIDER_PAYMENT_ID)).thenReturn(Optional.empty());

        confirmationService.applyPaymentOutcome(PROVIDER_PAYMENT_ID, PaymentOutcome.SUCCEEDED);

        verify(checkoutPaymentRepository).transitionStatus(PAYMENT_ID, CheckoutPaymentStatus.CONFIRMING,
                CheckoutPaymentStatus.PENDING, NOW);
        verifyNoInteractions(productVariantRepository, orderService);
    }

    @ParameterizedTest
    @CsvSource({"EXPIRED", "FAILED", "CANCELLED"})
    void successArrivingAfterThePaymentClosedIsRefunded(CheckoutPaymentStatus closedStatus) {
        when(checkoutPaymentRepository.findByProviderPaymentId(PROVIDER_PAYMENT_ID))
                .thenReturn(Optional.of(payment(closedStatus)));
        when(checkoutPaymentRepository.transitionStatus(PAYMENT_ID, CheckoutPaymentStatus.PENDING,
                CheckoutPaymentStatus.CONFIRMING, NOW)).thenReturn(Optional.empty());
        when(checkoutPaymentRepository.findById(PAYMENT_ID)).thenReturn(Optional.of(payment(closedStatus)));
        givenProviderReports(ProviderPaymentStatus.SUCCEEDED, "120.00", "ILS");
        when(checkoutPaymentRepository.transitionStatus(PAYMENT_ID, closedStatus, CheckoutPaymentStatus.REFUNDED, NOW))
                .thenReturn(Optional.of(payment(CheckoutPaymentStatus.REFUNDED)));

        confirmationService.applyPaymentOutcome(PROVIDER_PAYMENT_ID, PaymentOutcome.SUCCEEDED);

        verify(paymentGateway).refundPayment(PROVIDER_PAYMENT_ID);
        verify(checkoutPaymentRepository).transitionStatus(PAYMENT_ID, closedStatus, CheckoutPaymentStatus.REFUNDED, NOW);
        verifyNoInteractions(productVariantRepository, cartRepository, orderService);
    }

    @Test
    void lateSuccessNotConfirmedByTheProviderIsNotRefunded() {
        when(checkoutPaymentRepository.findByProviderPaymentId(PROVIDER_PAYMENT_ID))
                .thenReturn(Optional.of(payment(CheckoutPaymentStatus.EXPIRED)));
        when(checkoutPaymentRepository.transitionStatus(PAYMENT_ID, CheckoutPaymentStatus.PENDING,
                CheckoutPaymentStatus.CONFIRMING, NOW)).thenReturn(Optional.empty());
        when(checkoutPaymentRepository.findById(PAYMENT_ID))
                .thenReturn(Optional.of(payment(CheckoutPaymentStatus.EXPIRED)));
        givenProviderReports(ProviderPaymentStatus.CANCELLED, "120.00", "ILS");

        confirmationService.applyPaymentOutcome(PROVIDER_PAYMENT_ID, PaymentOutcome.SUCCEEDED);

        verify(paymentGateway, never()).refundPayment(anyString());
        verify(checkoutPaymentRepository, never()).transitionStatus(PAYMENT_ID, CheckoutPaymentStatus.EXPIRED,
                CheckoutPaymentStatus.REFUNDED, NOW);
    }

    @Test
    void lateFailureForAClosedPaymentIsIgnored() {
        when(checkoutPaymentRepository.findByProviderPaymentId(PROVIDER_PAYMENT_ID))
                .thenReturn(Optional.of(payment(CheckoutPaymentStatus.EXPIRED)));
        when(checkoutPaymentRepository.transitionStatus(PAYMENT_ID, CheckoutPaymentStatus.PENDING,
                CheckoutPaymentStatus.FAILED, NOW)).thenReturn(Optional.empty());
        when(checkoutPaymentRepository.findById(PAYMENT_ID))
                .thenReturn(Optional.of(payment(CheckoutPaymentStatus.EXPIRED)));

        confirmationService.applyPaymentOutcome(PROVIDER_PAYMENT_ID, PaymentOutcome.FAILED);

        verifyNoInteractions(paymentGateway, productVariantRepository, orderService, cartRepository);
    }

    @Test
    void orderCreationFailureReleasesStockReturnsToPendingAndPropagates() {
        givenSuccessfulConfirmationUpToOrderCreation();
        IllegalStateException failure = new IllegalStateException("insert failed");
        when(orderService.createOrder(any(CheckoutPayment.class))).thenThrow(failure);

        assertThatThrownBy(() -> confirmationService.applyPaymentOutcome(PROVIDER_PAYMENT_ID, PaymentOutcome.SUCCEEDED))
                .isSameAs(failure);

        verify(productVariantRepository).restoreStock(SHIRT.variantId(), 2, NOW);
        verify(productVariantRepository).restoreStock(JEANS.variantId(), 1, NOW);
        verify(checkoutPaymentRepository).transitionStatus(PAYMENT_ID, CheckoutPaymentStatus.CONFIRMING,
                CheckoutPaymentStatus.PENDING, NOW);
        verify(checkoutPaymentRepository, never()).markSucceeded(any(), any(), any(), any(), any());
        verifyNoInteractions(cartRepository);
    }

    @Test
    void completionFailureAfterTheOrderExistsKeepsStockAndReturnsToPending() {
        givenSuccessfulConfirmationUpToOrderCreation();
        when(orderService.createOrder(any(CheckoutPayment.class)))
                .thenReturn(new IssuedOrder(order(), Optional.of("order-token")));
        IllegalStateException failure = new IllegalStateException("update failed");
        when(checkoutPaymentRepository.markSucceeded(any(), any(), any(), any(), any())).thenThrow(failure);

        assertThatThrownBy(() -> confirmationService.applyPaymentOutcome(PROVIDER_PAYMENT_ID, PaymentOutcome.SUCCEEDED))
                .isSameAs(failure);

        verify(productVariantRepository, never()).restoreStock(anyString(), anyInt(), any());
        verify(checkoutPaymentRepository).transitionStatus(PAYMENT_ID, CheckoutPaymentStatus.CONFIRMING,
                CheckoutPaymentStatus.PENDING, NOW);
        verifyNoInteractions(cartRepository);
    }

    @Test
    void refundFailureOnStockShortfallReturnsToPendingForRetry() {
        givenPendingPaymentClaimedAs(CheckoutPaymentStatus.CONFIRMING);
        givenProviderReports(ProviderPaymentStatus.SUCCEEDED, "120.00", "ILS");
        when(orderService.findOrderForCheckoutPayment(PAYMENT_ID)).thenReturn(Optional.empty());
        when(productVariantRepository.decrementStockIfAvailable(SHIRT.variantId(), 2, NOW)).thenReturn(false);
        IllegalStateException failure = new IllegalStateException("provider down");
        doThrow(failure).when(paymentGateway).refundPayment(PROVIDER_PAYMENT_ID);

        assertThatThrownBy(() -> confirmationService.applyPaymentOutcome(PROVIDER_PAYMENT_ID, PaymentOutcome.SUCCEEDED))
                .isSameAs(failure);

        verify(checkoutPaymentRepository).transitionStatus(PAYMENT_ID, CheckoutPaymentStatus.CONFIRMING,
                CheckoutPaymentStatus.PENDING, NOW);
        verify(checkoutPaymentRepository, never()).transitionStatus(PAYMENT_ID, CheckoutPaymentStatus.CONFIRMING,
                CheckoutPaymentStatus.REFUNDED, NOW);
    }
}
