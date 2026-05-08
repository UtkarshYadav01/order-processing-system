package com.utkarsh.order_processing_system.service.impl;

import com.utkarsh.order_processing_system.dto.CreateOrderRequest;
import com.utkarsh.order_processing_system.dto.OrderItemRequest;
import com.utkarsh.order_processing_system.dto.UpdateOrderStatusRequest;
import com.utkarsh.order_processing_system.entity.Order;
import com.utkarsh.order_processing_system.entity.OrderItem;
import com.utkarsh.order_processing_system.entity.OrderStatus;
import com.utkarsh.order_processing_system.exception.InvalidOrderStateException;
import com.utkarsh.order_processing_system.exception.ResourceNotFoundException;
import com.utkarsh.order_processing_system.repository.OrderRepository;
import com.utkarsh.order_processing_system.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;

    // Valid status transitions - only allowed forward progressions
    private static final Map<OrderStatus, Set<OrderStatus>> VALID_TRANSITIONS = Map.of(
            OrderStatus.PENDING, Set.of(OrderStatus.PROCESSING,OrderStatus.CANCELLED),
            OrderStatus.PROCESSING, Set.of(OrderStatus.SHIPPED),
            OrderStatus.SHIPPED, Set.of(OrderStatus.DELIVERED),
            OrderStatus.DELIVERED, Set.of(),
            OrderStatus.CANCELLED, Set.of()
    );

    @Override
    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        log.info("Creating order for customerEmail={} with itemCount={}", request.getCustomerEmail(), request.getItems().size());

        Order order = Order.builder()
                .customerName(request.getCustomerName())
                .customerEmail(request.getCustomerEmail())
                .status(OrderStatus.PENDING)
                .build();

        for (OrderItemRequest itemRequest : request.getItems()) {
            OrderItem item = OrderItem.builder()
                    .productName(itemRequest.getProductName())
                    .quantity(itemRequest.getQuantity())
                    .unitPrice(itemRequest.getUnitPrice())
                    .build();
            order.addItem(item);
        }

        order.recalculateTotalAmount();
        Order savedOrder = orderRepository.save(order);
        log.info("Created order id={} status={} totalAmount={}", savedOrder.getId(), savedOrder.getStatus(), savedOrder.getTotalAmount());
        return savedOrder;
    }

    @Override
    public Order getOrderById(Long orderId) {
        log.debug("Fetching order by id={}", orderId);
        return orderRepository.findById(orderId)
                .orElseThrow(() -> {
                    log.warn("Order not found for id={}", orderId);
                    return new ResourceNotFoundException("Order not found with id: " + orderId);
                });
    }

    @Override
    public List<Order> getOrders(OrderStatus status) {
        log.debug("Fetching orders with status={}", status);
        if (status == null) {
            return orderRepository.findAll();
        }
        return orderRepository.findByStatus(status);
    }

    @Override
    @Transactional
    public Order updateOrderStatus(Long orderId, UpdateOrderStatusRequest request) {
        log.info("Updating order status id={} targetStatus={}", orderId, request.getStatus());

        Order order = getOrderById(orderId);
        OrderStatus currentStatus = order.getStatus();
        OrderStatus targetStatus = request.getStatus();

        validateTransition(currentStatus, targetStatus);

        order.setStatus(targetStatus);
        Order updatedOrder = orderRepository.save(order);
        log.info("Updated order status id={} previousStatus={} newStatus={}", orderId, currentStatus, updatedOrder.getStatus());
        return updatedOrder;
    }


    @Override
    @Transactional
    public Order cancelOrder(Long orderId) {
        log.info("Cancelling order id={}", orderId);
        Order order = getOrderById(orderId);
        if (order.getStatus() != OrderStatus.PENDING) {
            log.warn("Cancellation rejected for order id={} currentStatus={}", orderId, order.getStatus());
            throw new InvalidOrderStateException("Only pending orders can be cancelled");
        }

        order.setStatus(OrderStatus.CANCELLED);
        Order cancelledOrder = orderRepository.save(order);
        log.info("Cancelled order id={} newStatus={}", cancelledOrder.getId(), cancelledOrder.getStatus());
        return cancelledOrder;
    }

    @Override
    @Transactional
    public int processPendingOrders() {
        List<Order> orders = orderRepository.findByStatus(OrderStatus.PENDING);
        log.info("Processing pending orders count={}", orders.size());

        for (Order order : orders) {
            order.setStatus(OrderStatus.PROCESSING);
        }

        orderRepository.saveAll(orders);
        log.info("Processed pending orders updatedCount={}", orders.size());
        return orders.size();
    }

    private void validateTransition(OrderStatus from, OrderStatus to) {
        Set<OrderStatus> allowed = VALID_TRANSITIONS.getOrDefault(from, Set.of());
        if(!allowed.contains(to)) {
            log.error("Invalid status transition from={} to={}", from, to);
            throw new InvalidOrderStateException(from,to);
        }
    }

}
