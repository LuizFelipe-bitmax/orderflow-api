package com.orderflow.patterns.strategy;

import com.orderflow.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Componente responsavel por selecionar, em tempo de execucao, qual
 * DiscountStrategy sera utilizada.
 *
 * O Spring injeta automaticamente todas as implementacoes de
 * DiscountStrategy disponiveis no contexto (Dependency Injection),
 * e este seletor as organiza em um mapa por tipo, evitando qualquer
 * "if/else" na logica de negocio principal (OrderFacade).
 *
 * Se o cliente nao informar explicitamente qual estrategia usar, o
 * seletor aplica uma regra automatica baseada no valor do pedido.
 */
@Component
public class DiscountStrategySelector {

    private final Map<String, DiscountStrategy> strategies;

    public DiscountStrategySelector(List<DiscountStrategy> discountStrategies) {
        this.strategies = discountStrategies.stream()
                .collect(Collectors.toMap(DiscountStrategy::getType, Function.identity()));
    }

    /**
     * Retorna a estrategia pelo tipo informado. Caso o tipo nao seja
     * informado (nulo), seleciona automaticamente com base no valor
     * total. Caso seja informado mas nao corresponda a nenhuma
     * estrategia conhecida, rejeita a requisicao (400) em vez de
     * ignorar o valor silenciosamente.
     */
    public DiscountStrategy select(String requestedType, BigDecimal totalAmount) {
        if (requestedType == null) {
            return selectAutomatically(totalAmount);
        }

        DiscountStrategy strategy = strategies.get(requestedType.toUpperCase());
        if (strategy == null) {
            throw new BusinessException(
                    "discountType invalido: " + requestedType
                            + ". Valores aceitos: " + strategies.keySet());
        }
        return strategy;
    }

    private DiscountStrategy selectAutomatically(BigDecimal totalAmount) {
        if (totalAmount.compareTo(new BigDecimal("500")) > 0) {
            return strategies.get(LargeOrderDiscountStrategy.TYPE);
        }
        if (totalAmount.compareTo(new BigDecimal("100")) >= 0) {
            return strategies.get(PercentageDiscountStrategy.TYPE);
        }
        return strategies.get(NoDiscountStrategy.TYPE);
    }
}
