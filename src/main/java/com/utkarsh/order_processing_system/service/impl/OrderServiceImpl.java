package com.utkarsh.order_processing_system.service.impl;

import com.utkarsh.order_processing_system.client.InventoryClient;
import com.utkarsh.order_processing_system.dto.request.CreateOrderRequest;
import com.utkarsh.order_processing_system.dto.request.OrderItemRequest;
import com.utkarsh.order_processing_system.dto.request.UpdateOrderStatusRequest;
import com.utkarsh.order_processing_system.dto.response.OrderItemResponse;
import com.utkarsh.order_processing_system.dto.response.OrderResponse;
import com.utkarsh.order_processing_system.entity.Order;
import com.utkarsh.order_processing_system.entity.OrderItem;
import com.utkarsh.order_processing_system.entity.OrderStatus;
import com.utkarsh.order_processing_system.exception.InvalidOrderStateException;
import com.utkarsh.order_processing_system.exception.InventoryServiceException;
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
    private final InventoryClient inventoryClient;

    // Valid status transitions - only allowed forward progressions
    private static final Map<OrderStatus, Set<OrderStatus>> VALID_TRANSITIONS = Map.of(
            OrderStatus.PENDING, Set.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED),
            OrderStatus.PROCESSING, Set.of(OrderStatus.SHIPPED),
            OrderStatus.SHIPPED, Set.of(OrderStatus.DELIVERED),
            OrderStatus.DELIVERED, Set.of(),
            OrderStatus.CANCELLED, Set.of()
    );

    @Override
    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {

        // 1. Validate inventory
        for (OrderItemRequest itemRequest : request.getItems()) {

            Integer available =
                    inventoryClient.getAvailableQuantity(
                            itemRequest.getProductId());

            if (available < itemRequest.getQuantity()) {
                throw new InventoryServiceException(
                        "Insufficient stock for productId="
                                + itemRequest.getProductId());
            }
        }

        // 2. Create order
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

        // 3. Reduce inventory
        for (OrderItemRequest itemRequest : request.getItems()) {

            inventoryClient.reduceQuantity(
                    itemRequest.getProductId(),
                    itemRequest.getQuantity());
        }

        return toOrderResponse(savedOrder);
}

    @Override
    public OrderResponse getOrderById(Long orderId) {
        return toOrderResponse(findOrderById(orderId));
    }

    private Order findOrderById(Long orderId) {
        log.debug("Fetching order by id={}", orderId);
        return orderRepository.findById(orderId)
                .orElseThrow(() -> {
                    log.warn("Order not found for id={}", orderId);
                    return new ResourceNotFoundException("Order not found with id: " + orderId);
                });
    }

    @Override
    public List<OrderResponse> getOrders(OrderStatus status) {
        log.debug("Fetching orders with status={}", status);
        if (status == null) {
            return orderRepository.findAll().stream()
                    .map(this::toOrderResponse)
                    .toList();
        }
        return orderRepository.findByStatus(status).stream()
                .map(this::toOrderResponse)
                .toList();
    }

    @Override
    @Transactional
    public OrderResponse updateOrderStatus(Long orderId, UpdateOrderStatusRequest request) {
        log.info("Updating order status id={} targetStatus={}", orderId, request.getStatus());

        Order order = findOrderById(orderId);
        OrderStatus currentStatus = order.getStatus();
        OrderStatus targetStatus = request.getStatus();

        validateTransition(currentStatus, targetStatus);

        order.setStatus(targetStatus);
        Order updatedOrder = orderRepository.save(order);
        log.info("Updated order status id={} previousStatus={} newStatus={}", orderId, currentStatus, updatedOrder.getStatus());
        return toOrderResponse(updatedOrder);
    }


    @Override
    @Transactional
    public OrderResponse cancelOrder(Long orderId) {
        log.info("Cancelling order id={}", orderId);
        Order order = findOrderById(orderId);
        if (order.getStatus() != OrderStatus.PENDING) {
            log.warn("Cancellation rejected for order id={} currentStatus={}", orderId, order.getStatus());
            throw new InvalidOrderStateException("Only pending orders can be cancelled");
        }

        order.setStatus(OrderStatus.CANCELLED);
        Order cancelledOrder = orderRepository.save(order);
        log.info("Cancelled order id={} newStatus={}", cancelledOrder.getId(), cancelledOrder.getStatus());
        return toOrderResponse(cancelledOrder);
    }

    @Override
    @Transactional
    public int processPendingOrders() {
        int count = orderRepository.bulkUpdateStatus(OrderStatus.PENDING, OrderStatus.PROCESSING);
        log.info("Bulk updated {} pending orders to PROCESSING", count);
        return count;
    }

    private void validateTransition(OrderStatus from, OrderStatus to) {
        Set<OrderStatus> allowed = VALID_TRANSITIONS.getOrDefault(from, Set.of());
        if (!allowed.contains(to)) {
            log.error("Invalid status transition from={} to={}", from, to);
            throw new InvalidOrderStateException(from, to);
        }
    }

    private OrderResponse toOrderResponse(Order order) {
        return OrderResponse.builder()
                .id(order.getId())
                .customerName(order.getCustomerName())
                .customerEmail(order.getCustomerEmail())
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .items(order.getOrderItems().stream()
                        .map(this::toOrderItemResponse)
                        .toList())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }

    private OrderItemResponse toOrderItemResponse(OrderItem orderItem) {
        return OrderItemResponse.builder()
                .id(orderItem.getId())
                .productName(orderItem.getProductName())
                .quantity(orderItem.getQuantity())
                .unitPrice(orderItem.getUnitPrice())
                .lineTotal(orderItem.getLineTotal())
                .build();
    }

}
