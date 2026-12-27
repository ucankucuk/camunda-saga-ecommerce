package io.github.ucankucuk.saga.order.adapter.out.grpc;

import io.github.ucankucuk.saga.contracts.catalog.v1.CatalogServiceGrpc;
import io.github.ucankucuk.saga.contracts.catalog.v1.CatalogServiceGrpc.CatalogServiceBlockingStub;
import io.github.ucankucuk.saga.contracts.customer.v1.CustomerServiceGrpc;
import io.github.ucankucuk.saga.contracts.customer.v1.CustomerServiceGrpc.CustomerServiceBlockingStub;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.grpc.client.GrpcChannelFactory;

/**
 * Creates the blocking stubs of the two gRPC contracts. The channel names refer to
 * {@code spring.grpc.client.channel.<name>.target} in application.yaml.
 */
@Configuration(proxyBeanMethods = false)
class GrpcClientConfiguration {

    @Bean
    CatalogServiceBlockingStub catalogStub(GrpcChannelFactory channels) {
        return CatalogServiceGrpc.newBlockingStub(channels.createChannel("catalog"));
    }

    @Bean
    CustomerServiceBlockingStub customerStub(GrpcChannelFactory channels) {
        return CustomerServiceGrpc.newBlockingStub(channels.createChannel("customer"));
    }
}
