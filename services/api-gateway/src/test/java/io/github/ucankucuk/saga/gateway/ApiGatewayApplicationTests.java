package io.github.ucankucuk.saga.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteLocator;

@SpringBootTest
class ApiGatewayApplicationTests {

    @Autowired
    private RouteLocator routeLocator;

    @Test
    void routesToEveryServiceAreRegistered() {
        var routeIds = routeLocator
                .getRoutes()
                .map(route -> route.getId())
                .collectList()
                .block();

        assertThat(routeIds)
                .containsExactlyInAnyOrder(
                        "order-service",
                        "inventory-service",
                        "payment-service",
                        "shipping-service",
                        "customer-service",
                        "catalog-service");
    }
}
