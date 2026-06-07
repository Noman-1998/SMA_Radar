package com.smaradar.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "coin_data", indexes = {
    @Index(name = "idx_symbol", columnList = "symbol"),
    @Index(name = "idx_last_updated", columnList = "last_updated")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class CoinData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String symbol;

    @Column(name = "coin_name", nullable = false, length = 100)
    private String coinName;

    @Column(name = "current_price", precision = 20, scale = 8)
    private BigDecimal currentPrice;

    @Column(name = "volume_24h", precision = 30, scale = 8)
    private BigDecimal volume24h;

    // 4 Hour SMA
    @Column(name = "sma_4h", precision = 20, scale = 8)
    private BigDecimal sma4h;

    @Column(name = "pct_below_sma_4h", precision = 10, scale = 4)
    private BigDecimal pctBelowSma4h;

    // Daily SMA
    @Column(name = "sma_daily", precision = 20, scale = 8)
    private BigDecimal smaDaily;

    @Column(name = "pct_below_sma_daily", precision = 10, scale = 4)
    private BigDecimal pctBelowSmaDaily;

    // Weekly SMA
    @Column(name = "sma_weekly", precision = 20, scale = 8)
    private BigDecimal smaWeekly;

    @Column(name = "pct_below_sma_weekly", precision = 10, scale = 4)
    private BigDecimal pctBelowSmaWeekly;

    // Monthly SMA
    @Column(name = "sma_monthly", precision = 20, scale = 8)
    private BigDecimal smaMonthly;

    @Column(name = "pct_below_sma_monthly", precision = 10, scale = 4)
    private BigDecimal pctBelowSmaMonthly;

    @Column(name = "rank_by_volume")
    private Integer rankByVolume;

    @Column(name = "data_source", length = 50)
    private String dataSource;

    @UpdateTimestamp
    @Column(name = "last_updated")
    private LocalDateTime lastUpdated;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;
}
