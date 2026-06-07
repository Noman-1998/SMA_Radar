package com.smaradar.scheduler;

import com.smaradar.service.CryptoScannerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class CryptoDataScheduler {

    private final CryptoScannerService cryptoScannerService;

    /**
     * Initial data load on startup
     */
    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        log.info("Application started. Running initial data refresh...");
        try {
            cryptoScannerService.refreshAllCoinData();
        } catch (Exception e) {
            log.error("Initial data refresh failed: {}", e.getMessage());
        }
    }

    /**
     * Scheduled refresh every 15 minutes
     */
    @Scheduled(cron = "${app.scheduler.refresh-cron}")
    public void scheduledRefresh() {
        log.info("Scheduled refresh triggered...");
        try {
            cryptoScannerService.refreshAllCoinData();
        } catch (Exception e) {
            log.error("Scheduled refresh failed: {}", e.getMessage());
        }
    }
}
