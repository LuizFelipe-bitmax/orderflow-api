package com.orderflow.patterns.chain;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

/**
 * Monta a cadeia de validadores de pedido na ordem correta.
 *
 * Este componente e um Bean Spring (singleton por padrao), responsavel
 * apenas por conectar os elos (setNext) uma unica vez, na inicializacao
 * da aplicacao. A OrderFacade utiliza o metodo getChain() para obter o
 * primeiro elo e disparar a validacao completa.
 *
 * Ordem escolhida:
 * 1. CustomerExistsValidator     -> falha rapido se o cliente nao existe
 * 2. OrderItemsValidator         -> garante que ha itens e quantidades validas
 * 3. ProductsAvailableValidator  -> garante que os produtos existem e tem estoque
 * 4. MinimumOrderValueValidator  -> garante o valor minimo do pedido
 */
@Component
public class OrderValidationChainBuilder {

    private final CustomerExistsValidator customerExistsValidator;
    private final OrderItemsValidator orderItemsValidator;
    private final ProductsAvailableValidator productsAvailableValidator;
    private final MinimumOrderValueValidator minimumOrderValueValidator;

    private OrderValidationHandler chain;

    public OrderValidationChainBuilder(CustomerExistsValidator customerExistsValidator,
                                        OrderItemsValidator orderItemsValidator,
                                        ProductsAvailableValidator productsAvailableValidator,
                                        MinimumOrderValueValidator minimumOrderValueValidator) {
        this.customerExistsValidator = customerExistsValidator;
        this.orderItemsValidator = orderItemsValidator;
        this.productsAvailableValidator = productsAvailableValidator;
        this.minimumOrderValueValidator = minimumOrderValueValidator;
    }

    @PostConstruct
    private void buildChain() {
        customerExistsValidator
                .setNext(orderItemsValidator)
                .setNext(productsAvailableValidator)
                .setNext(minimumOrderValueValidator);

        this.chain = customerExistsValidator;
    }

    public OrderValidationHandler getChain() {
        return chain;
    }
}
