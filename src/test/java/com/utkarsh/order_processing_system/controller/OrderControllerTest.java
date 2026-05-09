package com.utkarsh.order_processing_system.controller;

import com.utkarsh.order_processing_system.dto.request.CreateOrderRequest;
import com.utkarsh.order_processing_system.dto.request.OrderItemRequest;
import com.utkarsh.order_processing_system.dto.request.UpdateOrderStatusRequest;
import com.utkarsh.order_processing_system.dto.response.OrderItemResponse;
import com.utkarsh.order_processing_system.dto.response.OrderResponse;
import com.utkarsh.order_processing_system.entity.OrderStatus;
import com.utkarsh.order_processing_system.exception.GlobalExceptionHandler;
import com.utkarsh.order_processing_system.exception.InvalidOrderStateException;
import com.utkarsh.order_processing_system.exception.ResourceNotFoundException;
import com.utkarsh.order_processing_system.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {OrderController.class, GlobalExceptionHandler.class})
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private OrderService orderService;

    private OrderResponse sampleOrderResponse;

    @BeforeEach
    void setUp() {
        OrderItemResponse itemResponse = OrderItemResponse.builder()
                .id(1L)
                .productName("Keyboard")
                .quantity(1)
                .unitPrice(new BigDecimal("999.00"))
                .lineTotal(new BigDecimal("999.00"))
                .build();

        sampleOrderResponse = OrderResponse.builder()
                .id(1L)
                .customerName("Alice")
                .customerEmail("alice@example.com")
                .status(OrderStatus.PENDING)
                .totalAmount(new BigDecimal("999.00"))
                .items(List.of(itemResponse))
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    // ─── POST /api/orders ────────────────────────────────────────────────────────

    @Test
    void createOrder_validRequest_returns201() throws Exception {
        when(orderService.createOrder(any())).thenReturn(sampleOrderResponse);

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(buildCreateOrderRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.status").value("PENDING"));
    }

    @Test
    void createOrder_missingCustomerName_returns400() throws Exception {
        CreateOrderRequest request = buildCreateOrderRequest();
        request.setCustomerName("");

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errors.customerName").exists());
    }

    @Test
    void createOrder_invalidEmail_returns400() throws Exception {
        CreateOrderRequest request = buildCreateOrderRequest();
        request.setCustomerEmail("not-an-email");

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customerEmail").exists());
    }

    @Test
    void createOrder_emptyItemsList_returns400() throws Exception {
        CreateOrderRequest request = buildCreateOrderRequest();
        request.setItems(List.of());

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.items").exists());
    }

    @Test
    void createOrder_itemWithZeroQuantity_returns400() throws Exception {
        OrderItemRequest badItem = new OrderItemRequest();
        badItem.setProductName("Keyboard");
        badItem.setQuantity(0);
        badItem.setUnitPrice(new BigDecimal("999.00"));

        CreateOrderRequest request = buildCreateOrderRequest();
        request.setItems(List.of(badItem));

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    // ─── GET /api/orders/{orderId} ───────────────────────────────────────────────

    @Test
    void getOrderById_found_returns200() throws Exception {
        when(orderService.getOrderById(1L)).thenReturn(sampleOrderResponse);

        mockMvc.perform(get("/api/orders/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1));
    }

    @Test
    void getOrderById_notFound_returns404() throws Exception {
        when(orderService.getOrderById(99L)).thenThrow(new ResourceNotFoundException("Order not found with id: 99"));

        mockMvc.perform(get("/api/orders/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Order not found with id: 99"));
    }

    // ─── GET /api/orders ─────────────────────────────────────────────────────────

    @Test
    void getOrders_noFilter_returns200WithAll() throws Exception {
        when(orderService.getOrders(null)).thenReturn(List.of(sampleOrderResponse));

        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    void getOrders_withStatusFilter_returns200Filtered() throws Exception {
        when(orderService.getOrders(OrderStatus.PENDING)).thenReturn(List.of(sampleOrderResponse));

        mockMvc.perform(get("/api/orders").param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("PENDING"));
    }

    // ─── PATCH /api/orders/{orderId}/status ──────────────────────────────────────

    @Test
    void updateOrderStatus_validTransition_returns200() throws Exception {
        OrderResponse updated = OrderResponse.builder()
                .id(1L).customerName("Alice").customerEmail("alice@example.com")
                .status(OrderStatus.PROCESSING).totalAmount(new BigDecimal("999.00"))
                .items(List.of()).createdAt(Instant.now()).updatedAt(Instant.now())
                .build();

        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest();
        request.setStatus(OrderStatus.PROCESSING);

        when(orderService.updateOrderStatus(eq(1L), any())).thenReturn(updated);

        mockMvc.perform(patch("/api/orders/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PROCESSING"));
    }

    @Test
    void updateOrderStatus_invalidTransition_returns409() throws Exception {
        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest();
        request.setStatus(OrderStatus.DELIVERED);

        when(orderService.updateOrderStatus(eq(1L), any()))
                .thenThrow(new InvalidOrderStateException(OrderStatus.PENDING, OrderStatus.DELIVERED));

        mockMvc.perform(patch("/api/orders/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void updateOrderStatus_missingStatusField_returns400() throws Exception {
        mockMvc.perform(patch("/api/orders/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.status").exists());
    }

    // ─── PATCH /api/orders/{orderId}/cancel ──────────────────────────────────────

    @Test
    void cancelOrder_pendingOrder_returns200() throws Exception {
        OrderResponse cancelled = OrderResponse.builder()
                .id(1L).customerName("Alice").customerEmail("alice@example.com")
                .status(OrderStatus.CANCELLED).totalAmount(new BigDecimal("999.00"))
                .items(List.of()).createdAt(Instant.now()).updatedAt(Instant.now())
                .build();

        when(orderService.cancelOrder(1L)).thenReturn(cancelled);

        mockMvc.perform(patch("/api/orders/1/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));
    }

    @Test
    void cancelOrder_nonPendingOrder_returns409() throws Exception {
        when(orderService.cancelOrder(2L))
                .thenThrow(new InvalidOrderStateException("Only pending orders can be cancelled"));

        mockMvc.perform(patch("/api/orders/2/cancel"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Only pending orders can be cancelled"));
    }

    @Test
    void cancelOrder_orderNotFound_returns404() throws Exception {
        when(orderService.cancelOrder(99L))
                .thenThrow(new ResourceNotFoundException("Order not found with id: 99"));

        mockMvc.perform(patch("/api/orders/99/cancel"))
                .andExpect(status().isNotFound());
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
}
