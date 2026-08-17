package com.orderflow.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.orderflow.dto.CustomerRequest;
import com.orderflow.dto.OrderItemRequest;
import com.orderflow.dto.OrderRequest;
import com.orderflow.dto.OrderStatusUpdateRequest;
import com.orderflow.dto.ProductRequest;
import com.orderflow.model.OrderStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderFlowControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldCreateAndListCustomers() throws Exception {
        CustomerRequest request = new CustomerRequest();
        request.setName("Joao Souza");
        request.setEmail("joao" + System.nanoTime() + "@example.com");

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("Joao Souza"));

        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRejectCustomerWithInvalidEmail() throws Exception {
        CustomerRequest request = new CustomerRequest();
        request.setName("Cliente Invalido");
        request.setEmail("email-invalido");

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldCreateProduct() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setName("Monitor 24 polegadas");
        request.setDescription("Monitor Full HD");
        request.setPrice(new BigDecimal("899.90"));
        request.setStock(15);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("Monitor 24 polegadas"));
    }

    @Test
    void shouldRejectProductWithNegativePrice() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setName("Produto invalido");
        request.setDescription("Descricao");
        request.setPrice(new BigDecimal("-10.00"));
        request.setStock(5);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnNotFoundForNonExistentOrder() throws Exception {
        mockMvc.perform(get("/api/orders/99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnNotFoundForNonExistentCustomer() throws Exception {
        mockMvc.perform(get("/api/customers/99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnNotFoundForNonExistentProduct() throws Exception {
        mockMvc.perform(get("/api/products/99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectProductWithNegativeStock() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setName("Produto com estoque invalido");
        request.setDescription("Descricao");
        request.setPrice(new BigDecimal("10.00"));
        request.setStock(-5);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectDuplicateEmailOnCreate() throws Exception {
        String email = "duplicado" + System.nanoTime() + "@example.com";

        CustomerRequest first = new CustomerRequest();
        first.setName("Primeiro Cliente");
        first.setEmail(email);
        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isCreated());

        CustomerRequest second = new CustomerRequest();
        second.setName("Segundo Cliente");
        second.setEmail(email);
        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(second)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectDuplicateEmailOnUpdate() throws Exception {
        Long joaoId = createCustomerAndGetId("Joao", "joao" + System.nanoTime() + "@example.com");
        String mariaEmail = "maria" + System.nanoTime() + "@example.com";
        createCustomerAndGetId("Maria", mariaEmail);

        CustomerRequest update = new CustomerRequest();
        update.setName("Joao");
        update.setEmail(mariaEmail);

        mockMvc.perform(put("/api/customers/{id}", joaoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldAllowUpdateKeepingSameEmail() throws Exception {
        String email = "mesmo" + System.nanoTime() + "@example.com";
        Long id = createCustomerAndGetId("Nome Antigo", email);

        CustomerRequest update = new CustomerRequest();
        update.setName("Nome Novo");
        update.setEmail(email);

        mockMvc.perform(put("/api/customers/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Nome Novo"));
    }

    @Test
    void shouldCreateOrderFinalizeAndUpdateStatusViaHttp() throws Exception {
        Long customerId = createCustomerAndGetId("Cliente Pedido", "pedido" + System.nanoTime() + "@example.com");
        Long productId = createProductAndGetId("Produto Pedido", new BigDecimal("50.00"), 10);

        OrderRequest orderRequest = new OrderRequest();
        orderRequest.setCustomerId(customerId);
        OrderItemRequest itemRequest = new OrderItemRequest();
        itemRequest.setProductId(productId);
        itemRequest.setQuantity(2);
        orderRequest.setItems(List.of(itemRequest));

        MvcResult createResult = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.totalAmount").value(100.00))
                .andReturn();

        JsonNode createdOrder = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long orderId = createdOrder.get("id").asLong();

        mockMvc.perform(post("/api/orders/{id}/finalize", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(get("/api/products/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(8));
    }

    @Test
    void shouldUpdateOrderStatusViaHttp() throws Exception {
        Long customerId = createCustomerAndGetId("Cliente Status", "status" + System.nanoTime() + "@example.com");
        Long productId = createProductAndGetId("Produto Status", new BigDecimal("30.00"), 5);

        OrderRequest orderRequest = new OrderRequest();
        orderRequest.setCustomerId(customerId);
        OrderItemRequest itemRequest = new OrderItemRequest();
        itemRequest.setProductId(productId);
        itemRequest.setQuantity(1);
        orderRequest.setItems(List.of(itemRequest));

        MvcResult createResult = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode createdOrder = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long orderId = createdOrder.get("id").asLong();

        OrderStatusUpdateRequest statusUpdate = new OrderStatusUpdateRequest();
        statusUpdate.setStatus(OrderStatus.CANCELLED);

        mockMvc.perform(put("/api/orders/{id}/status", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusUpdate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void shouldRejectOrderWithInsufficientStock() throws Exception {
        Long customerId = createCustomerAndGetId("Cliente Estoque", "estoque" + System.nanoTime() + "@example.com");
        Long productId = createProductAndGetId("Produto Escasso", new BigDecimal("15.00"), 2);

        OrderRequest orderRequest = new OrderRequest();
        orderRequest.setCustomerId(customerId);
        OrderItemRequest itemRequest = new OrderItemRequest();
        itemRequest.setProductId(productId);
        itemRequest.setQuantity(10); // maior que o estoque disponivel
        orderRequest.setItems(List.of(itemRequest));

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectOrderWithInvalidDiscountType() throws Exception {
        Long customerId = createCustomerAndGetId("Cliente Desconto", "desconto" + System.nanoTime() + "@example.com");
        Long productId = createProductAndGetId("Produto Desconto", new BigDecimal("20.00"), 10);

        OrderRequest orderRequest = new OrderRequest();
        orderRequest.setCustomerId(customerId);
        OrderItemRequest itemRequest = new OrderItemRequest();
        itemRequest.setProductId(productId);
        itemRequest.setQuantity(1);
        orderRequest.setItems(List.of(itemRequest));
        orderRequest.setDiscountType("BANANA");

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectOrderForNonExistentCustomer() throws Exception {
        Long productId = createProductAndGetId("Produto Sem Cliente", new BigDecimal("20.00"), 10);

        OrderRequest orderRequest = new OrderRequest();
        orderRequest.setCustomerId(999999L);
        OrderItemRequest itemRequest = new OrderItemRequest();
        itemRequest.setProductId(productId);
        itemRequest.setQuantity(1);
        orderRequest.setItems(List.of(itemRequest));

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderRequest)))
                .andExpect(status().isNotFound());
    }

    // ---- helpers ----

    private Long createCustomerAndGetId(String name, String email) throws Exception {
        CustomerRequest request = new CustomerRequest();
        request.setName(name);
        request.setEmail(email);

        MvcResult result = mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }

    private Long createProductAndGetId(String name, BigDecimal price, int stock) throws Exception {
        ProductRequest request = new ProductRequest();
        request.setName(name);
        request.setDescription("Descricao de " + name);
        request.setPrice(price);
        request.setStock(stock);

        MvcResult result = mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }
}
