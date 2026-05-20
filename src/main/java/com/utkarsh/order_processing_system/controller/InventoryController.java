package com.utkarsh.order_processing_system.controller;

import com.utkarsh.order_processing_system.dto.request.CreateInventoryRequest;
import com.utkarsh.order_processing_system.dto.request.InventoryUpdateRequest;
import com.utkarsh.order_processing_system.dto.response.InventoryResponse;
import com.utkarsh.order_processing_system.entity.Inventory;
import com.utkarsh.order_processing_system.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping("/{productId}")
    public ResponseEntity<InventoryResponse> getInventory(
            @PathVariable Long productId) {

        return ResponseEntity.ok(
                inventoryService.getInventory(productId));
    }

    @PostMapping
    public ResponseEntity<String> addInventory(
            @RequestBody CreateInventoryRequest request) {

        Inventory inventory = Inventory.builder()
                .productId(request.getProductId())
                .productName(request.getProductName())
                .quantity(request.getQuantity())
                .build();

        inventoryService.addInventory(inventory);

        return ResponseEntity.ok("Inventory Added");
    }

    @PutMapping("/reduce")
    public ResponseEntity<String> reduceQuantity(
            @RequestBody InventoryUpdateRequest request) {

        inventoryService.reduceQuantity(
                request.getProductId(),
                request.getQuantity());

        return ResponseEntity.ok("Inventory Updated");
    }
}
