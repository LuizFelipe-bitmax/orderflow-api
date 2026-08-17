package com.orderflow.patterns.strategy;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Aplica um desconto maior para pedidos de alto valor.
 * Regra de negocio: 10% de desconto para pedidos acima de R$500.
 */
@Component
public class LargeOrderDiscountStrategy implements DiscountStrategy {

    public static final String TYPE = "LARGE_ORDER";

    private static final BigDecimal PERCENTAGE = new BigDecimal("0.10");

    @Override
    public BigDecimal calculateDiscount(BigDecimal totalAmount) {
        return totalAmount.multiply(PERCENTAGE).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public String getType() {
        return TYPE;
    }
}
