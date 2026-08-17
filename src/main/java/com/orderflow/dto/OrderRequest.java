package com.orderflow.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public class OrderRequest {

    @NotNull(message = "customerId e obrigatorio")
    private Long customerId;

    @NotEmpty(message = "O pedido deve conter ao menos um item")
    @Valid
    private List<OrderItemRequest> items;

    /**
     * Nome da estrategia de desconto a ser aplicada (opcional).
     * Valores aceitos: NONE, PERCENTAGE, LARGE_ORDER.
     * Caso nao informado, o sistema seleciona automaticamente
     * a estrategia mais adequada com base no valor do pedido.
     */
    private String discountType;

    public OrderRequest() {
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public List<OrderItemRequest> getItems() {
        return items;
    }

    public void setItems(List<OrderItemRequest> items) {
        this.items = items;
    }

    public String getDiscountType() {
        return discountType;
    }

    public void setDiscountType(String discountType) {
        this.discountType = discountType;
    }
}
