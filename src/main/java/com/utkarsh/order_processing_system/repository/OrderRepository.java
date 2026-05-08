package com.utkarsh.order_processing_system.repository;

import com.utkarsh.order_processing_system.entity.Order;
import com.utkarsh.order_processing_system.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByStatus(OrderStatus status);

    List<Order> findByStatusAndCreatedAtBefore(OrderStatus status, Instant createdBefore);

}
