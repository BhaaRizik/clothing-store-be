package com.clothingstore.clothing_store_be.service.checkout;

import com.clothingstore.clothing_store_be.config.CheckoutProperties;
import com.clothingstore.clothing_store_be.config.FulfillmentMethodProperties;
import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.MockPaymentProperties;
import com.clothingstore.clothing_store_be.config.PaymentProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutAddressRequest;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutContactRequest;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutOptionsResponse;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutPaymentResponse;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutPaymentStatusResponse;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutQuoteRequest;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutQuoteResponse;
import com.clothingstore.clothing_store_be.dto.checkout.ClientPaymentStatus;
import com.clothingstore.clothing_store_be.dto.checkout.StartCheckoutPaymentRequest;
import com.clothingstore.clothing_store_be.dto.checkout.UnavailableCheckoutItemResponse;
import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.dto.common.MoneyRequest;
import com.clothingstore.clothing_store_be.exception.checkout.CartEmptyException;
import com.clothingstore.clothing_store_be.exception.checkout.CheckoutItemsUnavailableException;
import com.clothingstore.clothing_store_be.exception.checkout.CheckoutTotalChangedException;
import com.clothingstore.clothing_store_be.exception.payment.PaymentNotFoundException;
import com.clothingstore.clothing_store_be.mapper.cart.CartMapperImpl;
import com.clothingstore.clothing_store_be.mapper.checkout.CheckoutMapperImpl;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapperImpl;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapperImpl;
import com.clothingstore.clothing_store_be.mapper.payment.PaymentMapperImpl;
import com.clothingstore.clothing_store_be.mapper.product.ProductVariantMapperImpl;
import com.clothingstore.clothing_store_be.model.cart.CartItem;
import com.clothingstore.clothing_store_be.model.cart.CartItemStatus;
import com.clothingstore.clothing_store_be.model.cart.PricedCart;
import com.clothingstore.clothing_store_be.model.cart.PricedCartItem;
import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPayment;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPaymentStatus;
import com.clothingstore.clothing_store_be.model.payment.PaymentOutcome;
import com.clothingstore.clothing_store_be.model.payment.PaymentRequest;
import com.clothingstore.clothing_store_be.model.payment.PaymentSession;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentDetails;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentStatus;
import com.clothingstore.clothing_store_be.model.product.Product;
import com.clothingstore.clothing_store_be.model.product.ProductColor;
import com.clothingstore.clothing_store_be.model.product.ProductImage;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import com.clothingstore.clothing_store_be.repository.payment.CheckoutPaymentRepository;
import com.clothingstore.clothing_store_be.service.cart.CartService;
import com.clothingstore.clothing_store_be.service.common.GuestAccessTokenService;
import com.clothingstore.clothing_store_be.service.payment.PaymentConfirmationService;
import com.clothingstore.clothing_store_be.service.payment.PaymentGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CheckoutServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");
    private static final String CART_ID = "3f2b8c1e-9a4d-4e7b-8c2a-1d5e6f7a8b9c";
    private static final String PAYMENT_ID = "11111111-2222-4333-8444-555555555555";
    private static final Map<String, String> PICKUP_TEXT = Map.of("en", "Pick up at the store.", "he", "איסוף מהחנות.");

    @Mock
    private CartService cartService;
    @Mock
    private CheckoutPaymentRepository checkoutPaymentRepository;
    @Mock
    private PaymentGateway paymentGateway;
    @Mock
    private PaymentConfirmationService paymentConfirmationService;

    private final GuestAccessTokenService guestAccessTokenService = new GuestAccessTokenService();
    private CheckoutService checkoutService;

    @BeforeEach
    void createService() {
        LocalizedTextMapperImpl localizedTextMapper = new LocalizedTextMapperImpl();
        MoneyMapperImpl moneyMapper = new MoneyMapperImpl();
        ProductVariantMapperImpl productVariantMapper = new ProductVariantMapperImpl(localizedTextMapper);
        CheckoutMapperImpl checkoutMapper = new CheckoutMapperImpl(moneyMapper, localizedTextMapper, productVariantMapper,
                new CartMapperImpl(moneyMapper, localizedTextMapper, productVariantMapper));
        CheckoutProperties checkoutProperties = new CheckoutProperties(Duration.ofMinutes(30), 5, Map.of(
                FulfillmentMethod.DELIVERY, new FulfillmentMethodProperties(true, new BigDecimal("30.00"), null),
                FulfillmentMethod.PICKUP, new FulfillmentMethodProperties(true, null, PICKUP_TEXT)));
        checkoutService = new CheckoutService(cartService, checkoutPaymentRepository, paymentGateway,
                paymentConfirmationService, guestAccessTokenService, checkoutMapper,
                new PaymentMapperImpl(moneyMapper), moneyMapper, checkoutProperties,
                new PaymentProperties("mock", "http://localhost:5173", new MockPaymentProperties("")),
                new StoreProperties("ILS"),
                new I18nProperties(List.of(Locale.of("he"), Locale.ENGLISH, Locale.of("ar")), Locale.ENGLISH),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static PricedCartItem pricedItem(String variantId, int quantity, String unitPrice, CartItemStatus status) {
        Product product = new Product("650000000000000000000b01", "oxford-shirt", Map.of("en", "Oxford Shirt"),
                Map.of(), "cat", null, List.of(new ProductImage("/img/blue.svg", Map.of("en", "Blue"), "blue")),
                new BigDecimal(unitPrice), null, true, false, NOW, NOW);
        ProductVariant variant = new ProductVariant(variantId, product.id(), "SKU-" + variantId, "M",
                new ProductColor("blue", Map.of("en", "Blue"), "#0000FF"), 10, true, 1, NOW, NOW);
        BigDecimal price = new BigDecimal(unitPrice);
        return new PricedCartItem(new CartItem(product.id(), variantId, quantity, price, NOW), product, variant, price,
                null, price.multiply(BigDecimal.valueOf(quantity)), status, false);
    }

    private void givenCart(PricedCartItem... items) {
        BigDecimal subtotal = List.of(items).stream()
                .filter(item -> item.status() != CartItemStatus.UNAVAILABLE)
                .map(PricedCartItem::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        when(cartService.findPricedCart(CART_ID)).thenReturn(new PricedCart(CART_ID, List.of(items), items.length,
                subtotal, 10));
    }

    private static StartCheckoutPaymentRequest deliveryRequest(String expectedAmount) {
        return new StartCheckoutPaymentRequest(new CheckoutContactRequest("Dana Levi", "dana@example.com", "0501234567"),
                "DELIVERY", new CheckoutAddressRequest("Haifa", "Herzl", "12", null, null, null),
                new MoneyRequest(expectedAmount, "ILS"));
    }

    @Test
    void optionsListEnabledMethodsWithFeesAndLocalizedPickupInstructions() {
        when(paymentGateway.providerName()).thenReturn("mock");

        CheckoutOptionsResponse options = checkoutService.getCheckoutOptions(Locale.of("he"));

        assertThat(options.currency()).isEqualTo("ILS");
        assertThat(options.paymentProvider()).isEqualTo("mock");
        assertThat(options.fulfillmentMethods()).hasSize(2);
        assertThat(options.fulfillmentMethods().get(0).method()).isEqualTo(FulfillmentMethod.DELIVERY);
        assertThat(options.fulfillmentMethods().get(0).fee()).isEqualTo(new Money("30.00", "ILS"));
        assertThat(options.fulfillmentMethods().get(0).instructions()).isNull();
        assertThat(options.fulfillmentMethods().get(1).method()).isEqualTo(FulfillmentMethod.PICKUP);
        assertThat(options.fulfillmentMethods().get(1).fee()).isEqualTo(new Money("0.00", "ILS"));
        assertThat(options.fulfillmentMethods().get(1).instructions()).isEqualTo("איסוף מהחנות.");
    }

    @Test
    void deliveryQuoteAddsTheConfiguredFeeToTheSubtotal() {
        givenCart(pricedItem("650000000000000000000c01", 2, "39.90", CartItemStatus.AVAILABLE),
                pricedItem("650000000000000000000c02", 1, "10.00", CartItemStatus.AVAILABLE));

        CheckoutQuoteResponse quote = checkoutService.quoteCheckout(CART_ID, new CheckoutQuoteRequest("DELIVERY"),
                Locale.ENGLISH);

        assertThat(quote.subtotal()).isEqualTo(new Money("89.80", "ILS"));
        assertThat(quote.deliveryFee()).isEqualTo(new Money("30.00", "ILS"));
        assertThat(quote.total()).isEqualTo(new Money("119.80", "ILS"));
        assertThat(quote.canPay()).isTrue();
        assertThat(quote.items()).hasSize(2);
        assertThat(quote.items().get(0).productName()).isEqualTo("Oxford Shirt");
        assertThat(quote.items().get(0).productSlug()).isEqualTo("oxford-shirt");
        assertThat(quote.items().get(0).image().url()).isEqualTo("/img/blue.svg");
        assertThat(quote.items().get(0).color().code()).isEqualTo("blue");
        assertThat(quote.items().get(0).lineTotal()).isEqualTo(new Money("79.80", "ILS"));
    }

    @Test
    void pickupQuoteIsFreeAndCannotPayWithShortStock() {
        givenCart(pricedItem("650000000000000000000c01", 2, "39.90", CartItemStatus.AVAILABLE),
                pricedItem("650000000000000000000c02", 3, "10.00", CartItemStatus.INSUFFICIENT_STOCK));

        CheckoutQuoteResponse quote = checkoutService.quoteCheckout(CART_ID, new CheckoutQuoteRequest("PICKUP"),
                Locale.ENGLISH);

        assertThat(quote.deliveryFee()).isEqualTo(new Money("0.00", "ILS"));
        assertThat(quote.total()).isEqualTo(new Money("109.80", "ILS"));
        assertThat(quote.canPay()).isFalse();
        assertThat(quote.items().get(1).status()).isEqualTo(CartItemStatus.INSUFFICIENT_STOCK);
    }

    @Test
    void emptyCartCannotBeQuotedOrPaid() {
        givenCart();

        assertThatThrownBy(() -> checkoutService.quoteCheckout(CART_ID, new CheckoutQuoteRequest("PICKUP"), Locale.ENGLISH))
                .isInstanceOf(CartEmptyException.class);
        assertThatThrownBy(() -> checkoutService.startCheckoutPayment(CART_ID, deliveryRequest("30.00"), Optional.empty()))
                .isInstanceOf(CartEmptyException.class);
        verifyNoInteractions(paymentGateway, checkoutPaymentRepository);
    }

    @Test
    void paymentIsRefusedWhenAnyLineIsNotAvailable() {
        givenCart(pricedItem("650000000000000000000c01", 2, "39.90", CartItemStatus.AVAILABLE),
                pricedItem("650000000000000000000c02", 1, "10.00", CartItemStatus.UNAVAILABLE));

        assertThatThrownBy(() -> checkoutService.startCheckoutPayment(CART_ID, deliveryRequest("109.80"), Optional.empty()))
                .isInstanceOfSatisfying(CheckoutItemsUnavailableException.class, exception ->
                        assertThat(exception.getProblemProperties().get("items")).isEqualTo(List.of(
                                new UnavailableCheckoutItemResponse("650000000000000000000c02",
                                        CartItemStatus.UNAVAILABLE))));
        verifyNoInteractions(paymentGateway, checkoutPaymentRepository);
    }

    @Test
    void paymentIsRefusedWhenTheExpectedTotalDiffers() {
        givenCart(pricedItem("650000000000000000000c01", 2, "39.90", CartItemStatus.AVAILABLE));

        assertThatThrownBy(() -> checkoutService.startCheckoutPayment(CART_ID, deliveryRequest("79.80"), Optional.empty()))
                .isInstanceOfSatisfying(CheckoutTotalChangedException.class, exception ->
                        assertThat(exception.getProblemProperties().get("total"))
                                .isEqualTo(new Money("109.80", "ILS")));
        verifyNoInteractions(paymentGateway, checkoutPaymentRepository);
    }

    @Test
    void signedInCheckoutLinksThePaymentToTheCustomer() {
        givenCart(pricedItem("650000000000000000000c01", 2, "39.90", CartItemStatus.AVAILABLE));
        when(paymentGateway.providerName()).thenReturn("mock");
        when(paymentGateway.createPayment(any(PaymentRequest.class))).thenReturn(new PaymentSession("mock_abc", "url"));
        when(checkoutPaymentRepository.insert(any(CheckoutPayment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        checkoutService.startCheckoutPayment(CART_ID, deliveryRequest("109.80"), Optional.of("650000000000000000000002"));

        ArgumentCaptor<CheckoutPayment> saved = ArgumentCaptor.forClass(CheckoutPayment.class);
        verify(checkoutPaymentRepository).insert(saved.capture());
        assertThat(saved.getValue().customerId()).isEqualTo("650000000000000000000002");
        assertThat(saved.getValue().contact().email()).isEqualTo("dana@example.com");
    }

    @Test
    void startPaymentSnapshotsTheCartAndStoresOnlyTheTokenHash() {
        givenCart(pricedItem("650000000000000000000c01", 2, "39.90", CartItemStatus.AVAILABLE));
        when(paymentGateway.providerName()).thenReturn("mock");
        when(paymentGateway.createPayment(any(PaymentRequest.class)))
                .thenReturn(new PaymentSession("mock_abc", "http://localhost:5173/checkout/mock-payment/mock_abc"));
        when(checkoutPaymentRepository.insert(any(CheckoutPayment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CheckoutPaymentResponse response = checkoutService.startCheckoutPayment(CART_ID, deliveryRequest("109.80"), Optional.empty());

        ArgumentCaptor<PaymentRequest> paymentRequest = ArgumentCaptor.forClass(PaymentRequest.class);
        verify(paymentGateway).createPayment(paymentRequest.capture());
        ArgumentCaptor<CheckoutPayment> saved = ArgumentCaptor.forClass(CheckoutPayment.class);
        verify(checkoutPaymentRepository).insert(saved.capture());
        CheckoutPayment payment = saved.getValue();
        assertThat(paymentRequest.getValue().amount()).isEqualByComparingTo("109.80");
        assertThat(paymentRequest.getValue().returnUrl())
                .isEqualTo("http://localhost:5173/checkout/result/" + payment.id());
        assertThat(paymentRequest.getValue().expiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(30)));
        assertThat(response.status()).isEqualTo(ClientPaymentStatus.PENDING);
        assertThat(response.paymentId()).isEqualTo(payment.id());
        assertThat(response.redirectUrl()).isEqualTo("http://localhost:5173/checkout/mock-payment/mock_abc");
        assertThat(response.accessToken()).matches("[A-Za-z0-9_-]{43}");
        assertThat(payment.accessTokenHash()).isEqualTo(guestAccessTokenService.hashAccessToken(response.accessToken()))
                .isNotEqualTo(response.accessToken());
        assertThat(payment.status()).isEqualTo(CheckoutPaymentStatus.PENDING);
        assertThat(payment.providerPaymentId()).isEqualTo("mock_abc");
        assertThat(payment.cartId()).isEqualTo(CART_ID);
        assertThat(payment.customerId()).isNull();
        assertThat(payment.total()).isEqualByComparingTo("109.80");
        assertThat(payment.fulfillment().address().city()).isEqualTo("Haifa");
        assertThat(payment.fulfillment().fee()).isEqualByComparingTo("30.00");
        assertThat(payment.items()).singleElement().satisfies(item -> {
            assertThat(item.sku()).isEqualTo("SKU-650000000000000000000c01");
            assertThat(item.productName()).containsEntry("en", "Oxford Shirt");
            assertThat(item.image().url()).isEqualTo("/img/blue.svg");
            assertThat(item.unitPrice()).isEqualByComparingTo("39.90");
        });
    }

    @Test
    void pickupPaymentDoesNotStoreAnAddress() {
        givenCart(pricedItem("650000000000000000000c01", 1, "39.90", CartItemStatus.AVAILABLE));
        when(paymentGateway.providerName()).thenReturn("mock");
        when(paymentGateway.createPayment(any(PaymentRequest.class))).thenReturn(new PaymentSession("mock_abc", "url"));
        when(checkoutPaymentRepository.insert(any(CheckoutPayment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        checkoutService.startCheckoutPayment(CART_ID, new StartCheckoutPaymentRequest(
                new CheckoutContactRequest("Dana Levi", "dana@example.com", "0501234567"), "PICKUP",
                new CheckoutAddressRequest("Haifa", "Herzl", "12", null, null, null), new MoneyRequest("39.90", "ILS")),
                Optional.empty());

        ArgumentCaptor<CheckoutPayment> saved = ArgumentCaptor.forClass(CheckoutPayment.class);
        verify(checkoutPaymentRepository).insert(saved.capture());
        assertThat(saved.getValue().fulfillment().address()).isNull();
        assertThat(saved.getValue().fulfillment().pickupInstructions()).isEqualTo(PICKUP_TEXT);
    }

    private CheckoutPayment storedPayment(CheckoutPaymentStatus status, Instant expiresAt, String accessToken) {
        return new CheckoutPayment(PAYMENT_ID, CART_ID, null, status, "mock", "mock_abc", "url",
                guestAccessTokenService.hashAccessToken(accessToken), null, null, List.of(), BigDecimal.ONE,
                BigDecimal.ZERO, BigDecimal.ONE, "ILS", expiresAt,
                status == CheckoutPaymentStatus.SUCCEEDED ? "670000000000000000000d01" : null,
                status == CheckoutPaymentStatus.SUCCEEDED ? "CS-20261204-ABCDEF" : null,
                status == CheckoutPaymentStatus.SUCCEEDED ? "order-token" : null, NOW, NOW, 1L);
    }

    @Test
    void wrongOrMissingTokenAndMalformedIdAreNotFound() {
        when(checkoutPaymentRepository.findById(PAYMENT_ID))
                .thenReturn(Optional.of(storedPayment(CheckoutPaymentStatus.PENDING, NOW.plusSeconds(60), "right")));

        assertThatThrownBy(() -> checkoutService.getCheckoutPaymentStatus(PAYMENT_ID, "wrong"))
                .isInstanceOf(PaymentNotFoundException.class);
        assertThatThrownBy(() -> checkoutService.getCheckoutPaymentStatus(PAYMENT_ID, null))
                .isInstanceOf(PaymentNotFoundException.class);
        assertThatThrownBy(() -> checkoutService.getCheckoutPaymentStatus("not-a-uuid", "right"))
                .isInstanceOf(PaymentNotFoundException.class);
    }

    @Test
    void succeededPaymentReturnsOrderNumberAndToken() {
        when(checkoutPaymentRepository.findById(PAYMENT_ID))
                .thenReturn(Optional.of(storedPayment(CheckoutPaymentStatus.SUCCEEDED, NOW.minusSeconds(60), "right")));

        CheckoutPaymentStatusResponse status = checkoutService.getCheckoutPaymentStatus(PAYMENT_ID, "right");

        assertThat(status).isEqualTo(new CheckoutPaymentStatusResponse(ClientPaymentStatus.SUCCEEDED,
                "CS-20261204-ABCDEF", "order-token"));
        verifyNoInteractions(paymentGateway);
    }

    @Test
    void confirmingIsReportedAsPending() {
        when(checkoutPaymentRepository.findById(PAYMENT_ID))
                .thenReturn(Optional.of(storedPayment(CheckoutPaymentStatus.CONFIRMING, NOW.plusSeconds(60), "right")));

        assertThat(checkoutService.getCheckoutPaymentStatus(PAYMENT_ID, "right").status())
                .isEqualTo(ClientPaymentStatus.PENDING);
    }

    private void givenProviderReports(ProviderPaymentStatus status) {
        when(paymentGateway.fetchPaymentDetails("mock_abc"))
                .thenReturn(Optional.of(new ProviderPaymentDetails(status, BigDecimal.ONE, "ILS")));
    }

    @Test
    void pendingPaymentPastExpiryBecomesExpiredWhenTheProviderHasNoFinalStatus() {
        CheckoutPayment pending = storedPayment(CheckoutPaymentStatus.PENDING, NOW.minusSeconds(1), "right");
        CheckoutPayment expired = storedPayment(CheckoutPaymentStatus.EXPIRED, NOW.minusSeconds(1), "right");
        when(checkoutPaymentRepository.findById(PAYMENT_ID)).thenReturn(Optional.of(pending), Optional.of(expired));
        givenProviderReports(ProviderPaymentStatus.PENDING);
        when(checkoutPaymentRepository.transitionStatus(PAYMENT_ID, CheckoutPaymentStatus.PENDING,
                CheckoutPaymentStatus.EXPIRED, NOW)).thenReturn(Optional.of(expired));

        assertThat(checkoutService.getCheckoutPaymentStatus(PAYMENT_ID, "right").status())
                .isEqualTo(ClientPaymentStatus.EXPIRED);
        verifyNoInteractions(paymentConfirmationService);
    }

    @Test
    void expiredPendingPaymentThatSucceededAtTheProviderIsConfirmedInsteadOfExpired() {
        CheckoutPayment pending = storedPayment(CheckoutPaymentStatus.PENDING, NOW.minusSeconds(1), "right");
        CheckoutPayment succeeded = storedPayment(CheckoutPaymentStatus.SUCCEEDED, NOW.minusSeconds(1), "right");
        when(checkoutPaymentRepository.findById(PAYMENT_ID)).thenReturn(Optional.of(pending), Optional.of(succeeded));
        givenProviderReports(ProviderPaymentStatus.SUCCEEDED);

        CheckoutPaymentStatusResponse status = checkoutService.getCheckoutPaymentStatus(PAYMENT_ID, "right");

        verify(paymentConfirmationService).applyPaymentOutcome("mock_abc", PaymentOutcome.SUCCEEDED);
        assertThat(status.status()).isEqualTo(ClientPaymentStatus.SUCCEEDED);
    }

    @Test
    void providerWithoutTheExpiredPaymentStillExpiresIt() {
        CheckoutPayment pending = storedPayment(CheckoutPaymentStatus.PENDING, NOW.minusSeconds(1), "right");
        when(checkoutPaymentRepository.findById(PAYMENT_ID)).thenReturn(Optional.of(pending));
        when(paymentGateway.fetchPaymentDetails("mock_abc")).thenReturn(Optional.empty());

        checkoutService.getCheckoutPaymentStatus(PAYMENT_ID, "right");

        verify(checkoutPaymentRepository).transitionStatus(PAYMENT_ID, CheckoutPaymentStatus.PENDING,
                CheckoutPaymentStatus.EXPIRED, NOW);
        verifyNoInteractions(paymentConfirmationService);
    }

    @Test
    void pendingPaymentIsReconciledWithTheProvider() {
        CheckoutPayment pending = storedPayment(CheckoutPaymentStatus.PENDING, NOW.plusSeconds(60), "right");
        CheckoutPayment succeeded = storedPayment(CheckoutPaymentStatus.SUCCEEDED, NOW.plusSeconds(60), "right");
        when(checkoutPaymentRepository.findById(PAYMENT_ID)).thenReturn(Optional.of(pending), Optional.of(succeeded));
        givenProviderReports(ProviderPaymentStatus.SUCCEEDED);

        CheckoutPaymentStatusResponse status = checkoutService.getCheckoutPaymentStatus(PAYMENT_ID, "right");

        verify(paymentConfirmationService).applyPaymentOutcome("mock_abc", PaymentOutcome.SUCCEEDED);
        assertThat(status.status()).isEqualTo(ClientPaymentStatus.SUCCEEDED);
    }

    @Test
    void pendingPaymentStillPendingAtTheProviderIsLeftAlone() {
        when(checkoutPaymentRepository.findById(PAYMENT_ID))
                .thenReturn(Optional.of(storedPayment(CheckoutPaymentStatus.PENDING, NOW.plusSeconds(60), "right")));
        givenProviderReports(ProviderPaymentStatus.PENDING);

        assertThat(checkoutService.getCheckoutPaymentStatus(PAYMENT_ID, "right").status())
                .isEqualTo(ClientPaymentStatus.PENDING);
        verify(paymentConfirmationService, never()).applyPaymentOutcome(any(), any());
    }
}
