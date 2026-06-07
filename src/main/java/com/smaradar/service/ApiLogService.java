package com.smaradar.service;

import com.smaradar.entity.ApiCallLog;
import com.smaradar.repository.ApiCallLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApiLogService {

    private final ApiCallLogRepository apiCallLogRepository;

    @Async
    public void logSuccess(String provider, String endpoint, long responseTimeMs) {
        try {
            ApiCallLog logEntry = ApiCallLog.builder()
                    .apiProvider(provider)
                    .endpoint(truncate(endpoint, 255))
                    .status("SUCCESS")
                    .responseTimeMs(responseTimeMs)
                    .build();
            apiCallLogRepository.save(logEntry);
        } catch (Exception e) {
            log.warn("Failed to log API call: {}", e.getMessage());
        }
    }

    @Async
    public void logError(String provider, String endpoint, String error, long responseTimeMs) {
        try {
            ApiCallLog logEntry = ApiCallLog.builder()
                    .apiProvider(provider)
                    .endpoint(truncate(endpoint, 255))
                    .status("ERROR")
                    .responseTimeMs(responseTimeMs)
                    .errorMessage(truncate(error, 500))
                    .build();
            apiCallLogRepository.save(logEntry);
        } catch (Exception e) {
            log.warn("Failed to log API error: {}", e.getMessage());
        }
    }

    private String truncate(String s, int maxLen) {
        if (s == null) return null;
        return s.length() > maxLen ? s.substring(0, maxLen) : s;
    }
}
