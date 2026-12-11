package com.clothingstore.clothing_store_be.service.checkout;

import com.clothingstore.clothing_store_be.config.CheckoutProperties;
import com.clothingstore.clothing_store_be.config.FulfillmentMethodProperties;
import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.PaymentProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.constants.CheckoutConstants;
import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutOptionsResponse;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutPaymentResponse;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutPaymentStatusResponse;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutQuoteRequest;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutQuoteResponse;
import com.clothingstore.clothing_store_be.dto.checkout.StartCheckoutPaymentRequest;
import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.exception.checkout.CartEmptyException;
import com.clothingstore.clothing_store_be.exception.checkout.CheckoutItemsUnavailableException;
import com.clothingstore.clothing_store_be.exception.checkout.CheckoutTotalChangedException;
import com.clothingstore.clothing_store_be.exception.payment.PaymentNotFoundException;
import com.clothingstore.clothing_store_be.mapper.checkout.CheckoutMapper;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapper;
import com.clothingstore.clothing_store_be.mapper.payment.PaymentMapper;
import com.clothingstore.clothing_store_be.model.cart.CartItemStatus;
import com.clothingstore.clothing_store_be.model.cart.PricedCart;
import com.clothingstore.clothing_store_be.model.cart.PricedCartItem;
import com.clothingstore.clothing_store_be.model.checkout.CheckoutOptions;
import com.clothingstore.clothing_store_be.model.checkout.CheckoutQuote;
import com.clothingstore.clothing_store_be.model.checkout.FulfillmentOption;
import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import com.clothingstore.clothing_store_be.model.order.OrderAddress;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillment;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPayment;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPaymentStatus;
import com.clothingstore.clothing_store_be.model.payment.PaymentRequest;
import com.clothingstore.clothing_store_be.model.payment.PaymentSession;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentDetails;
import com.clothingstore.clothing_store_be.repository.payment.CheckoutPaymentRepository;
import com.clothingstore.clothing_store_be.service.cart.CartService;
import com.clothingstore.clothing_store_be.service.common.GuestAccessTokenService;
import com.clothingstore.clothing_store_be.service.payment.PaymentConfirmationService;
import com.clothingstore.clothing_store_be.service.payment.PaymentGateway;
import com.clothingstore.clothing_store_be.util.CartServiceUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CheckoutService {

    private final CartService cartService;
    private final CheckoutPaymentRepository checkoutPaymentRepository;
    private final PaymentGateway paymentGateway;
    private final PaymentConfirmationService paymentConfirmationService;
    private final GuestAccessTokenService guestAccessTokenService;
    private final CheckoutMapper checkoutMapper;
    private final PaymentMapper paymentMapper;
    private final MoneyMapper moneyMapper;
    private final CheckoutProperties checkoutProperties;
    private final PaymentProperties paymentProperties;
    private final StoreProperties storeProperties;
    private final I18nProperties i18nProperties;
    private final Clock clock;

    public CheckoutOptionsResponse getCheckoutOptions(Locale locale) {
        List<FulfillmentOption> enabledOptions = Arrays.stream(FulfillmentMethod.values())
                .flatMap(method -> findEnabledMethodProperties(method)
                        .map(methodProperties -> new FulfillmentOption(method, feeOf(methodProperties),
                                methodProperties.instructions()))
                        .stream())
                .toList();
        CheckoutOptions checkoutOptions = new CheckoutOptions(enabledOptions, storeProperties.currency(),
                paymentGateway.providerName());
        return checkoutMapper.toCheckoutOptionsResponse(checkoutOptions, storeProperties, locale, i18nProperties);
    }

    public CheckoutQuoteResponse quoteCheckout(String cartId, CheckoutQuoteRequest request, Locale locale) {
        CheckoutQuote checkoutQuote = buildQuote(requireNonEmptyCart(cartId),
                checkoutMapper.toFulfillmentMethod(request.fulfillmentMethod()));
        return checkoutMapper.toCheckoutQuoteResponse(checkoutQuote, storeProperties, locale, i18nProperties);
    }

    public CheckoutPaymentResponse startCheckoutPayment(String cartId, StartCheckoutPaymentRequest request,
            Optional<String> customerId) {
        PricedCart pricedCart = requireNonEmptyCart(cartId);
        FulfillmentMethod fulfillmentMethod = checkoutMapper.toFulfillmentMethod(request.fulfillmentMethod());
        CheckoutQuote checkoutQuote = buildQuote(pricedCart, fulfillmentMethod);
        List<PricedCartItem> unavailableItems = checkoutQuote.items().stream()
                .filter(pricedItem -> pricedItem.status() != CartItemStatus.AVAILABLE)
                .toList();
        if (!unavailableItems.isEmpty()) {
            throw new CheckoutItemsUnavailableException(
                    checkoutMapper.toUnavailableCheckoutItemResponses(unavailableItems));
        }
        Money currentTotal = moneyMapper.toMoney(checkoutQuote.total(), storeProperties);
        if (!currentTotal.equals(checkoutMapper.toMoney(request.expectedTotal()))) {
            throw new CheckoutTotalChangedException(currentTotal);
        }
        Instant now = clock.instant();
        String checkoutPaymentId = UUID.randomUUID().toString();
        String accessToken = guestAccessTokenService.generateAccessToken();
        Instant expiresAt = now.plus(checkoutProperties.paymentTtl());
        PaymentSession paymentSession = paymentGateway.createPayment(new PaymentRequest(checkoutPaymentId,
                checkoutQuote.total(), storeProperties.currency(),
                CheckoutConstants.RETURN_URL_FORMAT.formatted(paymentProperties.returnBaseUrl(), checkoutPaymentId),
                expiresAt));
        OrderAddress deliveryAddress = Optional.ofNullable(request.address())
                .filter(address -> fulfillmentMethod == FulfillmentMethod.DELIVERY)
                .map(checkoutMapper::toOrderAddress)
                .orElse(null);
        Optional<FulfillmentMethodProperties> methodProperties = findEnabledMethodProperties(fulfillmentMethod);
        OrderFulfillment fulfillment = new OrderFulfillment(fulfillmentMethod, deliveryAddress,
                checkoutQuote.deliveryFee(), methodProperties.map(FulfillmentMethodProperties::instructions).orElse(null));
        CheckoutPayment checkoutPayment = checkoutPaymentRepository.insert(new CheckoutPayment(checkoutPaymentId,
                pricedCart.id(), customerId.orElse(null), CheckoutPaymentStatus.PENDING, paymentGateway.providerName(),
                paymentSession.providerPaymentId(), paymentSession.redirectUrl(),
                guestAccessTokenService.hashAccessToken(accessToken), checkoutMapper.toOrderContact(request.contact()),
                fulfillment, checkoutMapper.toOrderItems(checkoutQuote.items()), checkoutQuote.subtotal(),
                checkoutQuote.deliveryFee(), checkoutQuote.total(), storeProperties.currency(), expiresAt, null, null,
                null, now, now, null));
        log.info(LogMessages.CHECKOUT_PAYMENT_STARTED, checkoutPayment.id(), checkoutPayment.provider(),
                checkoutPayment.providerPaymentId());
        return checkoutMapper.toCheckoutPaymentResponse(checkoutPayment, accessToken);
    }

    public CheckoutPaymentStatusResponse getCheckoutPaymentStatus(String checkoutPaymentId, String accessToken) {
        CheckoutPayment checkoutPayment = requireAccessiblePayment(checkoutPaymentId, accessToken);
        CheckoutPayment currentPayment = checkoutPayment.status() == CheckoutPaymentStatus.PENDING
                ? refreshPendingPayment(checkoutPayment)
                : checkoutPayment;
        return checkoutMapper.toCheckoutPaymentStatusResponse(currentPayment);
    }

    private CheckoutPayment refreshPendingPayment(CheckoutPayment checkoutPayment) {
        paymentGateway.fetchPaymentDetails(checkoutPayment.providerPaymentId())
                .map(ProviderPaymentDetails::status)
                .map(paymentMapper::toPaymentOutcome)
                .ifPresent(paymentOutcome -> paymentConfirmationService.applyPaymentOutcome(
                        checkoutPayment.providerPaymentId(), paymentOutcome));
        Instant now = clock.instant();
        if (now.isAfter(checkoutPayment.expiresAt())) {
            checkoutPaymentRepository.transitionStatus(checkoutPayment.id(), CheckoutPaymentStatus.PENDING,
                            CheckoutPaymentStatus.EXPIRED, now)
                    .ifPresent(expiredPayment -> log.info(LogMessages.CHECKOUT_PAYMENT_EXPIRED, expiredPayment.id()));
        }
        return checkoutPaymentRepository.findById(checkoutPayment.id()).orElse(checkoutPayment);
    }

    private CheckoutPayment requireAccessiblePayment(String checkoutPaymentId, String accessToken) {
        return Optional.ofNullable(checkoutPaymentId)
                .filter(paymentId -> CheckoutConstants.PAYMENT_ID_PATTERN.matcher(paymentId).matches())
                .flatMap(checkoutPaymentRepository::findById)
                .filter(payment -> guestAccessTokenService.matchesHash(accessToken, payment.accessTokenHash()))
                .orElseThrow(PaymentNotFoundException::new);
    }

    private PricedCart requireNonEmptyCart(String cartId) {
        return Optional.of(cartService.findPricedCart(cartId))
                .filter(pricedCart -> !Optional.ofNullable(pricedCart.items()).orElseGet(List::of).isEmpty())
                .orElseThrow(CartEmptyException::new);
    }

    private CheckoutQuote buildQuote(PricedCart pricedCart, FulfillmentMethod fulfillmentMethod) {
        BigDecimal deliveryFee = findEnabledMethodProperties(fulfillmentMethod)
                .map(CheckoutService::feeOf)
                .orElseGet(() -> CartServiceUtils.toMoneyScale(BigDecimal.ZERO));
        BigDecimal subtotal = CartServiceUtils.toMoneyScale(pricedCart.subtotal());
        boolean canPay = pricedCart.items().stream()
                .allMatch(pricedItem -> pricedItem.status() == CartItemStatus.AVAILABLE);
        return new CheckoutQuote(pricedCart.items(), subtotal, deliveryFee, subtotal.add(deliveryFee), canPay);
    }

    private Optional<FulfillmentMethodProperties> findEnabledMethodProperties(FulfillmentMethod fulfillmentMethod) {
        return Optional.ofNullable(checkoutProperties.fulfillment().get(fulfillmentMethod))
                .filter(FulfillmentMethodProperties::enabled);
    }

    private static BigDecimal feeOf(FulfillmentMethodProperties methodProperties) {
        return CartServiceUtils.toMoneyScale(Optional.ofNullable(methodProperties.fee()).orElse(BigDecimal.ZERO));
    }
}
