package com.utkarsh.order_processing_system.scheduler;

import com.utkarsh.order_processing_system.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderScheduler {

    private final OrderService orderService;

    @Scheduled(
            fixedDelayString = "${app.orders.scheduler.fixed-delay-ms:300000}",
            initialDelayString = "${app.orders.scheduler.initial-delay-ms:300000}"
    )
    public void processPendingOrders() {
        try {
            int updatedOrders = orderService.processPendingOrders();
            if (updatedOrders > 0) {
                log.info("Processed {} pending orders to PROCESSING", updatedOrders);
            }
        } catch (Exception e) {
            log.error("Scheduler failed to process pending orders", e);
        }
    }

}
