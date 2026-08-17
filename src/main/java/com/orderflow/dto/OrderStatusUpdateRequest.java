package com.orderflow.dto;

import jakarta.validation.constraints.NotNull;
import com.orderflow.model.OrderStatus;

public class OrderStatusUpdateRequest {

    @NotNull(message = "status e obrigatorio")
    private OrderStatus status;

    public OrderStatusUpdateRequest() {
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }
}
