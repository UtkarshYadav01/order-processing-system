package com.utkarsh.order_processing_system.dto.request;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateInventoryRequest {

    private Long productId;
    private String productName;
    private Integer quantity;
}