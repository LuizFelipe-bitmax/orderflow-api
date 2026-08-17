package com.orderflow.patterns.strategy;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Aplica um desconto percentual fixo sobre o valor total do pedido.
 * Regra de negocio: 5% de desconto para pedidos entre R$100 e R$500.
 */
@Component
public class PercentageDiscountStrategy implements DiscountStrategy {

    public static final String TYPE = "PERCENTAGE";

    private static final BigDecimal PERCENTAGE = new BigDecimal("0.05");

    @Override
    public BigDecimal calculateDiscount(BigDecimal totalAmount) {
        return totalAmount.multiply(PERCENTAGE).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public String getType() {
        return TYPE;
    }
}
