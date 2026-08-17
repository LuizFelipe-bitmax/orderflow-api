package com.orderflow.patterns.strategy;

import java.math.BigDecimal;

/**
 * Padrao Strategy.
 *
 * Define o contrato para as diferentes politicas de desconto que podem
 * ser aplicadas a um pedido. Cada implementacao encapsula uma regra de
 * calculo diferente, permitindo trocar o algoritmo de desconto em tempo
 * de execucao sem alterar a logica de criacao/finalizacao do pedido
 * (ver OrderFacade).
 */
public interface DiscountStrategy {

    /**
     * Calcula o valor do desconto (nao o valor final) com base no total
     * bruto do pedido.
     *
     * @param totalAmount valor total do pedido antes do desconto
     * @return valor do desconto a ser subtraido do total
     */
    BigDecimal calculateDiscount(BigDecimal totalAmount);

    /**
     * Identificador unico da estrategia, usado para selecao dinamica
     * (ex.: via requisicao do cliente ou pela DiscountStrategySelector).
     */
    String getType();
}
