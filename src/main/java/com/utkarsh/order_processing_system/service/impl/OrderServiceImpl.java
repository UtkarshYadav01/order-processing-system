package com.utkarsh.order_processing_system.service.impl;

import com.utkarsh.order_processing_system.dto.CreateOrderRequest;
import com.utkarsh.order_processing_system.dto.OrderItemRequest;
import com.utkarsh.order_processing_system.entity.Order;
import com.utkarsh.order_processing_system.entity.OrderItem;
import com.utkarsh.order_processing_system.entity.OrderStatus;
import com.utkarsh.order_processing_system.exception.ResourceNotFoundException;
import com.utkarsh.order_processing_system.repository.OrderRepository;
import com.utkarsh.order_processing_system.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;

    @Override
    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        Order order = new Order();
        order.setCustomerName(request.getCustomerName());
        order.setCustomerEmail(request.getCustomerEmail());
        order.setStatus(OrderStatus.PENDING);

        for (OrderItemRequest itemRequest : request.getItems()) {
            OrderItem item = new OrderItem();
            item.setProductName(itemRequest.getProductName());
            item.setQuantity(itemRequest.getQuantity());
            item.setUnitPrice(itemRequest.getUnitPrice());
            order.addItem(item);
        }

        order.recalculateTotalAmount();
        return orderRepository.save(order);
    }

    @Override
    public Order getOrderById(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
    }

    @Override
    public List<Order> getOrders(OrderStatus status) {
        if (status == null) {
            return orderRepository.findAll();
        }
        return orderRepository.findByStatus(status);
    }

    @Override
    @Transactional
    public int advancePendingOrders(Duration maxPendingAge) {
        Instant createdBefore = Instant.now().minus(maxPendingAge);
        List<Order> orders = orderRepository.findByStatusAndCreatedAtBefore(OrderStatus.PENDING, createdBefore);

        for (Order order : orders) {
            order.setStatus(OrderStatus.PROCESSING);
        }

        orderRepository.saveAll(orders);
        return orders.size();
    }

}
