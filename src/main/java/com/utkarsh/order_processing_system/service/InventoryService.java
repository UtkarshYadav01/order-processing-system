package com.utkarsh.order_processing_system.service;


import com.utkarsh.order_processing_system.dto.response.InventoryResponse;
import com.utkarsh.order_processing_system.entity.Inventory;

public interface InventoryService {

    InventoryResponse getInventory(Long productId);

    void reduceQuantity(Long productId, Integer quantity);

    void addInventory(Inventory inventory);
}