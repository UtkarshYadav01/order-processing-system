package com.utkarsh.order_processing_system.service;

import com.utkarsh.order_processing_system.dto.request.CreateOrderRequest;
import com.utkarsh.order_processing_system.dto.request.OrderItemRequest;
import com.utkarsh.order_processing_system.dto.request.UpdateOrderStatusRequest;
import com.utkarsh.order_processing_system.dto.response.OrderResponse;
import com.utkarsh.order_processing_system.entity.Order;
import com.utkarsh.order_processing_system.entity.OrderItem;
import com.utkarsh.order_processing_system.entity.OrderStatus;
import com.utkarsh.order_processing_system.exception.InvalidOrderStateException;
import com.utkarsh.order_processing_system.exception.ResourceNotFoundException;
import com.utkarsh.order_processing_system.repository.OrderRepository;
import com.utkarsh.order_processing_system.service.impl.OrderServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private OrderServiceImpl orderService;

    private Order pendingOrder;
    private Order processingOrder;

    @BeforeEach
    void setUp() {
        OrderItem item = OrderItem.builder()
                .id(1L)
                .productName("Keyboard")
                .quantity(1)
                .unitPrice(new BigDecimal("999.00"))
                .build();

        pendingOrder = Order.builder()
                .id(1L)
                .customerName("Alice")
                .customerEmail("alice@example.com")
                .status(OrderStatus.PENDING)
                .totalAmount(new BigDecimal("999.00"))
                .build();
        pendingOrder.addItem(item);
        item.setOrder(pendingOrder);

        processingOrder = Order.builder()
                .id(2L)
                .customerName("Bob")
                .customerEmail("bob@example.com")
                .status(OrderStatus.PROCESSING)
                .totalAmount(new BigDecimal("500.00"))
                .build();

        // set audit fields via reflection-friendly setter workaround
        setAuditFields(pendingOrder);
        setAuditFields(processingOrder);
    }

    // ─── createOrder ────────────────────────────────────────────────────────────

    @Test
    void createOrder_savesAndReturnsResponse() {
        CreateOrderRequest request = buildCreateOrderRequest();
        when(orderRepository.save(any(Order.class))).thenReturn(pendingOrder);

        OrderResponse response = orderService.createOrder(request);

        assertThat(response.getCustomerEmail()).isEqualTo("alice@example.com");
        assertThat(response.getStatus()).isEqualTo(OrderStatus.PENDING);
        verify(orderRepository).save(any(Order.class));
    }

    // ─── getOrderById ────────────────────────────────────────────────────────────

    @Test
    void getOrderById_found_returnsResponse() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));

        OrderResponse response = orderService.getOrderById(1L);

        assertThat(response.getId()).isEqualTo(1L);
    }

    @Test
    void getOrderById_notFound_throwsResourceNotFoundException() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.getOrderById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    // ─── getOrders ───────────────────────────────────────────────────────────────

    @Test
    void getOrders_nullStatus_returnsAll() {
        when(orderRepository.findAll()).thenReturn(List.of(pendingOrder, processingOrder));

        List<OrderResponse> result = orderService.getOrders(null);

        assertThat(result).hasSize(2);
        verify(orderRepository).findAll();
        verify(orderRepository, never()).findByStatus(any());
    }

    @Test
    void getOrders_withStatus_returnsFiltered() {
        when(orderRepository.findByStatus(OrderStatus.PENDING)).thenReturn(List.of(pendingOrder));

        List<OrderResponse> result = orderService.getOrders(OrderStatus.PENDING);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getStatus()).isEqualTo(OrderStatus.PENDING);
        verify(orderRepository).findByStatus(OrderStatus.PENDING);
        verify(orderRepository, never()).findAll();
    }

    // ─── updateOrderStatus ───────────────────────────────────────────────────────

    @Test
    void updateOrderStatus_validTransition_updatesStatus() {
        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest();
        request.setStatus(OrderStatus.PROCESSING);

        Order updated = buildOrderWithStatus(OrderStatus.PROCESSING);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));
        when(orderRepository.save(any())).thenReturn(updated);

        OrderResponse response = orderService.updateOrderStatus(1L, request);

        assertThat(response.getStatus()).isEqualTo(OrderStatus.PROCESSING);
    }

    @Test
    void updateOrderStatus_invalidTransition_throwsInvalidOrderStateException() {
        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest();
        request.setStatus(OrderStatus.DELIVERED); // PENDING → DELIVERED is invalid

        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));

        assertThatThrownBy(() -> orderService.updateOrderStatus(1L, request))
                .isInstanceOf(InvalidOrderStateException.class);
    }

    @Test
    void updateOrderStatus_orderNotFound_throwsResourceNotFoundException() {
        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest();
        request.setStatus(OrderStatus.PROCESSING);

        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.updateOrderStatus(99L, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ─── cancelOrder ─────────────────────────────────────────────────────────────

    @Test
    void cancelOrder_pendingOrder_cancelsSuccessfully() {
        Order cancelled = buildOrderWithStatus(OrderStatus.CANCELLED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));
        when(orderRepository.save(any())).thenReturn(cancelled);

        OrderResponse response = orderService.cancelOrder(1L);

        assertThat(response.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void cancelOrder_nonPendingOrder_throwsInvalidOrderStateException() {
        when(orderRepository.findById(2L)).thenReturn(Optional.of(processingOrder));

        assertThatThrownBy(() -> orderService.cancelOrder(2L))
                .isInstanceOf(InvalidOrderStateException.class)
                .hasMessageContaining("pending");
    }

    @Test
    void cancelOrder_orderNotFound_throwsResourceNotFoundException() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.cancelOrder(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ─── processPendingOrders ────────────────────────────────────────────────────

    @Test
    void processPendingOrders_updatesAndReturnsCount() {
        when(orderRepository.bulkUpdateStatus(OrderStatus.PENDING, OrderStatus.PROCESSING)).thenReturn(3);

        int count = orderService.processPendingOrders();

        assertThat(count).isEqualTo(3);
        verify(orderRepository).bulkUpdateStatus(OrderStatus.PENDING, OrderStatus.PROCESSING);
    }

    @Test
    void processPendingOrders_noPendingOrders_returnsZero() {
        when(orderRepository.bulkUpdateStatus(OrderStatus.PENDING, OrderStatus.PROCESSING)).thenReturn(0);

        int count = orderService.processPendingOrders();

        assertThat(count).isZero();
    }

    // ─── helpers ─────────────────────────────────────────────────────────────────

    private CreateOrderRequest buildCreateOrderRequest() {
        OrderItemRequest item = new OrderItemRequest();
        item.setProductName("Keyboard");
        item.setQuantity(1);
        item.setUnitPrice(new BigDecimal("999.00"));

        CreateOrderRequest request = new CreateOrderRequest();
        request.setCustomerName("Alice");
        request.setCustomerEmail("alice@example.com");
        request.setItems(List.of(item));
        return request;
    }

    private Order buildOrderWithStatus(OrderStatus status) {
        Order order = Order.builder()
                .id(1L)
                .customerName("Alice")
                .customerEmail("alice@example.com")
                .status(status)
                .totalAmount(new BigDecimal("999.00"))
                .build();
        setAuditFields(order);
        return order;
    }

    private void setAuditFields(Order order) {

        try {
            var createdAt = Order.class.getDeclaredField("createdAt");
            var updatedAt = Order.class.getDeclaredField("updatedAt");

            createdAt.setAccessible(true);
            updatedAt.setAccessible(true);

            createdAt.set(order, Instant.now());
            updatedAt.set(order, Instant.now());

        } catch (Exception _) {
            // Ignored intentionally for test setup
        }
    }
}
