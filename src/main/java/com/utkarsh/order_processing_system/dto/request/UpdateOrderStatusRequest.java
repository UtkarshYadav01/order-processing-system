package com.utkarsh.order_processing_system.dto.request;

import com.utkarsh.order_processing_system.entity.OrderStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateOrderStatusRequest {

    @NotNull(message = "Status is required")
    private OrderStatus status;

}
