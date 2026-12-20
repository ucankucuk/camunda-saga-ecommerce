package io.github.ucankucuk.saga.customer.adapter.in.web;

import io.github.ucankucuk.saga.customer.application.port.in.ChangeCustomerStatusUseCase;
import io.github.ucankucuk.saga.customer.application.port.in.FindCustomerQuery;
import io.github.ucankucuk.saga.customer.application.port.in.RegisterCustomerUseCase;
import io.github.ucankucuk.saga.customer.application.port.in.RegisterCustomerUseCase.RegisterCustomerCommand;
import io.github.ucankucuk.saga.customer.domain.CustomerId;
import io.github.ucankucuk.saga.customer.domain.EmailAddress;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers")
class CustomerController {

    private final RegisterCustomerUseCase registerCustomer;
    private final ChangeCustomerStatusUseCase changeStatus;
    private final FindCustomerQuery findCustomer;

    CustomerController(
            RegisterCustomerUseCase registerCustomer,
            ChangeCustomerStatusUseCase changeStatus,
            FindCustomerQuery findCustomer) {
        this.registerCustomer = registerCustomer;
        this.changeStatus = changeStatus;
        this.findCustomer = findCustomer;
    }

    @PostMapping
    ResponseEntity<CustomerResponse> register(@Valid @RequestBody RegisterCustomerRequest request) {
        var customer = registerCustomer.registerCustomer(new RegisterCustomerCommand(
                request.fullName(),
                new EmailAddress(request.email()),
                request.shippingAddress().toDomain(),
                request.creditLimit().toDomain()));
        return ResponseEntity.created(URI.create("/api/customers/" + customer.id()))
                .body(CustomerResponse.from(customer));
    }

    @GetMapping("/{id}")
    CustomerResponse get(@PathVariable String id) {
        return CustomerResponse.from(findCustomer.getCustomer(CustomerId.of(id)));
    }

    /** A state change is a command on the aggregate, so it is a POST to a sub-resource, not a PATCH of a field. */
    @PostMapping("/{id}/block")
    CustomerResponse block(@PathVariable String id) {
        return CustomerResponse.from(changeStatus.block(CustomerId.of(id)));
    }

    @PostMapping("/{id}/unblock")
    CustomerResponse unblock(@PathVariable String id) {
        return CustomerResponse.from(changeStatus.unblock(CustomerId.of(id)));
    }
}
