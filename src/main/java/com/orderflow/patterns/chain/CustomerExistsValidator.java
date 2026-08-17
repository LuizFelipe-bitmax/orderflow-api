package com.orderflow.patterns.chain;

import com.orderflow.dto.OrderRequest;
import com.orderflow.exception.ResourceNotFoundException;
import com.orderflow.repository.CustomerRepository;
import org.springframework.stereotype.Component;

/**
 * Verifica se o cliente informado no pedido existe na base de dados.
 */
@Component
public class CustomerExistsValidator extends OrderValidationHandler {

    private final CustomerRepository customerRepository;

    public CustomerExistsValidator(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Override
    protected void validate(OrderRequest request) {
        if (request.getCustomerId() == null
                || !customerRepository.existsById(request.getCustomerId())) {
            throw new ResourceNotFoundException(
                    "Cliente nao encontrado com id: " + request.getCustomerId());
        }
    }
}
