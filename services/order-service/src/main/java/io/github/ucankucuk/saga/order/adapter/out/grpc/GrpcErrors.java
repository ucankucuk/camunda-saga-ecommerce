package io.github.ucankucuk.saga.order.adapter.out.grpc;

import io.github.ucankucuk.saga.order.application.DependencyUnavailableException;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;

/** Translates gRPC status codes into what the application understands. */
final class GrpcErrors {

    private GrpcErrors() {}

    /**
     * {@code INVALID_ARGUMENT} means we sent a bad request: a bug on our side, not something a retry
     * fixes. Everything else ({@code UNAVAILABLE}, {@code DEADLINE_EXCEEDED}, {@code INTERNAL}, ...) is
     * a failure of the other service that may go away, so the client gets a retriable 503.
     */
    static RuntimeException translate(String dependency, StatusRuntimeException e) {
        if (e.getStatus().getCode() == Status.Code.INVALID_ARGUMENT) {
            return new IllegalStateException(dependency + " rejected our request: " + e.getMessage(), e);
        }
        return new DependencyUnavailableException(dependency, e);
    }
}
