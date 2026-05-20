package com.utkarsh.order_processing_system.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryResponse {

    private Long productId;
    private String productName;
    private Integer availableQuantity;
}