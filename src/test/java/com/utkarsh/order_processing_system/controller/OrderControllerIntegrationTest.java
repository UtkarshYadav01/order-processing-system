package com.utkarsh.order_processing_system.controller;

import com.utkarsh.order_processing_system.dto.request.UpdateOrderStatusRequest;
import com.utkarsh.order_processing_system.dto.response.OrderResponse;
import com.utkarsh.order_processing_system.entity.OrderStatus;
import com.utkarsh.order_processing_system.exception.GlobalExceptionHandler;
import com.utkarsh.order_processing_system.exception.InvalidOrderStateException;
import com.utkarsh.order_processing_system.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OrderControllerIntegrationTest {

    private MockMvc mockMvc;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = mock(OrderService.class);
        OrderController orderController = new OrderController(orderService);
        mockMvc = MockMvcBuilders.standaloneSetup(orderController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void cancelOrderEndpointCancelsPendingOrder() throws Exception {
        OrderResponse cancelledOrder = OrderResponse.builder()
                .id(1L)
                .customerName("Pending Customer")
                .customerEmail("pending@example.com")
                .status(OrderStatus.CANCELLED)
                .build();

        when(orderService.cancelOrder(1L)).thenReturn(cancelledOrder);

        mockMvc.perform(patch("/api/orders/{orderId}/cancel", 1L)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Order cancelled successfully"))
                .andExpect(jsonPath("$.data.id").value(1L))
                .andExpect(jsonPath("$.data.status").value(OrderStatus.CANCELLED.name()));
    }

    @Test
    void cancelOrderEndpointRejectsNonPendingOrder() throws Exception {
        when(orderService.cancelOrder(2L)).thenThrow(new InvalidOrderStateException("Only pending orders can be cancelled"));

        mockMvc.perform(patch("/api/orders/{orderId}/cancel", 2L)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Only pending orders can be cancelled"));
    }

    @Test
    void updateOrderStatusEndpointUpdatesOrderStatus() throws Exception {
        OrderResponse shippedOrder = OrderResponse.builder()
                .id(3L)
                .customerName("Processing Customer")
                .customerEmail("processing@example.com")
                .status(OrderStatus.SHIPPED)
                .build();

        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest();
        request.setStatus(OrderStatus.SHIPPED);

        when(orderService.updateOrderStatus(3L, request)).thenReturn(shippedOrder);

        mockMvc.perform(patch("/api/orders/{orderId}/status", 3L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "SHIPPED"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Order status updated successfully"))
                .andExpect(jsonPath("$.data.id").value(3L))
                .andExpect(jsonPath("$.data.status").value(OrderStatus.SHIPPED.name()));
    }

    @Test
    void updateOrderStatusEndpointRejectsInvalidTransition() throws Exception {
        when(orderService.updateOrderStatus(org.mockito.ArgumentMatchers.eq(4L), org.mockito.ArgumentMatchers.any(UpdateOrderStatusRequest.class)))
                .thenThrow(new InvalidOrderStateException("Invalid Order State from PENDING to DELIVERED"));

        mockMvc.perform(patch("/api/orders/{orderId}/status", 4L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "DELIVERED"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Invalid Order State from PENDING to DELIVERED"));
    }

}
