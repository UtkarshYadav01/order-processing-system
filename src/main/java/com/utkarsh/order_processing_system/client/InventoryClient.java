package com.utkarsh.order_processing_system.client;

import com.utkarsh.order_processing_system.dto.request.InventoryUpdateRequest;
import com.utkarsh.order_processing_system.dto.response.InventoryResponse;
import com.utkarsh.order_processing_system.exception.InventoryServiceException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
@RequiredArgsConstructor
public class InventoryClient {

    private final RestTemplate restTemplate;

    private static final String INVENTORY_URL =
            "http://localhost:8080/api/inventory";

    public Integer getAvailableQuantity(Long productId) {

        InventoryResponse response =
                restTemplate.getForObject(
                        INVENTORY_URL + "/" + productId,
                        InventoryResponse.class);

        if (response == null) {
            throw new InventoryServiceException(
                    "Inventory service returned null response");
        }

        return response.getAvailableQuantity();
    }

    public void reduceQuantity(Long productId, Integer quantity) {

        InventoryUpdateRequest request =
                new InventoryUpdateRequest(productId, quantity);

        restTemplate.put(
                INVENTORY_URL + "/reduce",
                request);
    }


}