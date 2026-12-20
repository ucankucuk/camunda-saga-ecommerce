package io.github.ucankucuk.saga.customer.application;

import io.github.ucankucuk.saga.customer.domain.EmailAddress;

/** Thrown when a customer with the same email address is already registered. */
public class DuplicateEmailException extends RuntimeException {

    public DuplicateEmailException(EmailAddress email) {
        super("A customer with email " + email.value() + " is already registered");
    }
}
