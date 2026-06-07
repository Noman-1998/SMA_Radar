package com.smaradar.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@Slf4j
public class SmaCalculatorService {

    private static final int SCALE = 8;

    /**
     * Calculate Simple Moving Average from a list of closing prices.
     * The SMA is the average of the LAST `periods` prices.
     * Returns null if not enough data.
     */
    public BigDecimal calculateSma(List<BigDecimal> closePrices, int periods) {
        if (closePrices == null || closePrices.size() < periods) {
            log.debug("Not enough data to calculate SMA. Need {}, got {}",
                    periods, closePrices == null ? 0 : closePrices.size());
            return null;
        }

        List<BigDecimal> recent = closePrices.subList(closePrices.size() - periods, closePrices.size());
        BigDecimal sum = recent.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return sum.divide(BigDecimal.valueOf(periods), SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Calculate percentage below SMA.
     * Positive value means price is below SMA.
     * Negative value means price is above SMA.
     */
    public BigDecimal calculatePercentageBelowSma(BigDecimal currentPrice, BigDecimal sma) {
        if (currentPrice == null || sma == null || sma.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }

        // (SMA - Price) / SMA * 100
        BigDecimal diff = sma.subtract(currentPrice);
        return diff.divide(sma, SCALE, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(4, RoundingMode.HALF_UP);
    }

    /**
     * Returns true if currentPrice is below SMA (i.e. percentage > 0)
     */
    public boolean isBelowSma(BigDecimal currentPrice, BigDecimal sma) {
        if (currentPrice == null || sma == null) return false;
        return currentPrice.compareTo(sma) < 0;
    }
}
