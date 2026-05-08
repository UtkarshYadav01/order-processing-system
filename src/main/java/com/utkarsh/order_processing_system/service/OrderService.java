package com.utkarsh.order_processing_system.service;

import com.utkarsh.order_processing_system.dto.request.CreateOrderRequest;
import com.utkarsh.order_processing_system.dto.request.UpdateOrderStatusRequest;
import com.utkarsh.order_processing_system.dto.response.OrderResponse;
import com.utkarsh.order_processing_system.entity.OrderStatus;

import java.util.List;

public interface OrderService {

    OrderResponse createOrder(CreateOrderRequest request);

    OrderResponse getOrderById(Long orderId);

    List<OrderResponse> getOrders(OrderStatus status);

    OrderResponse updateOrderStatus(Long orderId, UpdateOrderStatusRequest request);

    OrderResponse cancelOrder(Long orderId);

    int processPendingOrders();

}
