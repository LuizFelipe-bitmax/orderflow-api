package com.orderflow.facade;

import com.orderflow.dto.CustomerRequest;
import com.orderflow.dto.OrderItemRequest;
import com.orderflow.dto.OrderRequest;
import com.orderflow.dto.ProductRequest;
import com.orderflow.model.Customer;
import com.orderflow.model.Order;
import com.orderflow.model.OrderStatus;
import com.orderflow.model.Product;
import com.orderflow.patterns.facade.OrderFacade;
import com.orderflow.service.CustomerService;
import com.orderflow.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@Transactional
class OrderFacadeTest {

    @Autowired
    private OrderFacade orderFacade;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private ProductService productService;

    private Customer createCustomer() {
        CustomerRequest request = new CustomerRequest();
        request.setName("Maria Silva");
        request.setEmail("maria" + System.nanoTime() + "@example.com");
        return customerService.create(request);
    }

    private Product createProduct(BigDecimal price, int stock) {
        ProductRequest request = new ProductRequest();
        request.setName("Teclado Mecanico");
        request.setDescription("Teclado mecanico RGB");
        request.setPrice(price);
        request.setStock(stock);
        return productService.create(request);
    }

    @Test
    void shouldCreateOrderAndCalculateTotal() {
        Customer customer = createCustomer();
        Product product = createProduct(new BigDecimal("50.00"), 10);

        OrderRequest request = new OrderRequest();
        request.setCustomerId(customer.getId());
        OrderItemRequest itemRequest = new OrderItemRequest();
        itemRequest.setProductId(product.getId());
        itemRequest.setQuantity(2);
        request.setItems(List.of(itemRequest));

        Order order = orderFacade.createOrder(request);

        assertNotNull(order.getId());
        assertEquals(new BigDecimal("100.00"), order.getTotalAmount());
        assertEquals(OrderStatus.CREATED, order.getStatus());
    }

    @Test
    void shouldApplyLargeOrderDiscountAutomatically() {
        Customer customer = createCustomer();
        Product product = createProduct(new BigDecimal("300.00"), 10);

        OrderRequest request = new OrderRequest();
        request.setCustomerId(customer.getId());
        OrderItemRequest itemRequest = new OrderItemRequest();
        itemRequest.setProductId(product.getId());
        itemRequest.setQuantity(3); // total = 900.00 -> desconto de 10%
        request.setItems(List.of(itemRequest));

        Order order = orderFacade.createOrder(request);

        assertEquals(new BigDecimal("900.00"), order.getTotalAmount());
        assertEquals(new BigDecimal("90.00"), order.getDiscountAmount());
        assertEquals(new BigDecimal("810.00"), order.getFinalAmount());
    }

    @Test
    void shouldFinalizeOrderAndDecreaseStock() {
        Customer customer = createCustomer();
        Product product = createProduct(new BigDecimal("20.00"), 10);

        OrderRequest request = new OrderRequest();
        request.setCustomerId(customer.getId());
        OrderItemRequest itemRequest = new OrderItemRequest();
        itemRequest.setProductId(product.getId());
        itemRequest.setQuantity(4);
        request.setItems(List.of(itemRequest));

        Order order = orderFacade.createOrder(request);
        Order finalizedOrder = orderFacade.finalizeOrder(order.getId());

        assertEquals(OrderStatus.COMPLETED, finalizedOrder.getStatus());

        Product updatedProduct = productService.findById(product.getId());
        assertEquals(6, updatedProduct.getStock());
    }
}
