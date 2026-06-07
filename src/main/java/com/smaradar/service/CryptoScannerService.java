package com.smaradar.service;

import com.smaradar.dto.CoinDataDto;
import com.smaradar.dto.ScanFilterRequest;
import com.smaradar.entity.CoinData;
import com.smaradar.exception.ApiException;
import com.smaradar.repository.CoinDataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CryptoScannerService {

    private final BinanceApiService binanceApiService;
    private final CoinGeckoApiService coinGeckoApiService;
    private final SmaCalculatorService smaCalculator;
    private final CoinDataRepository coinDataRepository;

    private static final int SMA_PERIODS = 34;
    private volatile String lastDataSource = "NONE";
    private volatile long lastRefreshTime = 0;

    /**
     * Main method: fetch top 50 coins, calculate SMAs, save to DB.
     * Tries Binance first, falls back to CoinGecko.
     */
    @Transactional
    public void refreshAllCoinData() {
        log.info("=== Starting crypto data refresh ===");
        long start = System.currentTimeMillis();

        boolean binanceUsed = false;

        // Try Binance first
        if (binanceApiService.isAvailable()) {
            try {
                refreshFromBinance();
                binanceUsed = true;
                lastDataSource = "BINANCE";
            } catch (ApiException ex) {
                log.warn("Binance failed ({}), falling back to CoinGecko", ex.getMessage());
            } catch (Exception ex) {
                log.warn("Binance unexpected failure, falling back to CoinGecko: {}", ex.getMessage());
            }
        } else {
            log.warn("Binance ping failed, using CoinGecko fallback");
        }

        // Fallback to CoinGecko
        if (!binanceUsed) {
            try {
                refreshFromCoinGecko();
                lastDataSource = "COINGECKO";
            } catch (Exception ex) {
                log.error("Both Binance and CoinGecko failed: {}", ex.getMessage());
                lastDataSource = "FAILED";
            }
        }

        lastRefreshTime = System.currentTimeMillis();
        log.info("=== Refresh complete in {}ms. Source: {} ===",
                System.currentTimeMillis() - start, lastDataSource);
    }

    private void refreshFromBinance() {
        log.info("Fetching data from Binance...");
        List<Map<String, Object>> top50 = binanceApiService.fetchTop50ByVolume();
        Map<String, String> symbolToName = binanceApiService.fetchSymbolToNameMap();

        List<String> processedSymbols = new ArrayList<>();
        int rank = 1;

        for (Map<String, Object> ticker : top50) {
            String symbol = (String) ticker.get("symbol");
            BigDecimal currentPrice = (BigDecimal) ticker.get("price");
            double volume = (double) ticker.get("volume");
            String coinName = symbolToName.getOrDefault(symbol, symbol.replace("USDT", ""));

            try {
                // Fetch kline data for all timeframes
                List<BigDecimal> prices4h = binanceApiService.fetchClosingPrices(symbol, "4h", SMA_PERIODS + 5);
                List<BigDecimal> pricesDaily = binanceApiService.fetchClosingPrices(symbol, "1d", SMA_PERIODS + 5);
                List<BigDecimal> pricesWeekly = binanceApiService.fetchClosingPrices(symbol, "1w", SMA_PERIODS + 5);
                List<BigDecimal> pricesMonthly = binanceApiService.fetchClosingPrices(symbol, "1M", SMA_PERIODS + 5);

                buildAndSaveCoinData(symbol, coinName, currentPrice, new BigDecimal(volume),
                        prices4h, pricesDaily, pricesWeekly, pricesMonthly, rank++, "BINANCE");

                processedSymbols.add(symbol);
            } catch (Exception e) {
                log.warn("Failed to process {} from Binance: {}", symbol, e.getMessage());
                processedSymbols.add(symbol); // still mark as processed
            }
        }

        if (!processedSymbols.isEmpty()) {
            coinDataRepository.deactivateCoinsNotIn(processedSymbols);
        }
    }

    private void refreshFromCoinGecko() {
        log.info("Fetching data from CoinGecko...");
        List<Map<String, Object>> top50 = coinGeckoApiService.fetchTop50ByVolume();

        List<String> processedSymbols = new ArrayList<>();
        int rank = 1;

        for (Map<String, Object> coin : top50) {
            String symbol = (String) coin.get("symbol");
            String coinId = (String) coin.get("id");
            String coinName = (String) coin.get("name");
            BigDecimal currentPrice = (BigDecimal) coin.get("price");
            double volume = (double) coin.get("volume");

            try {
                // CoinGecko provides daily data; for 4h/weekly/monthly we approximate
                List<BigDecimal> dailyPrices = coinGeckoApiService.fetchDailyClosingPrices(coinId, SMA_PERIODS + 10);
                List<BigDecimal> weeklyPrices = sampleWeekly(dailyPrices, SMA_PERIODS);
                List<BigDecimal> monthlyPrices = sampleMonthly(dailyPrices);

                buildAndSaveCoinData(symbol, coinName, currentPrice, new BigDecimal(volume),
                        dailyPrices,  // 4h approximated with daily
                        dailyPrices,
                        weeklyPrices,
                        monthlyPrices,
                        rank++, "COINGECKO");

                processedSymbols.add(symbol);
            } catch (Exception e) {
                log.warn("Failed to process {} from CoinGecko: {}", symbol, e.getMessage());
                processedSymbols.add(symbol);
            }
        }

        if (!processedSymbols.isEmpty()) {
            coinDataRepository.deactivateCoinsNotIn(processedSymbols);
        }
    }

    private void buildAndSaveCoinData(String symbol, String coinName, BigDecimal currentPrice,
                                       BigDecimal volume, List<BigDecimal> prices4h,
                                       List<BigDecimal> pricesDaily, List<BigDecimal> pricesWeekly,
                                       List<BigDecimal> pricesMonthly, int rank, String source) {
        BigDecimal sma4h = smaCalculator.calculateSma(prices4h, SMA_PERIODS);
        BigDecimal smaDaily = smaCalculator.calculateSma(pricesDaily, SMA_PERIODS);
        BigDecimal smaWeekly = smaCalculator.calculateSma(pricesWeekly, SMA_PERIODS);
        BigDecimal smaMonthly = smaCalculator.calculateSma(pricesMonthly, SMA_PERIODS);

        CoinData coin = coinDataRepository.findBySymbol(symbol).orElse(new CoinData());
        coin.setSymbol(symbol);
        coin.setCoinName(coinName);
        coin.setCurrentPrice(currentPrice);
        coin.setVolume24h(volume);
        coin.setRankByVolume(rank);
        coin.setDataSource(source);
        coin.setIsActive(true);

        coin.setSma4h(sma4h);
        coin.setPctBelowSma4h(smaCalculator.calculatePercentageBelowSma(currentPrice, sma4h));

        coin.setSmaDaily(smaDaily);
        coin.setPctBelowSmaDaily(smaCalculator.calculatePercentageBelowSma(currentPrice, smaDaily));

        coin.setSmaWeekly(smaWeekly);
        coin.setPctBelowSmaWeekly(smaCalculator.calculatePercentageBelowSma(currentPrice, smaWeekly));

        coin.setSmaMonthly(smaMonthly);
        coin.setPctBelowSmaMonthly(smaCalculator.calculatePercentageBelowSma(currentPrice, smaMonthly));

        coinDataRepository.save(coin);
        log.debug("Saved {} | Price: {} | 4h SMA: {} | D SMA: {}", symbol, currentPrice, sma4h, smaDaily);
    }

    // Sample every 7th daily price to approximate weekly
    private List<BigDecimal> sampleWeekly(List<BigDecimal> dailyPrices, int limit) {
        List<BigDecimal> weekly = new ArrayList<>();
        for (int i = 0; i < dailyPrices.size(); i += 7) {
            weekly.add(dailyPrices.get(i));
        }
        return weekly.size() > limit ? weekly.subList(weekly.size() - limit, weekly.size()) : weekly;
    }

    // Sample every 30th daily price to approximate monthly
    private List<BigDecimal> sampleMonthly(List<BigDecimal> dailyPrices) {
        List<BigDecimal> monthly = new ArrayList<>();
        for (int i = 0; i < dailyPrices.size(); i += 30) {
            monthly.add(dailyPrices.get(i));
        }
        return monthly;
    }

    // =====================
    // Query Methods
    // =====================

    public List<CoinDataDto> getCoinsWithFilter(ScanFilterRequest filter) {
        List<CoinData> coins;

        if (filter.getSearch() != null && !filter.getSearch().isBlank()) {
            coins = coinDataRepository.searchCoins(filter.getSearch().trim());
        } else if (filter.isIncludeAll()) {
            coins = coinDataRepository.findCoinsBelowAnySma();
        } else {
            Set<String> symbolSet = new HashSet<>();
            List<CoinData> result = new ArrayList<>();

            if (filter.isInclude4h()) addUnique(coinDataRepository.findCoinsBelowSma4h(), result, symbolSet);
            if (filter.isIncludeDaily()) addUnique(coinDataRepository.findCoinsBelowSmaDaily(), result, symbolSet);
            if (filter.isIncludeWeekly()) addUnique(coinDataRepository.findCoinsBelowSmaWeekly(), result, symbolSet);
            if (filter.isIncludeMonthly()) addUnique(coinDataRepository.findCoinsBelowSmaMonthly(), result, symbolSet);

            if (!filter.isInclude4h() && !filter.isIncludeDaily() && !filter.isIncludeWeekly() && !filter.isIncludeMonthly()) {
                coins = coinDataRepository.findAllByIsActiveTrueOrderByRankByVolumeAsc();
            } else {
                coins = result;
            }
        }

        List<CoinDataDto> dtos = coins.stream().map(this::toDto).collect(Collectors.toList());

        // Sorting
        if (filter.getSortBy() != null && !filter.getSortBy().isBlank()) {
            sortDtos(dtos, filter.getSortBy(), "asc".equalsIgnoreCase(filter.getSortDir()));
        }

        return dtos;
    }

    private void addUnique(List<CoinData> source, List<CoinData> target, Set<String> seen) {
        for (CoinData c : source) {
            if (seen.add(c.getSymbol())) {
                target.add(c);
            }
        }
    }

    public List<CoinDataDto> getAllCoins() {
        return coinDataRepository.findAllByIsActiveTrueOrderByRankByVolumeAsc()
                .stream().map(this::toDto).collect(Collectors.toList());
    }

    public String getLastDataSource() {
        return lastDataSource;
    }

    public long getLastRefreshTime() {
        return lastRefreshTime;
    }

    private CoinDataDto toDto(CoinData coin) {
        return CoinDataDto.builder()
                .id(coin.getId())
                .symbol(coin.getSymbol())
                .coinName(coin.getCoinName())
                .currentPrice(coin.getCurrentPrice())
                .volume24h(coin.getVolume24h())
                .sma4h(coin.getSma4h())
                .pctBelowSma4h(coin.getPctBelowSma4h())
                .belowSma4h(coin.getPctBelowSma4h() != null && coin.getPctBelowSma4h().compareTo(BigDecimal.ZERO) > 0)
                .smaDaily(coin.getSmaDaily())
                .pctBelowSmaDaily(coin.getPctBelowSmaDaily())
                .belowSmaDaily(coin.getPctBelowSmaDaily() != null && coin.getPctBelowSmaDaily().compareTo(BigDecimal.ZERO) > 0)
                .smaWeekly(coin.getSmaWeekly())
                .pctBelowSmaWeekly(coin.getPctBelowSmaWeekly())
                .belowSmaWeekly(coin.getPctBelowSmaWeekly() != null && coin.getPctBelowSmaWeekly().compareTo(BigDecimal.ZERO) > 0)
                .smaMonthly(coin.getSmaMonthly())
                .pctBelowSmaMonthly(coin.getPctBelowSmaMonthly())
                .belowSmaMonthly(coin.getPctBelowSmaMonthly() != null && coin.getPctBelowSmaMonthly().compareTo(BigDecimal.ZERO) > 0)
                .rankByVolume(coin.getRankByVolume())
                .dataSource(coin.getDataSource())
                .lastUpdated(coin.getLastUpdated())
                .build();
    }

    private void sortDtos(List<CoinDataDto> dtos, String sortBy, boolean asc) {
        Comparator<CoinDataDto> comparator = switch (sortBy) {
            case "symbol" -> Comparator.comparing(CoinDataDto::getSymbol, Comparator.nullsLast(String::compareTo));
            case "price" -> Comparator.comparing(CoinDataDto::getCurrentPrice, Comparator.nullsLast(BigDecimal::compareTo));
            case "pct4h" -> Comparator.comparing(CoinDataDto::getPctBelowSma4h, Comparator.nullsLast(BigDecimal::compareTo));
            case "pctDaily" -> Comparator.comparing(CoinDataDto::getPctBelowSmaDaily, Comparator.nullsLast(BigDecimal::compareTo));
            case "pctWeekly" -> Comparator.comparing(CoinDataDto::getPctBelowSmaWeekly, Comparator.nullsLast(BigDecimal::compareTo));
            case "pctMonthly" -> Comparator.comparing(CoinDataDto::getPctBelowSmaMonthly, Comparator.nullsLast(BigDecimal::compareTo));
            default -> Comparator.comparing(CoinDataDto::getRankByVolume, Comparator.nullsLast(Integer::compareTo));
        };

        if (!asc) comparator = comparator.reversed();
        dtos.sort(comparator);
    }
}