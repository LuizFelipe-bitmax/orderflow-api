package com.orderflow.patterns.facade;

import com.orderflow.dto.OrderRequest;
import com.orderflow.model.Customer;
import com.orderflow.model.Order;
import com.orderflow.patterns.chain.OrderValidationChainBuilder;
import com.orderflow.patterns.strategy.DiscountStrategy;
import com.orderflow.patterns.strategy.DiscountStrategySelector;
import com.orderflow.service.CustomerService;
import com.orderflow.service.OrderService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Padrao Facade.
 *
 * Centraliza e simplifica o processo completo de criacao e finalizacao
 * de um pedido, coordenando os subsistemas envolvidos:
 *
 * 1. Validacao do pedido (Chain of Responsibility)
 * 2. Verificacao do cliente (CustomerService)
 * 3. Montagem do pedido e dos itens (OrderService)
 * 4. Calculo e aplicacao do desconto (Strategy)
 * 5. Persistencia do pedido (OrderService)
 * 6. Finalizacao do pedido, com baixa de estoque (OrderService)
 *
 * O OrderController conhece apenas esta Facade -- ele nao precisa
 * saber como o pedido e validado, como o desconto e escolhido ou como
 * o estoque e atualizado. Isso reduz o acoplamento entre a camada web
 * e as regras de negocio.
 */
@Component
public class OrderFacade {

    private final CustomerService customerService;
    private final OrderService orderService;
    private final OrderValidationChainBuilder validationChainBuilder;
    private final DiscountStrategySelector discountStrategySelector;

    public OrderFacade(CustomerService customerService,
                        OrderService orderService,
                        OrderValidationChainBuilder validationChainBuilder,
                        DiscountStrategySelector discountStrategySelector) {
        this.customerService = customerService;
        this.orderService = orderService;
        this.validationChainBuilder = validationChainBuilder;
        this.discountStrategySelector = discountStrategySelector;
    }

    /**
     * Cria um pedido completo: valida, monta, calcula total, aplica
     * desconto e persiste. O pedido e criado com status CREATED.
     */
    public Order createOrder(OrderRequest request) {
        validationChainBuilder.getChain().handle(request);

        Customer customer = customerService.findById(request.getCustomerId());
        Order order = orderService.buildOrder(customer, request.getItems());

        DiscountStrategy discountStrategy =
                discountStrategySelector.select(request.getDiscountType(), order.getTotalAmount());
        BigDecimal discount = discountStrategy.calculateDiscount(order.getTotalAmount());

        order.setDiscountAmount(discount);
        order.setFinalAmount(order.getTotalAmount().subtract(discount));

        return orderService.save(order);
    }

    /**
     * Finaliza um pedido ja existente: muda o status para COMPLETED e
     * realiza a baixa de estoque dos produtos envolvidos.
     */
    public Order finalizeOrder(Long orderId) {
        Order order = orderService.findById(orderId);
        return orderService.finalizeOrder(order);
    }
}
