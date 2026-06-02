package com.ndt.ecommerce.order.scheduler;

import com.ndt.ecommerce.order.service.OrderTimeoutService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderTimeoutScheduler {

    private final OrderTimeoutService orderTimeoutService;

    @Scheduled(fixedRateString = "${app.order.payment-timeout-scheduler-fixed-rate-ms:900000}")
    public void runCancelExpiredOrders() {
        log.info("Starting OrderTimeoutScheduler...");
        try {
            orderTimeoutService.cancelExpiredUnpaidBankTransferOrders();
        } catch (Exception e) {
            log.error("Error occurred while running OrderTimeoutScheduler: {}", e.getMessage(), e);
        }
        log.info("Finished OrderTimeoutScheduler.");
    }
}
