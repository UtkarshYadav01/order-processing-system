package com.utkarsh.order_processing_system.service;

import com.utkarsh.order_processing_system.OrderSystemApplication;
import com.utkarsh.order_processing_system.dto.request.UpdateOrderStatusRequest;
import com.utkarsh.order_processing_system.dto.response.OrderResponse;
import com.utkarsh.order_processing_system.entity.Order;
import com.utkarsh.order_processing_system.entity.OrderStatus;
import com.utkarsh.order_processing_system.exception.InvalidOrderStateException;
import com.utkarsh.order_processing_system.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(classes = OrderSystemApplication.class)
class OrderServiceIntegrationTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderRepository orderRepository;

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
    }

    @Test
    void processPendingOrdersUpdatesOnlyPendingOrdersToProcessing() {
        Order pendingOrder = new Order();
        pendingOrder.setCustomerName("Pending Customer");
        pendingOrder.setCustomerEmail("pending@example.com");
        pendingOrder.setStatus(OrderStatus.PENDING);

        Order shippedOrder = new Order();
        shippedOrder.setCustomerName("Shipped Customer");
        shippedOrder.setCustomerEmail("shipped@example.com");
        shippedOrder.setStatus(OrderStatus.SHIPPED);

        pendingOrder = orderRepository.save(pendingOrder);
        shippedOrder = orderRepository.save(shippedOrder);

        int updatedOrders = orderService.processPendingOrders();

        Order updatedPendingOrder = orderRepository.findById(pendingOrder.getId()).orElseThrow();
        Order unchangedShippedOrder = orderRepository.findById(shippedOrder.getId()).orElseThrow();

        assertThat(updatedOrders).isEqualTo(1);
        assertThat(updatedPendingOrder.getStatus()).isEqualTo(OrderStatus.PROCESSING);
        assertThat(unchangedShippedOrder.getStatus()).isEqualTo(OrderStatus.SHIPPED);
    }

    @Test
    void cancelOrderUpdatesPendingOrderToCancelled() {
        Order pendingOrder = new Order();
        pendingOrder.setCustomerName("Pending Customer");
        pendingOrder.setCustomerEmail("pending@example.com");
        pendingOrder.setStatus(OrderStatus.PENDING);
        pendingOrder = orderRepository.save(pendingOrder);

        OrderResponse cancelledOrder = orderService.cancelOrder(pendingOrder.getId());

        Order persistedOrder = orderRepository.findById(pendingOrder.getId()).orElseThrow();

        assertThat(cancelledOrder.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(persistedOrder.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void cancelOrderRejectsNonPendingOrders() {
        Order shippedOrder = new Order();
        shippedOrder.setCustomerName("Shipped Customer");
        shippedOrder.setCustomerEmail("shipped@example.com");
        shippedOrder.setStatus(OrderStatus.SHIPPED);
        Order savedShippedOrder = orderRepository.save(shippedOrder);

        assertThatThrownBy(() -> orderService.cancelOrder(savedShippedOrder.getId()))
                .isInstanceOf(InvalidOrderStateException.class)
                .hasMessage("Only pending orders can be cancelled");
    }

    @Test
    void updateOrderStatusAllowsValidTransition() {
        Order processingOrder = new Order();
        processingOrder.setCustomerName("Processing Customer");
        processingOrder.setCustomerEmail("processing@example.com");
        processingOrder.setStatus(OrderStatus.PROCESSING);
        processingOrder = orderRepository.save(processingOrder);

        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest();
        request.setStatus(OrderStatus.SHIPPED);

        OrderResponse updatedOrder = orderService.updateOrderStatus(processingOrder.getId(), request);

        assertThat(updatedOrder.getStatus()).isEqualTo(OrderStatus.SHIPPED);
        assertThat(orderRepository.findById(processingOrder.getId()).orElseThrow().getStatus()).isEqualTo(OrderStatus.SHIPPED);
    }

    @Test
    void updateOrderStatusRejectsInvalidTransition() {
        Order pendingOrder = new Order();
        pendingOrder.setCustomerName("Pending Customer");
        pendingOrder.setCustomerEmail("pending@example.com");
        pendingOrder.setStatus(OrderStatus.PENDING);
        pendingOrder = orderRepository.save(pendingOrder);

        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest();
        request.setStatus(OrderStatus.DELIVERED);

        Long orderId = pendingOrder.getId();
        assertThatThrownBy(() -> orderService.updateOrderStatus(orderId, request))
                .isInstanceOf(InvalidOrderStateException.class)
                .hasMessage("Invalid Order State from PENDING to DELIVERED");
    }

}
