package com.utkarsh.order_processing_system.repository;

import com.utkarsh.order_processing_system.entity.Order;
import com.utkarsh.order_processing_system.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByStatus(OrderStatus status);

    @Modifying
    @Query("UPDATE Order o SET o.status = :newStatus WHERE o.status = :currentStatus")
    int bulkUpdateStatus(@Param("currentStatus") OrderStatus currentStatus,
                         @Param("newStatus") OrderStatus newStatus);
}
