package com.orderflow.patterns.chain;

import com.orderflow.dto.OrderItemRequest;
import com.orderflow.dto.OrderRequest;
import com.orderflow.exception.BusinessException;
import com.orderflow.model.Product;
import com.orderflow.patterns.singleton.ApplicationConfiguration;
import com.orderflow.repository.ProductRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Verifica se o valor total do pedido atinge o valor minimo exigido
 * pela loja.
 *
 * O valor minimo nao e definido localmente: ele vem do Singleton GoF
 * ApplicationConfiguration (ver patterns/singleton), que centraliza
 * essa configuracao global e imutavel da aplicacao. Assim o Singleton
 * participa de fato do fluxo de validacao, em vez de ficar isolado.
 */
@Component
public class MinimumOrderValueValidator extends OrderValidationHandler {

    private final ProductRepository productRepository;

    public MinimumOrderValueValidator(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    protected void validate(OrderRequest request) {
        if (request.getItems() == null) {
            return;
        }

        BigDecimal minimumOrderValue = ApplicationConfiguration.getInstance().getMinimumOrderValue();

        BigDecimal total = BigDecimal.ZERO;
        for (OrderItemRequest itemRequest : request.getItems()) {
            Product product = productRepository.findById(itemRequest.getProductId()).orElse(null);
            if (product == null) {
                // A ausencia do produto ja e tratada pelo ProductsAvailableValidator.
                continue;
            }
            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(itemRequest.getQuantity())));
        }

        if (total.compareTo(minimumOrderValue) < 0) {
            throw new BusinessException(
                    "Valor total do pedido abaixo do minimo permitido: R$ " + minimumOrderValue);
        }
    }
}
