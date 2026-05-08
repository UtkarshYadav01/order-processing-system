package com.utkarsh.order_processing_system.scheduler;

import com.utkarsh.order_processing_system.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderScheduler {

    private final OrderService orderService;

    @Value("${app.orders.pending-max-age-minutes:5}")
    private long pendingMaxAgeMinutes;

    @Scheduled(fixedDelayString = "${app.orders.scheduler.fixed-delay-ms:60000}")
    public void advancePendingOrders() {
        int updatedOrders = orderService.advancePendingOrders(Duration.ofMinutes(pendingMaxAgeMinutes));
        if (updatedOrders > 0) {
            log.info("Advanced {} pending orders to PROCESSING", updatedOrders);
        }
    }

}
