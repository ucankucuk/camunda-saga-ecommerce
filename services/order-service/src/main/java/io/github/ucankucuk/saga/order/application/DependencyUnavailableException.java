package io.github.ucankucuk.saga.order.application;

/**
 * Another service did not answer in time or failed. The request may succeed later, so the client
 * gets {@code 503} and can retry.
 */
public class DependencyUnavailableException extends RuntimeException {

    private final String dependency;

    public DependencyUnavailableException(String dependency, Throwable cause) {
        super(dependency + " is not available: " + cause.getMessage(), cause);
        this.dependency = dependency;
    }

    public String dependency() {
        return dependency;
    }
}
