package com.clothingstore.clothing_store_be;

import com.clothingstore.clothing_store_be.service.payment.PaymentGateway;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

@TestConfiguration(proxyBeanMethods = false)
public class StubPaymentGatewayConfiguration {

    @Bean
    PaymentGateway stubPaymentGateway() {
        return new StubPaymentGateway();
    }
}
