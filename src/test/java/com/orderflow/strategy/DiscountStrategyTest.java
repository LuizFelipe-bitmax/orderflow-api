package com.orderflow.strategy;

import com.orderflow.exception.BusinessException;
import com.orderflow.patterns.strategy.DiscountStrategy;
import com.orderflow.patterns.strategy.DiscountStrategySelector;
import com.orderflow.patterns.strategy.LargeOrderDiscountStrategy;
import com.orderflow.patterns.strategy.NoDiscountStrategy;
import com.orderflow.patterns.strategy.PercentageDiscountStrategy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DiscountStrategyTest {

    @Test
    void noDiscountStrategyShouldReturnZero() {
        NoDiscountStrategy strategy = new NoDiscountStrategy();
        BigDecimal discount = strategy.calculateDiscount(new BigDecimal("200.00"));
        assertEquals(new BigDecimal("0"), discount.stripTrailingZeros());
    }

    @Test
    void percentageDiscountStrategyShouldApplyFivePercent() {
        PercentageDiscountStrategy strategy = new PercentageDiscountStrategy();
        BigDecimal discount = strategy.calculateDiscount(new BigDecimal("200.00"));
        assertEquals(new BigDecimal("10.00"), discount);
    }

    @Test
    void largeOrderDiscountStrategyShouldApplyTenPercent() {
        LargeOrderDiscountStrategy strategy = new LargeOrderDiscountStrategy();
        BigDecimal discount = strategy.calculateDiscount(new BigDecimal("1000.00"));
        assertEquals(new BigDecimal("100.00"), discount);
    }

    private DiscountStrategySelector buildSelector() {
        List<DiscountStrategy> strategies = List.of(
                new NoDiscountStrategy(),
                new PercentageDiscountStrategy(),
                new LargeOrderDiscountStrategy()
        );
        return new DiscountStrategySelector(strategies);
    }

    @Test
    void selectorShouldChooseNoDiscountBelow100() {
        DiscountStrategySelector selector = buildSelector();
        DiscountStrategy strategy = selector.select(null, new BigDecimal("99.99"));
        assertEquals(NoDiscountStrategy.TYPE, strategy.getType());
    }

    @Test
    void selectorShouldChoosePercentageAt100() {
        DiscountStrategySelector selector = buildSelector();
        DiscountStrategy strategy = selector.select(null, new BigDecimal("100.00"));
        assertEquals(PercentageDiscountStrategy.TYPE, strategy.getType());
    }

    @Test
    void selectorShouldChoosePercentageAt500() {
        DiscountStrategySelector selector = buildSelector();
        DiscountStrategy strategy = selector.select(null, new BigDecimal("500.00"));
        assertEquals(PercentageDiscountStrategy.TYPE, strategy.getType());
    }

    @Test
    void selectorShouldChooseLargeOrderAbove500() {
        DiscountStrategySelector selector = buildSelector();
        DiscountStrategy strategy = selector.select(null, new BigDecimal("500.01"));
        assertEquals(LargeOrderDiscountStrategy.TYPE, strategy.getType());
    }

    @Test
    void selectorShouldRejectUnknownDiscountType() {
        DiscountStrategySelector selector = buildSelector();
        assertThrows(BusinessException.class,
                () -> selector.select("BANANA", new BigDecimal("200.00")));
    }
}
