package io.github.ucankucuk.saga.customer.application;

import io.github.ucankucuk.saga.customer.application.port.in.ChangeCustomerStatusUseCase;
import io.github.ucankucuk.saga.customer.application.port.in.FindCustomerQuery;
import io.github.ucankucuk.saga.customer.application.port.in.RegisterCustomerUseCase;
import io.github.ucankucuk.saga.customer.application.port.out.CustomerRepository;
import io.github.ucankucuk.saga.customer.domain.Customer;
import io.github.ucankucuk.saga.customer.domain.CustomerId;
import java.util.function.Consumer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class CustomerService implements RegisterCustomerUseCase, ChangeCustomerStatusUseCase, FindCustomerQuery {

    private final CustomerRepository customers;

    CustomerService(CustomerRepository customers) {
        this.customers = customers;
    }

    @Override
    public Customer registerCustomer(RegisterCustomerCommand command) {
        if (customers.existsByEmail(command.email())) {
            throw new DuplicateEmailException(command.email());
        }
        return customers.save(Customer.register(
                command.fullName(), command.email(), command.shippingAddress(), command.creditLimit()));
    }

    @Override
    public Customer block(CustomerId id) {
        return change(id, Customer::block);
    }

    @Override
    public Customer unblock(CustomerId id) {
        return change(id, Customer::unblock);
    }

    @Override
    @Transactional(readOnly = true)
    public Customer getCustomer(CustomerId id) {
        return load(id);
    }

    /** Load, change through a business method, save: the shape of every command on an aggregate. */
    private Customer change(CustomerId id, Consumer<Customer> action) {
        var customer = load(id);
        action.accept(customer);
        return customers.save(customer);
    }

    private Customer load(CustomerId id) {
        return customers.findById(id).orElseThrow(() -> new CustomerNotFoundException(id));
    }
}
