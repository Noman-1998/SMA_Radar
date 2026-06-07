-- ============================================================
-- CryptoSMA Scanner — Database Schema
-- MySQL 8.x
-- ============================================================

CREATE DATABASE IF NOT EXISTS sma_radar
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE sma_radar;

-- ──────────────────────────────────────────
-- Main coin data table
-- ──────────────────────────────────────────
CREATE TABLE IF NOT EXISTS coin_data (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    symbol              VARCHAR(20)     NOT NULL,
    coin_name           VARCHAR(100)    NOT NULL,
    current_price       DECIMAL(20, 8),
    volume_24h          DECIMAL(30, 8),

    -- 4 Hour SMA
    sma_4h              DECIMAL(20, 8),
    pct_below_sma_4h    DECIMAL(10, 4),

    -- Daily SMA
    sma_daily           DECIMAL(20, 8),
    pct_below_sma_daily DECIMAL(10, 4),

    -- Weekly SMA
    sma_weekly          DECIMAL(20, 8),
    pct_below_sma_weekly DECIMAL(10, 4),

    -- Monthly SMA
    sma_monthly         DECIMAL(20, 8),
    pct_below_sma_monthly DECIMAL(10, 4),

    rank_by_volume      INT,
    data_source         VARCHAR(50),
    is_active           TINYINT(1)      DEFAULT 1,
    last_updated        DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE KEY uk_symbol (symbol),
    INDEX idx_rank (rank_by_volume),
    INDEX idx_last_updated (last_updated),
    INDEX idx_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ──────────────────────────────────────────
-- API call log table
-- ──────────────────────────────────────────
CREATE TABLE IF NOT EXISTS api_call_log (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    api_provider     VARCHAR(50),
    endpoint         VARCHAR(255),
    status           VARCHAR(20),
    response_time_ms BIGINT,
    error_message    VARCHAR(500),
    called_at        DATETIME DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_provider (api_provider),
    INDEX idx_called_at (called_at),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ──────────────────────────────────────────
-- Optional: clean logs older than 7 days (event)
-- ──────────────────────────────────────────
-- Uncomment if MySQL events are enabled:
-- CREATE EVENT IF NOT EXISTS clean_old_logs
--     ON SCHEDULE EVERY 1 DAY
--     DO DELETE FROM api_call_log WHERE called_at < DATE_SUB(NOW(), INTERVAL 7 DAY);
