package io.github.ucankucuk.saga.customer.adapter.in.grpc;

import io.github.ucankucuk.saga.contracts.customer.v1.CustomerServiceGrpc;
import org.springframework.grpc.server.service.GrpcService;

/**
 * Inbound gRPC adapter for the {@code saga.customer.v1.CustomerService} contract (ADR-0008).
 *
 * <p>Registering the service starts the gRPC server together with the standard health and
 * reflection services. Until the RPCs are implemented in phase 2, every call is answered with the
 * gRPC status {@code UNIMPLEMENTED} by the generated base class.
 */
@GrpcService
public class CustomerGrpcService extends CustomerServiceGrpc.CustomerServiceImplBase {}
