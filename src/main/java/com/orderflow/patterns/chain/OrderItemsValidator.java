package com.orderflow.patterns.chain;

import com.orderflow.dto.OrderItemRequest;
import com.orderflow.dto.OrderRequest;
import com.orderflow.exception.BusinessException;
import org.springframework.stereotype.Component;

/**
 * Verifica se o pedido possui ao menos um item e se as quantidades
 * informadas sao validas (maiores que zero).
 */
@Component
public class OrderItemsValidator extends OrderValidationHandler {

    @Override
    protected void validate(OrderRequest request) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessException("O pedido deve conter ao menos um item");
        }
        for (OrderItemRequest item : request.getItems()) {
            if (item.getQuantity() == null || item.getQuantity() <= 0) {
                throw new BusinessException("Quantidade deve ser maior que zero");
            }
        }
    }
}
