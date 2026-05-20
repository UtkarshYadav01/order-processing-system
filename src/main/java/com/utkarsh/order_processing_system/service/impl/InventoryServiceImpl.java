package com.utkarsh.order_processing_system.service.impl;

import com.utkarsh.order_processing_system.dto.response.InventoryResponse;
import com.utkarsh.order_processing_system.entity.Inventory;
import com.utkarsh.order_processing_system.exception.InventoryServiceException;
import com.utkarsh.order_processing_system.exception.ProductNotFoundException;
import com.utkarsh.order_processing_system.repository.InventoryRepository;
import com.utkarsh.order_processing_system.service.InventoryService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryServiceImpl implements InventoryService {

    private final InventoryRepository inventoryRepository;

    @Override
    public InventoryResponse getInventory(Long productId) {

        Inventory inventory = inventoryRepository.findById(productId)
                .orElseThrow(() ->
                        new ProductNotFoundException("Product not found: " + productId)
                );

        return InventoryResponse.builder()
                .productId(inventory.getProductId())
                .productName(inventory.getProductName())
                .availableQuantity(inventory.getQuantity())
                .build();
    }

    @Override
    @Transactional
    public void reduceQuantity(Long productId, Integer quantity) {

        Inventory inventory = inventoryRepository.findById(productId)
                .orElseThrow(() ->
                        new RuntimeException("Product not found"));

        if (inventory.getQuantity() < quantity) {
            throw new InventoryServiceException(
                    "Insufficient inventory for productId: " + productId);
        }

        inventory.setQuantity(
                inventory.getQuantity() - quantity);

        inventoryRepository.save(inventory);

        log.info("Inventory updated for productId={} remaining={}",
                productId,
                inventory.getQuantity());
    }

    @Override
    public void addInventory(Inventory inventory) {
        inventoryRepository.save(inventory);
    }
}