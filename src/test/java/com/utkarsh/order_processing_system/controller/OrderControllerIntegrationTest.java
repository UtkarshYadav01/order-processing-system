package com.utkarsh.order_processing_system.controller;

import com.utkarsh.order_processing_system.entity.Order;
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
        Order pendingOrder = new Order();
        pendingOrder.setCustomerName("Pending Customer");
        pendingOrder.setCustomerEmail("pending@example.com");
        pendingOrder.setStatus(OrderStatus.PENDING);
        pendingOrder.setId(1L);

        Order cancelledOrder = new Order();
        cancelledOrder.setId(1L);
        cancelledOrder.setCustomerName("Pending Customer");
        cancelledOrder.setCustomerEmail("pending@example.com");
        cancelledOrder.setStatus(OrderStatus.CANCELLED);

        when(orderService.cancelOrder(1L)).thenReturn(cancelledOrder);

        mockMvc.perform(patch("/api/orders/{orderId}/cancel", pendingOrder.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(pendingOrder.getId()))
                .andExpect(jsonPath("$.status").value(OrderStatus.CANCELLED.name()));
    }

    @Test
    void cancelOrderEndpointRejectsNonPendingOrder() throws Exception {
        Order deliveredOrder = new Order();
        deliveredOrder.setCustomerName("Delivered Customer");
        deliveredOrder.setCustomerEmail("delivered@example.com");
        deliveredOrder.setStatus(OrderStatus.DELIVERED);
        deliveredOrder.setId(2L);

        when(orderService.cancelOrder(2L)).thenThrow(new InvalidOrderStateException("Only pending orders can be cancelled"));

        mockMvc.perform(patch("/api/orders/{orderId}/cancel", deliveredOrder.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Invalid order state"))
                .andExpect(jsonPath("$.detail").value("Only pending orders can be cancelled"));
    }

}
