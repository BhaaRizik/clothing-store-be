package com.clothingstore.clothing_store_be.service.payment.confirmation;

import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPayment;
import com.clothingstore.clothing_store_be.model.payment.ConfirmationStepResult;
import com.clothingstore.clothing_store_be.model.payment.PaymentConfirmation;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentDetails;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentStatus;
import com.clothingstore.clothing_store_be.service.payment.PaymentGateway;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class VerifyProviderPaymentStep implements PaymentConfirmationStep {

    private final PaymentGateway paymentGateway;

    @Override
    public ConfirmationStepResult execute(PaymentConfirmation confirmation) {
        CheckoutPayment checkoutPayment = confirmation.getCheckoutPayment();
        Optional<ProviderPaymentDetails> providerDetails =
                paymentGateway.fetchPaymentDetails(checkoutPayment.providerPaymentId());
        Optional<ProviderPaymentStatus> providerStatus = providerDetails.map(ProviderPaymentDetails::status);
        if (providerStatus.filter(ProviderPaymentStatus.SUCCEEDED::equals).isEmpty()) {
            log.warn(LogMessages.CHECKOUT_PAYMENT_NOT_CONFIRMED_BY_PROVIDER, checkoutPayment.id(),
                    providerStatus.map(Enum::name).orElse(LogMessages.UNKNOWN_PROVIDER_STATUS));
            return ConfirmationStepResult.RETRY_LATER;
        }
        if (providerDetails.filter(details -> matchesCheckoutTotal(details, checkoutPayment)).isEmpty()) {
            log.warn(LogMessages.CHECKOUT_PAYMENT_AMOUNT_MISMATCH, checkoutPayment.id(),
                    checkoutPayment.providerPaymentId());
            return ConfirmationStepResult.RETRY_LATER;
        }
        return ConfirmationStepResult.CONTINUE;
    }

    private static boolean matchesCheckoutTotal(ProviderPaymentDetails providerDetails,
            CheckoutPayment checkoutPayment) {
        boolean amountMatches = Optional.ofNullable(providerDetails.amount())
                .flatMap(providerAmount -> Optional.ofNullable(checkoutPayment.total())
                        .map(checkoutTotal -> providerAmount.compareTo(checkoutTotal) == 0))
                .orElse(false);
        return amountMatches && Objects.equals(providerDetails.currency(), checkoutPayment.currency());
    }
}
