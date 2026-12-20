package io.github.ucankucuk.saga.payment.adapter.in.web;

import io.github.ucankucuk.saga.payment.application.ConflictingPaymentException;
import io.github.ucankucuk.saga.payment.application.PaymentNotFoundException;
import io.github.ucankucuk.saga.payment.domain.IllegalPaymentStateException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps application and domain errors to RFC 9457 problem details. */
@RestControllerAdvice
class RestExceptionHandler {

    @ExceptionHandler(PaymentNotFoundException.class)
    ProblemDetail notFound(PaymentNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(ConflictingPaymentException.class)
    ProblemDetail conflictingPayment(ConflictingPaymentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(IllegalPaymentStateException.class)
    ProblemDetail illegalState(IllegalPaymentStateException e) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
        problem.setTitle("Transition not allowed");
        problem.setProperty("currentStatus", e.currentStatus().name());
        return problem;
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail concurrentUpdate(ObjectOptimisticLockingFailureException e) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "The payment was changed concurrently, please retry");
    }

    /**
     * Two first authorizations of the same order raced and the unique order_id stopped the second one.
     * A retry finds the payment of the first request.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail duplicateOrder(DataIntegrityViolationException e) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "A payment for this order was created concurrently, please retry");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail invalid(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }
}
