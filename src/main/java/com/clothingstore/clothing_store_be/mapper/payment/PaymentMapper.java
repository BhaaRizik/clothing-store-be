package com.clothingstore.clothing_store_be.mapper.payment;

import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.dto.payment.MockPaymentCompletionResponse;
import com.clothingstore.clothing_store_be.dto.payment.MockPaymentResponse;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapper;
import com.clothingstore.clothing_store_be.model.payment.CheckoutPaymentStatus;
import com.clothingstore.clothing_store_be.model.payment.MockProviderPayment;
import com.clothingstore.clothing_store_be.model.payment.PaymentOutcome;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentDetails;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentStatus;
import org.mapstruct.Context;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ValueMapping;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR, uses = MoneyMapper.class)
public interface PaymentMapper {

    ProviderPaymentStatus toProviderPaymentStatus(PaymentOutcome paymentOutcome);

    @ValueMapping(source = "PENDING", target = MappingConstants.NULL)
    @ValueMapping(source = "REFUNDED", target = MappingConstants.NULL)
    PaymentOutcome toPaymentOutcome(ProviderPaymentStatus providerPaymentStatus);

    @ValueMapping(source = "SUCCEEDED", target = "CONFIRMING")
    CheckoutPaymentStatus toClaimedCheckoutPaymentStatus(PaymentOutcome paymentOutcome);

    MockPaymentResponse toMockPaymentResponse(MockProviderPayment mockProviderPayment,
            @Context StoreProperties storeProperties);

    ProviderPaymentDetails toProviderPaymentDetails(MockProviderPayment mockProviderPayment);

    MockPaymentCompletionResponse toMockPaymentCompletionResponse(MockProviderPayment mockProviderPayment);
}
