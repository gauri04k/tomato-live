package com.tomato.dispatch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class DispatchWorker {

    private static final Logger log =
            LoggerFactory.getLogger(DispatchWorker.class);

    private final DispatchService dispatchService;

    public DispatchWorker(DispatchService dispatchService) {
        this.dispatchService = dispatchService;
    }

    @Async("dispatchExecutor")
    public void processDispatch(Long orderId) {
        try {
            dispatchService.dispatchOrder(orderId);
            log.info("Initial rider offer created for order {}", orderId);
        } catch (Exception ex) {
            log.error("Dispatch failed for order {}: {}", orderId, ex.getMessage());
        }
    }

    // Check expired offers every two seconds.
    @Scheduled(fixedDelay = 2000)
    public void processExpiredOffers() {
        try {
            int count = dispatchService.processExpiredOffers();

            if (count > 0) {
                log.info("Created {} replacement rider offer(s)", count);
            }
        } catch (Exception ex) {
            log.error("Expired-offer processing failed: {}", ex.getMessage());
        }
    }
}
