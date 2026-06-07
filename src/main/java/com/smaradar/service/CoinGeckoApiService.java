package com.smaradar.service;

import com.smaradar.config.ApiProperties;
import com.smaradar.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class CoinGeckoApiService {

    private final RestTemplate restTemplate;
    private final ApiProperties apiProperties;
    private final ApiLogService apiLogService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Fetch top 50 coins by volume from CoinGecko
     */
    public List<Map<String, Object>> fetchTop50ByVolume() {
        long start = System.currentTimeMillis();
        String url = apiProperties.getCoingecko().getBaseUrl() +
                apiProperties.getCoingecko().getMarketsUrl() +
                "?vs_currency=usd&order=volume_desc&per_page=50&page=1&sparkline=false";
        try {
            log.info("Fetching CoinGecko top 50 coins...");
            String response = restTemplate.getForObject(url, String.class);
            JsonNode nodes = objectMapper.readTree(response);

            List<Map<String, Object>> result = new ArrayList<>();
            for (JsonNode node : nodes) {
                Map<String, Object> coin = new HashMap<>();
                coin.put("id", node.path("id").asText());
                coin.put("symbol", node.path("symbol").asText().toUpperCase() + "USDT");
                coin.put("name", node.path("name").asText());
                coin.put("price", new BigDecimal(node.path("current_price").asText("0")));
                coin.put("volume", node.path("total_volume").asDouble());
                result.add(coin);
            }

            apiLogService.logSuccess("COINGECKO", url, System.currentTimeMillis() - start);
            log.info("CoinGecko returned {} coins", result.size());
            return result;

        } catch (HttpClientErrorException.TooManyRequests e) {
            apiLogService.logError("COINGECKO", url, "Rate limit exceeded", System.currentTimeMillis() - start);
            throw new ApiException("COINGECKO", "Rate limit exceeded");
        } catch (Exception e) {
            apiLogService.logError("COINGECKO", url, e.getMessage(), System.currentTimeMillis() - start);
            throw new ApiException("COINGECKO", "Failed: " + e.getMessage(), e);
        }
    }

    /**
     * Fetch historical prices to calculate SMA
     * @param coinId CoinGecko coin ID
     * @param days number of days of history
     */
    public List<BigDecimal> fetchDailyClosingPrices(String coinId, int days) {
        long start = System.currentTimeMillis();
        String url = apiProperties.getCoingecko().getBaseUrl() + "/coins/" + coinId +
                "/market_chart?vs_currency=usd&days=" + days + "&interval=daily";
        try {
            String response = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(response);
            JsonNode prices = root.get("prices");

            List<BigDecimal> closePrices = new ArrayList<>();
            for (JsonNode price : prices) {
                closePrices.add(new BigDecimal(price.get(1).asText()));
            }

            apiLogService.logSuccess("COINGECKO", url, System.currentTimeMillis() - start);
            return closePrices;

        } catch (Exception e) {
            apiLogService.logError("COINGECKO", url, e.getMessage(), System.currentTimeMillis() - start);
            log.warn("CoinGecko failed to fetch prices for {}: {}", coinId, e.getMessage());
            return Collections.emptyList();
        }
    }

    public boolean isAvailable() {
        try {
            String url = apiProperties.getCoingecko().getBaseUrl() + "/ping";
            restTemplate.getForObject(url, String.class);
            return true;
        } catch (Exception e) {
            log.warn("CoinGecko not available: {}", e.getMessage());
            return false;
        }
    }

    // Map common symbols to CoinGecko IDs
    public String getCoinGeckoId(String symbol) {
        Map<String, String> knownIds = new HashMap<>();
        knownIds.put("BTC", "bitcoin");
        knownIds.put("ETH", "ethereum");
        knownIds.put("BNB", "binancecoin");
        knownIds.put("SOL", "solana");
        knownIds.put("XRP", "ripple");
        knownIds.put("ADA", "cardano");
        knownIds.put("DOGE", "dogecoin");
        knownIds.put("TRX", "tron");
        knownIds.put("MATIC", "matic-network");
        knownIds.put("DOT", "polkadot");
        knownIds.put("LTC", "litecoin");
        knownIds.put("AVAX", "avalanche-2");
        knownIds.put("LINK", "chainlink");
        knownIds.put("ATOM", "cosmos");
        knownIds.put("UNI", "uniswap");
        knownIds.put("XLM", "stellar");
        knownIds.put("ETC", "ethereum-classic");
        knownIds.put("NEAR", "near");
        knownIds.put("APT", "aptos");
        knownIds.put("FIL", "filecoin");
        // Lowercase lookup
        String baseSymbol = symbol.replace("USDT", "");
        return knownIds.getOrDefault(baseSymbol, baseSymbol.toLowerCase());
    }
}
