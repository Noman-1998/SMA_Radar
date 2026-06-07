package com.smaradar.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CoinDataDto {

    private Long id;
    private String symbol;
    private String coinName;
    private BigDecimal currentPrice;
    private BigDecimal volume24h;

    // 4H SMA
    private BigDecimal sma4h;
    private BigDecimal pctBelowSma4h;
    private boolean belowSma4h;

    // Daily SMA
    private BigDecimal smaDaily;
    private BigDecimal pctBelowSmaDaily;
    private boolean belowSmaDaily;

    // Weekly SMA
    private BigDecimal smaWeekly;
    private BigDecimal pctBelowSmaWeekly;
    private boolean belowSmaWeekly;

    // Monthly SMA
    private BigDecimal smaMonthly;
    private BigDecimal pctBelowSmaMonthly;
    private boolean belowSmaMonthly;

    private Integer rankByVolume;
    private String dataSource;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastUpdated;
}
