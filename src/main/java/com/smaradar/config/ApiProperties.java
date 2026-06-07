package com.smaradar.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app.api")
@Getter
@Setter
public class ApiProperties {

    private BinanceProps binance = new BinanceProps();
    private CoingeckoProps coingecko = new CoingeckoProps();
    private RetryProps retry = new RetryProps();

    @Getter
    @Setter
    public static class BinanceProps {
        private String baseUrl;
        private String klinesUrl;
        private String tickerUrl;
        private String exchangeInfoUrl;
    }

    @Getter
    @Setter
    public static class CoingeckoProps {
        private String baseUrl;
        private String marketsUrl;
        private String marketChartUrl;
    }

    @Getter
    @Setter
    public static class RetryProps {
        private int maxAttempts = 3;
        private long delayMs = 1000;
    }
}
