package com.orderflow.controller;

import com.orderflow.dto.OrderRequest;
import com.orderflow.dto.OrderStatusUpdateRequest;
import com.orderflow.model.Order;
import com.orderflow.patterns.facade.OrderFacade;
import com.orderflow.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * O Controller conhece apenas a OrderFacade para criacao e finalizacao
 * de pedidos -- ele nao conhece a cadeia de validacao, as estrategias
 * de desconto nem os detalhes de persistencia. Para operacoes simples
 * de leitura/atualizacao de status, o OrderService e utilizado
 * diretamente, pois nao ha orquestracao complexa envolvida.
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderFacade orderFacade;
    private final OrderService orderService;

    public OrderController(OrderFacade orderFacade, OrderService orderService) {
        this.orderFacade = orderFacade;
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<Order> create(@Valid @RequestBody OrderRequest request) {
        Order created = orderFacade.createOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<Order>> findAll() {
        return ResponseEntity.ok(orderService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Order> findById(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.findById(id));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<Order> updateStatus(@PathVariable Long id,
                                               @Valid @RequestBody OrderStatusUpdateRequest request) {
        return ResponseEntity.ok(orderService.updateStatus(id, request.getStatus()));
    }

    @PostMapping("/{id}/finalize")
    public ResponseEntity<Order> finalize(@PathVariable Long id) {
        return ResponseEntity.ok(orderFacade.finalizeOrder(id));
    }
}
