package com.orderflow.chain;

import com.orderflow.dto.OrderItemRequest;
import com.orderflow.dto.OrderRequest;
import com.orderflow.exception.BusinessException;
import com.orderflow.exception.ResourceNotFoundException;
import com.orderflow.model.Product;
import com.orderflow.patterns.chain.*;
import com.orderflow.repository.CustomerRepository;
import com.orderflow.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OrderValidationChainTest {

    private CustomerRepository customerRepository;
    private ProductRepository productRepository;
    private OrderValidationHandler chain;

    @BeforeEach
    void setUp() {
        customerRepository = mock(CustomerRepository.class);
        productRepository = mock(ProductRepository.class);

        CustomerExistsValidator customerExistsValidator = new CustomerExistsValidator(customerRepository);
        OrderItemsValidator orderItemsValidator = new OrderItemsValidator();
        ProductsAvailableValidator productsAvailableValidator = new ProductsAvailableValidator(productRepository);
        MinimumOrderValueValidator minimumOrderValueValidator = new MinimumOrderValueValidator(productRepository);

        customerExistsValidator
                .setNext(orderItemsValidator)
                .setNext(productsAvailableValidator)
                .setNext(minimumOrderValueValidator);

        chain = customerExistsValidator;
    }

    private OrderRequest buildValidRequest() {
        OrderRequest request = new OrderRequest();
        request.setCustomerId(1L);

        OrderItemRequest itemRequest = new OrderItemRequest();
        itemRequest.setProductId(1L);
        itemRequest.setQuantity(2);
        request.setItems(List.of(itemRequest));
        return request;
    }

    @Test
    void shouldPassWhenOrderIsValid() {
        when(customerRepository.existsById(1L)).thenReturn(true);
        Product product = new Product("Mouse", "Mouse gamer", new BigDecimal("50.00"), 10);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertDoesNotThrow(() -> chain.handle(buildValidRequest()));
    }

    @Test
    void shouldThrowWhenCustomerDoesNotExist() {
        when(customerRepository.existsById(1L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> chain.handle(buildValidRequest()));
    }

    @Test
    void shouldThrowWhenProductDoesNotExist() {
        when(customerRepository.existsById(1L)).thenReturn(true);
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> chain.handle(buildValidRequest()));
    }

    @Test
    void shouldThrowWhenQuantityIsInvalid() {
        when(customerRepository.existsById(1L)).thenReturn(true);

        OrderRequest request = buildValidRequest();
        request.getItems().get(0).setQuantity(0);

        assertThrows(BusinessException.class, () -> chain.handle(request));
    }

    @Test
    void shouldThrowWhenStockIsInsufficient() {
        when(customerRepository.existsById(1L)).thenReturn(true);
        Product product = new Product("Mouse", "Mouse gamer", new BigDecimal("50.00"), 1);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        OrderRequest request = buildValidRequest();
        request.getItems().get(0).setQuantity(5); // maior que o estoque (1)

        assertThrows(BusinessException.class, () -> chain.handle(request));
    }

    @Test
    void shouldThrowWhenProductIsInactive() {
        when(customerRepository.existsById(1L)).thenReturn(true);
        Product product = new Product("Mouse", "Mouse gamer", new BigDecimal("50.00"), 10);
        product.setActive(false);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertThrows(BusinessException.class, () -> chain.handle(buildValidRequest()));
    }

    @Test
    void shouldThrowWhenTotalIsBelowMinimumOrderValue() {
        when(customerRepository.existsById(1L)).thenReturn(true);
        // Preco muito baixo para que quantidade x preco fique abaixo do minimo (R$ 1,00)
        Product product = new Product("Clipe", "Clipe de papel", new BigDecimal("0.10"), 10);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        OrderRequest request = buildValidRequest();
        request.getItems().get(0).setQuantity(1); // total = 0.10, abaixo do minimo de 1.00

        assertThrows(BusinessException.class, () -> chain.handle(request));
    }
}
