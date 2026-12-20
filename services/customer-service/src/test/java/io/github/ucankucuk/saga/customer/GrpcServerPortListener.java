package io.github.ucankucuk.saga.customer;

import org.springframework.boot.test.context.TestComponent;
import org.springframework.context.event.EventListener;
import org.springframework.grpc.server.lifecycle.GrpcServerStartedEvent;

/** Remembers the port the gRPC server bound to when it is started on a random port. */
@TestComponent
public class GrpcServerPortListener {

    private volatile int port = -1;

    @EventListener
    void onStarted(GrpcServerStartedEvent event) {
        this.port = event.getPort();
    }

    public int port() {
        return port;
    }
}
