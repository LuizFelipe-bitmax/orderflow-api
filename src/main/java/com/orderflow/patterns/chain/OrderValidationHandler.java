package com.orderflow.patterns.chain;

import com.orderflow.dto.OrderRequest;

/**
 * Padrao Chain of Responsibility.
 *
 * Classe abstrata base para os validadores de pedido. Cada validador
 * concreto verifica uma unica regra de negocio; se a regra for
 * atendida, o processamento e repassado ao proximo elo da cadeia.
 * Caso contrario, uma BusinessException e lancada, interrompendo a
 * cadeia imediatamente.
 *
 * Isso evita um metodo unico e gigante cheio de "if" para validar
 * um pedido, permitindo adicionar, remover ou reordenar regras de
 * forma independente.
 */
public abstract class OrderValidationHandler {

    private OrderValidationHandler next;

    public OrderValidationHandler setNext(OrderValidationHandler next) {
        this.next = next;
        return next;
    }

    public void handle(OrderRequest request) {
        validate(request);
        if (next != null) {
            next.handle(request);
        }
    }

    /**
     * Executa a validacao especifica deste elo da cadeia.
     * Deve lancar BusinessException ou ResourceNotFoundException
     * caso a regra nao seja atendida.
     */
    protected abstract void validate(OrderRequest request);
}
