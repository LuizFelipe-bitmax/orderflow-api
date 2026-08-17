package com.orderflow.patterns.strategy;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Estrategia padrao: nenhum desconto e aplicado.
 * Usada quando o pedido nao se enquadra em nenhuma regra promocional.
 */
@Component
public class NoDiscountStrategy implements DiscountStrategy {

    public static final String TYPE = "NONE";

    @Override
    public BigDecimal calculateDiscount(BigDecimal totalAmount) {
        return BigDecimal.ZERO;
    }

    @Override
    public String getType() {
        return TYPE;
    }
}
