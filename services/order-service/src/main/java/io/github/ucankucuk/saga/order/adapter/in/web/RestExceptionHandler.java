package io.github.ucankucuk.saga.order.adapter.in.web;

import io.github.ucankucuk.saga.order.application.ConflictingOrderException;
import io.github.ucankucuk.saga.order.application.DependencyUnavailableException;
import io.github.ucankucuk.saga.order.application.OrderNotFoundException;
import io.github.ucankucuk.saga.order.application.OrderPlacementRejectedException;
import io.github.ucankucuk.saga.order.domain.IllegalOrderStateException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps application and domain errors to RFC 9457 problem details. */
@RestControllerAdvice
class RestExceptionHandler {

    @ExceptionHandler(OrderNotFoundException.class)
    ProblemDetail notFound(OrderNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    /** The request is well formed, but the customer or the products do not allow the order. */
    @ExceptionHandler(OrderPlacementRejectedException.class)
    ProblemDetail placementRejected(OrderPlacementRejectedException e) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
        problem.setTitle("Order cannot be placed");
        problem.setProperty("reason", e.reason().name());
        if (!e.productIds().isEmpty()) {
            problem.setProperty("productIds", e.productIds());
        }
        return problem;
    }

    @ExceptionHandler(ConflictingOrderException.class)
    ProblemDetail conflictingOrder(ConflictingOrderException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(IllegalOrderStateException.class)
    ProblemDetail illegalState(IllegalOrderStateException e) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
        problem.setTitle("Transition not allowed");
        problem.setProperty("currentStatus", e.currentStatus().name());
        return problem;
    }

    /** A dependency timed out or failed: retriable, so 503 with a Retry-After hint. */
    @ExceptionHandler(DependencyUnavailableException.class)
    ResponseEntity<ProblemDetail> dependencyUnavailable(DependencyUnavailableException e) {
        var problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE, e.dependency() + " is not available, please retry");
        problem.setProperty("dependency", e.dependency());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .header(HttpHeaders.RETRY_AFTER, "1")
                .body(problem);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail concurrentUpdate(ObjectOptimisticLockingFailureException e) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "The order was changed concurrently, please retry");
    }

    /**
     * Two first requests with the same idempotency key raced and the unique constraint stopped the
     * second one. A retry finds the order of the first request.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail duplicateRequest(DataIntegrityViolationException e) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "An order with this idempotency key was placed concurrently, please retry");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail invalid(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }
}
