package com.smaradar.controller;

import com.smaradar.dto.ApiResponseDto;
import com.smaradar.dto.CoinDataDto;
import com.smaradar.dto.ScanFilterRequest;
import com.smaradar.service.CryptoScannerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Slf4j
public class CryptoApiController {

    private final CryptoScannerService cryptoScannerService;

    /**
     * Get filtered coins
     */
    @GetMapping("/coins")
    public ResponseEntity<ApiResponseDto<List<CoinDataDto>>> getCoins(
            @RequestParam(required = false, defaultValue = "false") boolean h4,
            @RequestParam(required = false, defaultValue = "false") boolean daily,
            @RequestParam(required = false, defaultValue = "false") boolean weekly,
            @RequestParam(required = false, defaultValue = "false") boolean monthly,
            @RequestParam(required = false, defaultValue = "false") boolean all,
            @RequestParam(required = false, defaultValue = "") String search,
            @RequestParam(required = false, defaultValue = "rank") String sortBy,
            @RequestParam(required = false, defaultValue = "asc") String sortDir) {

        ScanFilterRequest filter = ScanFilterRequest.builder()
                .include4h(h4).includeDaily(daily).includeWeekly(weekly)
                .includeMonthly(monthly).includeAll(all).search(search)
                .sortBy(sortBy).sortDir(sortDir).build();

        List<CoinDataDto> coins = cryptoScannerService.getCoinsWithFilter(filter);

        ApiResponseDto<List<CoinDataDto>> response = ApiResponseDto.<List<CoinDataDto>>builder()
                .success(true)
                .data(coins)
                .totalCount(coins.size())
                .dataSource(cryptoScannerService.getLastDataSource())
                .build();

        return ResponseEntity.ok(response);
    }

    /**
     * Trigger manual refresh
     */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponseDto<String>> refresh() {
        log.info("Manual refresh triggered via API");
        try {
            cryptoScannerService.refreshAllCoinData();
            return ResponseEntity.ok(
                ApiResponseDto.<String>builder()
                    .success(true)
                    .message("Data refreshed successfully")
                    .dataSource(cryptoScannerService.getLastDataSource())
                    .build()
            );
        } catch (Exception e) {
            log.error("Manual refresh failed: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(ApiResponseDto.error("Refresh failed: " + e.getMessage()));
        }
    }

    /**
     * Get all coins without filter
     */
    @GetMapping("/coins/all")
    public ResponseEntity<ApiResponseDto<List<CoinDataDto>>> getAllCoins() {
        List<CoinDataDto> coins = cryptoScannerService.getAllCoins();
        return ResponseEntity.ok(ApiResponseDto.<List<CoinDataDto>>builder()
                .success(true)
                .data(coins)
                .totalCount(coins.size())
                .dataSource(cryptoScannerService.getLastDataSource())
                .build());
    }

    /**
     * Status endpoint
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> status() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "dataSource", cryptoScannerService.getLastDataSource(),
                "lastRefreshMs", cryptoScannerService.getLastRefreshTime()
        ));
    }
}
