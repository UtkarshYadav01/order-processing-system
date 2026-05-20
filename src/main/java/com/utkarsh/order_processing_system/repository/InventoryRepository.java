package com.utkarsh.order_processing_system.repository;

import com.utkarsh.order_processing_system.entity.Inventory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {
}