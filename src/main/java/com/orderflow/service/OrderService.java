package com.orderflow.service;

import com.orderflow.dto.OrderItemRequest;
import com.orderflow.exception.BusinessException;
import com.orderflow.exception.ResourceNotFoundException;
import com.orderflow.model.*;
import com.orderflow.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Regras de negocio e persistencia relacionadas a pedidos.
 *
 * Observacao: a orquestracao entre CustomerService, ProductService,
 * a cadeia de validacao e a estrategia de desconto fica a cargo da
 * OrderFacade (padrao Facade). Este service cuida apenas da logica
 * intrinseca ao pedido em si (montagem, calculo, persistencia,
 * mudanca de status).
 */
@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductService productService;

    public OrderService(OrderRepository orderRepository, ProductService productService) {
        this.orderRepository = orderRepository;
        this.productService = productService;
    }

    /**
     * Monta a entidade Order a partir do cliente e da lista de itens,
     * calculando subtotal de cada item e o total bruto do pedido.
     * Nao persiste nem aplica desconto -- isso e feito pela Facade,
     * apos a aplicacao da DiscountStrategy.
     */
    public Order buildOrder(Customer customer, List<OrderItemRequest> itemRequests) {
        Order order = new Order(customer);

        BigDecimal total = BigDecimal.ZERO;
        for (OrderItemRequest itemRequest : itemRequests) {
            Product product = productService.findById(itemRequest.getProductId());

            OrderItem item = new OrderItem(product, itemRequest.getQuantity(), product.getPrice());
            order.addItem(item);

            total = total.add(item.getSubtotal());
        }

        order.setTotalAmount(total);
        return order;
    }

    public Order save(Order order) {
        return orderRepository.save(order);
    }

    public List<Order> findAll() {
        return orderRepository.findAll();
    }

    public Order findById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido nao encontrado com id: " + id));
    }

    public Order updateStatus(Long id, OrderStatus newStatus) {
        Order order = findById(id);
        guardAgainstFinalizedOrderChange(order);
        order.setStatus(newStatus);
        return orderRepository.save(order);
    }

    /**
     * Finaliza o pedido: muda o status para COMPLETED e da baixa no
     * estoque dos produtos envolvidos. So pode ser chamado sobre um
     * pedido que ja foi validado pela chain (via Facade).
     */
    @Transactional
    public Order finalizeOrder(Order order) {
        guardAgainstFinalizedOrderChange(order);

        for (OrderItem item : order.getItems()) {
            productService.decreaseStock(item.getProduct(), item.getQuantity());
        }

        order.setStatus(OrderStatus.COMPLETED);
        return orderRepository.save(order);
    }

    private void guardAgainstFinalizedOrderChange(Order order) {
        if (order.getStatus() == OrderStatus.COMPLETED || order.getStatus() == OrderStatus.CANCELLED) {
            throw new BusinessException(
                    "Nao e possivel alterar um pedido que ja esta " + order.getStatus());
        }
    }
}
