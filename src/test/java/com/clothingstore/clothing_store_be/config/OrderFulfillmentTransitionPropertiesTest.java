package com.clothingstore.clothing_store_be.config;

import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.bind.validation.BindValidationException;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OrderFulfillmentTransitionPropertiesTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(OrderFulfillmentTransitionPropertiesTestConfiguration.class)
            .withPropertyValues("app.admin.orders.pagination.max-page=10", "app.admin.orders.pagination.max-page-size=5",
                    "app.admin.orders.pagination.default-page-size=2");

    private static Binder applicationYamlBinder() throws IOException {
        List<PropertySource<?>> sources = new YamlPropertySourceLoader()
                .load("application.yaml", new ClassPathResource("application.yaml"));
        return new Binder(ConfigurationPropertySources.from(sources));
    }

    @Test
    void applicationYamlDefinesTheApprovedDeliveryAndPickupTransitions() throws IOException {
        OrderFulfillmentTransitionProperties properties = applicationYamlBinder()
                .bind("app.orders", OrderFulfillmentTransitionProperties.class).get();

        assertThat(properties.fulfillmentTransitions()).isEqualTo(Map.of(
                FulfillmentMethod.DELIVERY, Map.of(
                        OrderFulfillmentStatus.NEW, List.of(OrderFulfillmentStatus.PROCESSING),
                        OrderFulfillmentStatus.PROCESSING, List.of(OrderFulfillmentStatus.SHIPPED),
                        OrderFulfillmentStatus.SHIPPED, List.of(OrderFulfillmentStatus.DELIVERED)),
                FulfillmentMethod.PICKUP, Map.of(
                        OrderFulfillmentStatus.NEW, List.of(OrderFulfillmentStatus.PROCESSING),
                        OrderFulfillmentStatus.PROCESSING, List.of(OrderFulfillmentStatus.READY_FOR_PICKUP),
                        OrderFulfillmentStatus.READY_FOR_PICKUP, List.of(OrderFulfillmentStatus.PICKED_UP))));
    }

    @Test
    void applicationYamlDefinesTheAdminOrderPageLimits() throws IOException {
        assertThat(applicationYamlBinder().bind("app.admin.orders.pagination", AdminOrderPaginationProperties.class).get())
                .isEqualTo(new AdminOrderPaginationProperties(10000, 100, 20));
    }

    @Test
    void bindsEnumKeyedTransitions() {
        runner.withPropertyValues("app.orders.fulfillment-transitions.PICKUP.NEW[0]=PROCESSING",
                        "app.orders.fulfillment-transitions.PICKUP.NEW[1]=READY_FOR_PICKUP")
                .run(context -> assertThat(context.getBean(OrderFulfillmentTransitionProperties.class)
                        .fulfillmentTransitions())
                        .isEqualTo(Map.of(FulfillmentMethod.PICKUP, Map.of(OrderFulfillmentStatus.NEW,
                                List.of(OrderFulfillmentStatus.PROCESSING, OrderFulfillmentStatus.READY_FOR_PICKUP)))));
    }

    @Test
    void transitionToTheSameStatusFailsStartup() {
        runner.withPropertyValues("app.orders.fulfillment-transitions.DELIVERY.NEW[0]=NEW")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure()).hasRootCauseInstanceOf(BindValidationException.class);
                    assertThat(context.getStartupFailure()).rootCause()
                            .hasMessageContaining("DELIVERY status NEW must not transition to itself");
                });
    }

    @Test
    void unknownStatusFailsStartup() {
        runner.withPropertyValues("app.orders.fulfillment-transitions.DELIVERY.NEW[0]=CANCELLED")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void missingTransitionsFailStartup() {
        runner.run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).hasRootCauseInstanceOf(BindValidationException.class);
        });
    }

    @Test
    void nonPositivePageLimitsFailStartup() {
        runner.withPropertyValues("app.orders.fulfillment-transitions.DELIVERY.NEW[0]=PROCESSING",
                        "app.admin.orders.pagination.max-page-size=0")
                .run(context -> assertThat(context).hasFailed());
    }
}
