package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.config.CheckoutProperties;
import com.clothingstore.clothing_store_be.config.FulfillmentMethodProperties;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutAddressRequest;
import com.clothingstore.clothing_store_be.dto.checkout.CheckoutContactRequest;
import com.clothingstore.clothing_store_be.dto.checkout.StartCheckoutPaymentRequest;
import com.clothingstore.clothing_store_be.dto.common.MoneyRequest;
import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorFactory;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class CheckoutRequestValidationTest {

    private static final CheckoutContactRequest CONTACT =
            new CheckoutContactRequest("Dana Levi", "dana@example.com", "+972 50-123-4567");
    private static final CheckoutAddressRequest ADDRESS =
            new CheckoutAddressRequest("Haifa", "Herzl", "12", "4", "33031-12", "Ring twice");
    private static final MoneyRequest TOTAL = new MoneyRequest("109.80", "ILS");

    private ValidatorFactory validatorFactory;
    private Validator validator;

    @BeforeEach
    void createValidator() {
        CheckoutProperties checkoutProperties = new CheckoutProperties(Duration.ofMinutes(30), 5, Map.of(
                FulfillmentMethod.DELIVERY, new FulfillmentMethodProperties(true, new BigDecimal("30.00"), null),
                FulfillmentMethod.PICKUP, new FulfillmentMethodProperties(false, null, null)));
        ValidatorFactory defaultFactory = Validation.buildDefaultValidatorFactory();
        ConstraintValidatorFactory defaultConstraintValidators = defaultFactory.getConstraintValidatorFactory();
        validatorFactory = Validation.byDefaultProvider().configure()
                .constraintValidatorFactory(new ConstraintValidatorFactory() {
                    @Override
                    @SuppressWarnings("unchecked")
                    public <T extends ConstraintValidator<?, ?>> T getInstance(Class<T> key) {
                        return key == EnabledFulfillmentMethodValidator.class
                                ? (T) new EnabledFulfillmentMethodValidator(checkoutProperties)
                                : defaultConstraintValidators.getInstance(key);
                    }

                    @Override
                    public void releaseInstance(ConstraintValidator<?, ?> instance) {
                    }
                })
                .buildValidatorFactory();
        validator = validatorFactory.getValidator();
        defaultFactory.close();
    }

    @AfterEach
    void closeValidator() {
        validatorFactory.close();
    }

    private Set<String> invalidFields(StartCheckoutPaymentRequest request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    @Test
    void deliveryWithAddressIsValid() {
        assertThat(invalidFields(new StartCheckoutPaymentRequest(CONTACT, "DELIVERY", ADDRESS, TOTAL))).isEmpty();
    }

    @Test
    void deliveryWithoutAddressIsRejectedOnTheAddressField() {
        Set<ConstraintViolation<StartCheckoutPaymentRequest>> violations =
                validator.validate(new StartCheckoutPaymentRequest(CONTACT, "DELIVERY", null, TOTAL));

        assertThat(violations).singleElement().satisfies(violation -> {
            assertThat(violation.getPropertyPath().toString()).isEqualTo("address");
            assertThat(violation.getMessage()).isEqualTo("must be provided for delivery");
        });
    }

    @Test
    void disabledOrUnknownFulfillmentMethodIsRejectedWithTheEnabledList() {
        for (String method : new String[]{"PICKUP", "SHIPPING", "delivery", ""}) {
            Set<ConstraintViolation<StartCheckoutPaymentRequest>> violations =
                    validator.validate(new StartCheckoutPaymentRequest(CONTACT, method, null, TOTAL));
            assertThat(violations).singleElement().satisfies(violation -> {
                assertThat(violation.getPropertyPath().toString()).isEqualTo("fulfillmentMethod");
                assertThat(violation.getMessage()).isEqualTo("must be one of: DELIVERY");
            });
        }
    }

    @Test
    void everyInvalidNestedFieldIsReported() {
        StartCheckoutPaymentRequest request = new StartCheckoutPaymentRequest(
                new CheckoutContactRequest("D", "not-an-email", "12"), "DELIVERY",
                new CheckoutAddressRequest(" ", "x".repeat(151), "1".repeat(21), "2".repeat(21), "!!", "n".repeat(501)),
                new MoneyRequest("109.8", "ils"));

        assertThat(invalidFields(request)).containsExactlyInAnyOrder("contact.fullName", "contact.email",
                "contact.phone", "address.city", "address.street", "address.houseNumber", "address.apartment",
                "address.postalCode", "address.notes", "expectedTotal.amount", "expectedTotal.currency");
    }

    @Test
    void missingRequiredPartsAreReported() {
        assertThat(invalidFields(new StartCheckoutPaymentRequest(null, null, null, null)))
                .containsExactlyInAnyOrder("contact", "fulfillmentMethod", "expectedTotal");
    }
}
