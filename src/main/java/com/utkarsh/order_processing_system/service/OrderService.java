package com.utkarsh.order_processing_system.service;

import com.utkarsh.order_processing_system.dto.CreateOrderRequest;
import com.utkarsh.order_processing_system.entity.Order;
import com.utkarsh.order_processing_system.entity.OrderStatus;

import java.time.Duration;
import java.util.List;

public interface OrderService {

    Order createOrder(CreateOrderRequest request);

    Order getOrderById(Long orderId);

    List<Order> getOrders(OrderStatus status);

    int advancePendingOrders(Duration maxPendingAge);

}
