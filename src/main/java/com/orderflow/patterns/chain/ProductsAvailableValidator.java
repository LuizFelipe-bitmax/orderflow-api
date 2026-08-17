package com.orderflow.patterns.chain;

import com.orderflow.dto.OrderItemRequest;
import com.orderflow.dto.OrderRequest;
import com.orderflow.exception.BusinessException;
import com.orderflow.exception.ResourceNotFoundException;
import com.orderflow.model.Product;
import com.orderflow.repository.ProductRepository;
import org.springframework.stereotype.Component;

/**
 * Verifica se cada produto do pedido existe, esta ativo e possui
 * estoque suficiente para a quantidade solicitada.
 */
@Component
public class ProductsAvailableValidator extends OrderValidationHandler {

    private final ProductRepository productRepository;

    public ProductsAvailableValidator(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    protected void validate(OrderRequest request) {
        if (request.getItems() == null) {
            return;
        }
        for (OrderItemRequest itemRequest : request.getItems()) {
            Product product = productRepository.findById(itemRequest.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Produto nao encontrado com id: " + itemRequest.getProductId()));

            if (!product.isActive()) {
                throw new BusinessException("Produto inativo: " + product.getName());
            }

            if (itemRequest.getQuantity() > product.getStock()) {
                throw new BusinessException(
                        "Estoque insuficiente para o produto: " + product.getName());
            }
        }
    }
}
