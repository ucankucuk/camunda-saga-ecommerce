package io.github.ucankucuk.saga.shipping.adapter.in.web;

import io.github.ucankucuk.saga.shipping.application.ConflictingShipmentException;
import io.github.ucankucuk.saga.shipping.application.ShipmentNotFoundException;
import io.github.ucankucuk.saga.shipping.domain.IllegalShipmentStateException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps application and domain errors to RFC 9457 problem details. */
@RestControllerAdvice
class RestExceptionHandler {

    @ExceptionHandler(ShipmentNotFoundException.class)
    ProblemDetail notFound(ShipmentNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(ConflictingShipmentException.class)
    ProblemDetail conflictingShipment(ConflictingShipmentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(IllegalShipmentStateException.class)
    ProblemDetail illegalState(IllegalShipmentStateException e) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
        problem.setTitle("Transition not allowed");
        problem.setProperty("currentStatus", e.currentStatus().name());
        return problem;
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail concurrentUpdate(ObjectOptimisticLockingFailureException e) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "The shipment was changed concurrently, please retry");
    }

    /**
     * Two first shipments of the same order raced and the unique order_id stopped the second one.
     * A retry finds the shipment of the first request.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail duplicateOrder(DataIntegrityViolationException e) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "A shipment for this order was created concurrently, please retry");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail invalid(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }
}
