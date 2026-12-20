package io.github.ucankucuk.saga.payment.adapter.in.web;

import io.github.ucankucuk.saga.payment.application.port.in.AuthorizePaymentUseCase;
import io.github.ucankucuk.saga.payment.application.port.in.AuthorizePaymentUseCase.AuthorizePaymentCommand;
import io.github.ucankucuk.saga.payment.application.port.in.FindPaymentQuery;
import io.github.ucankucuk.saga.payment.application.port.in.PaymentLifecycleUseCase;
import io.github.ucankucuk.saga.payment.domain.CustomerId;
import io.github.ucankucuk.saga.payment.domain.OrderId;
import io.github.ucankucuk.saga.payment.domain.PaymentId;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
class PaymentController {

    private final AuthorizePaymentUseCase authorizePayment;
    private final PaymentLifecycleUseCase lifecycle;
    private final FindPaymentQuery findPayment;

    PaymentController(
            AuthorizePaymentUseCase authorizePayment, PaymentLifecycleUseCase lifecycle, FindPaymentQuery findPayment) {
        this.authorizePayment = authorizePayment;
        this.lifecycle = lifecycle;
        this.findPayment = findPayment;
    }

    /**
     * 201 when this call created the payment, 200 when the order already had the same payment. A
     * declined payment is still a created resource: the decline is a business answer, not an error.
     */
    @PostMapping
    ResponseEntity<PaymentResponse> authorize(@Valid @RequestBody AuthorizePaymentRequest request) {
        var result = authorizePayment.authorize(new AuthorizePaymentCommand(
                OrderId.of(request.orderId()),
                CustomerId.of(request.customerId()),
                request.amount().toDomain()));
        var body = PaymentResponse.from(result.payment());
        return result.created()
                ? ResponseEntity.created(URI.create("/api/payments/" + body.id()))
                        .body(body)
                : ResponseEntity.ok(body);
    }

    @GetMapping("/{id}")
    PaymentResponse get(@PathVariable String id) {
        return PaymentResponse.from(findPayment.getPayment(PaymentId.of(id)));
    }

    @GetMapping
    List<PaymentResponse> findByOrder(@RequestParam String orderId) {
        return findPayment.findByOrder(OrderId.of(orderId)).stream()
                .map(PaymentResponse::from)
                .toList();
    }

    @PostMapping("/{id}/capture")
    PaymentResponse capture(@PathVariable String id) {
        return PaymentResponse.from(lifecycle.capture(PaymentId.of(id)));
    }

    @PostMapping("/{id}/cancel")
    PaymentResponse cancel(@PathVariable String id) {
        return PaymentResponse.from(lifecycle.cancel(PaymentId.of(id)));
    }

    @PostMapping("/{id}/refund")
    PaymentResponse refund(@PathVariable String id) {
        return PaymentResponse.from(lifecycle.refund(PaymentId.of(id)));
    }
}
