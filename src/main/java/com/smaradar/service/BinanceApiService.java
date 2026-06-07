package com.smaradar.service;

import com.smaradar.config.ApiProperties;
import com.smaradar.config.CacheConfig;
import com.smaradar.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class BinanceApiService {

    private final RestTemplate restTemplate;
    private final ApiProperties apiProperties;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ApiLogService apiLogService;

    // How many candles per SMA timeframe
    public static final int SMA_4H_PERIODS = 34;    // 34 x 4h candles
    public static final int SMA_DAILY_PERIODS = 34;  // 34 daily candles
    public static final int SMA_WEEKLY_PERIODS = 34; // 34 weekly candles
    public static final int SMA_MONTHLY_PERIODS = 34;// 34 monthly candles

    /**
     * Fetch top 50 USDT trading pairs by 24h volume
     */
    @Cacheable(value = CacheConfig.CACHE_TICKERS, key = "'binance_top50'")
    @Retryable(retryFor = {ApiException.class}, maxAttempts = 3, backoff = @Backoff(delay = 1000))
    public List<Map<String, Object>> fetchTop50ByVolume() {
        long start = System.currentTimeMillis();
        String url = apiProperties.getBinance().getBaseUrl() + apiProperties.getBinance().getTickerUrl();
        try {
            log.info("Fetching Binance 24hr tickers...");
            String response = restTemplate.getForObject(url, String.class);
            JsonNode nodes = objectMapper.readTree(response);

            List<Map<String, Object>> pairs = new ArrayList<>();
            for (JsonNode node : nodes) {
                String symbol = node.get("symbol").asText();
                if (symbol.endsWith("USDT")) {
                    double volume = node.get("quoteVolume").asDouble();
                    String lastPrice = node.get("lastPrice").asText();
                    Map<String, Object> pair = new HashMap<>();
                    pair.put("symbol", symbol);
                    pair.put("volume", volume);
                    pair.put("price", new BigDecimal(lastPrice));
                    pairs.add(pair);
                }
            }

            // Sort by quote volume descending, return top 50
            pairs.sort((a, b) -> Double.compare((double) b.get("volume"), (double) a.get("volume")));
            List<Map<String, Object>> top50 = pairs.subList(0, Math.min(50, pairs.size()));

            apiLogService.logSuccess("BINANCE", apiProperties.getBinance().getTickerUrl(),
                    System.currentTimeMillis() - start);
            log.info("Successfully fetched {} USDT pairs from Binance", top50.size());
            return top50;

        } catch (HttpClientErrorException.TooManyRequests e) {
            apiLogService.logError("BINANCE", url, "Rate limit exceeded", System.currentTimeMillis() - start);
            throw new ApiException("BINANCE", "Rate limit exceeded");
        } catch (HttpClientErrorException e) {
            apiLogService.logError("BINANCE", url, e.getMessage(), System.currentTimeMillis() - start);
            throw new ApiException("BINANCE", "HTTP error: " + e.getStatusCode(), e);
        } catch (ResourceAccessException e) {
            apiLogService.logError("BINANCE", url, "Connection timeout", System.currentTimeMillis() - start);
            throw new ApiException("BINANCE", "Connection timeout", e);
        } catch (Exception e) {
            apiLogService.logError("BINANCE", url, e.getMessage(), System.currentTimeMillis() - start);
            throw new ApiException("BINANCE", "Unexpected error: " + e.getMessage(), e);
        }
    }

    /**
     * Fetch klines (candlestick) data for SMA calculation
     * @param symbol e.g. BTCUSDT
     * @param interval e.g. 4h, 1d, 1w, 1M
     * @param limit number of candles
     */
    @Cacheable(value = CacheConfig.CACHE_KLINES, key = "#symbol + '_' + #interval")
    @Retryable(retryFor = {ApiException.class}, maxAttempts = 3, backoff = @Backoff(delay = 1000))
    public List<BigDecimal> fetchClosingPrices(String symbol, String interval, int limit) {
        long start = System.currentTimeMillis();
        String url = apiProperties.getBinance().getBaseUrl() +
                apiProperties.getBinance().getKlinesUrl() +
                "?symbol=" + symbol + "&interval=" + interval + "&limit=" + limit;
        try {
            String response = restTemplate.getForObject(url, String.class);
            JsonNode klines = objectMapper.readTree(response);

            List<BigDecimal> closePrices = new ArrayList<>();
            for (JsonNode kline : klines) {
                // kline[4] is the close price
                closePrices.add(new BigDecimal(kline.get(4).asText()));
            }

            apiLogService.logSuccess("BINANCE", url, System.currentTimeMillis() - start);
            return closePrices;

        } catch (HttpClientErrorException.TooManyRequests e) {
            apiLogService.logError("BINANCE", url, "Rate limit exceeded", System.currentTimeMillis() - start);
            throw new ApiException("BINANCE", "Rate limit exceeded for klines");
        } catch (Exception e) {
            apiLogService.logError("BINANCE", url, e.getMessage(), System.currentTimeMillis() - start);
            throw new ApiException("BINANCE", "Failed to fetch klines for " + symbol + ": " + e.getMessage(), e);
        }
    }

    /**
     * Fetch exchange info to get base asset (coin name) from symbol
     */
    public Map<String, String> fetchSymbolToNameMap() {
        String url = apiProperties.getBinance().getBaseUrl() +
                apiProperties.getBinance().getExchangeInfoUrl();
        try {
            String response = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(response);
            JsonNode symbols = root.get("symbols");

            Map<String, String> symbolMap = new HashMap<>();
            for (JsonNode sym : symbols) {
                String symbol = sym.get("symbol").asText();
                String baseAsset = sym.get("baseAsset").asText();
                symbolMap.put(symbol, baseAsset);
            }
            return symbolMap;
        } catch (Exception e) {
            log.warn("Could not fetch exchange info, using symbol as name: {}", e.getMessage());
            return Collections.emptyMap();
        }
    }

    public boolean isAvailable() {
        try {
            String url = apiProperties.getBinance().getBaseUrl() + "/api/v3/ping";
            restTemplate.getForObject(url, String.class);
            return true;
        } catch (Exception e) {
            log.warn("Binance is not available: {}", e.getMessage());
            return false;
        }
    }
}