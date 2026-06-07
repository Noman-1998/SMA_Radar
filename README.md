# SMA Radar 📡

A production-ready **Spring Boot 3.x** application that scans the **Top 50 cryptocurrencies by trading volume** and identifies coins trading below their Simple Moving Average (SMA-20).

---

## ✨ Features

| Feature | Details |
|---|---|
| **Top 50 Coins** | Fetched from Binance by 24h USDT volume |
| **SMA Timeframes** | 4 Hour · Daily · Weekly · Monthly (SMA-20) |
| **API Failover** | Binance primary → CoinGecko automatic fallback |
| **Caching** | Caffeine in-memory cache (2–15 min TTL) |
| **Retry Logic** | Spring Retry with backoff (3 attempts) |
| **Scheduler** | Auto-refresh every 15 minutes |
| **Global Exception Handling** | Centralized JSON error responses |
| **UI** | Dark terminal-style dashboard (Bootstrap 5) |
| **Search** | Debounced search by symbol or name |
| **Sorting** | Click any column header |
| **Responsive** | Mobile-friendly layout |

---

## 🗂️ Project Structure

```
sma-radar/
├── pom.xml
├── src/main/
│   ├── java/com/smaradar/
│   │   ├── SmaRadarApplication.java
│   │   ├── config/
│   │   │   ├── AppConfig.java          ← RestTemplate beans
│   │   │   ├── ApiProperties.java      ← API URL config bindings
│   │   │   └── CacheConfig.java        ← Caffeine cache setup
│   │   ├── controller/
│   │   │   ├── MainController.java     ← Thymeleaf page
│   │   │   └── CryptoApiController.java← REST endpoints
│   │   ├── dto/
│   │   │   ├── CoinDataDto.java
│   │   │   ├── ScanFilterRequest.java
│   │   │   └── ApiResponseDto.java
│   │   ├── entity/
│   │   │   ├── CoinData.java           ← Main coin table
│   │   │   └── ApiCallLog.java         ← API audit log
│   │   ├── exception/
│   │   │   ├── ApiException.java
│   │   │   ├── DataNotFoundException.java
│   │   │   └── GlobalExceptionHandler.java
│   │   ├── repository/
│   │   │   ├── CoinDataRepository.java
│   │   │   └── ApiCallLogRepository.java
│   │   ├── scheduler/
│   │   │   └── CryptoDataScheduler.java← Auto-refresh
│   │   └── service/
│   │       ├── BinanceApiService.java  ← Primary API
│   │       ├── CoinGeckoApiService.java← Fallback API
│   │       ├── SmaCalculatorService.java
│   │       ├── CryptoScannerService.java← Orchestration
│   │       └── ApiLogService.java      ← Async logging
│   └── resources/
│       ├── application.properties
│       ├── schema.sql
│       ├── static/css/styles.css
│       ├── static/js/app.js
│       └── templates/index.html
```

---

## ⚙️ Prerequisites

- Java 17
- Eclipse IDE with Maven support (m2e plugin — included by default in Eclipse IDE for Java Developers)
- MySQL 8.x

---

## 🚀 Import into Eclipse & Run

### Step 1 — Create the MySQL Database

Open MySQL Workbench or any MySQL client and run:

```sql
CREATE DATABASE sma_radar;
```

Or run the full schema file:

```
File → Open SQL Script → src/main/resources/schema.sql → Execute
```

### Step 2 — Set your DB password

Open `src/main/resources/application.properties` and update:

```properties
spring.datasource.password=YOUR_MYSQL_PASSWORD
```

### Step 3 — Import project into Eclipse

1. Open Eclipse
2. Go to **File → Import**
3. Select **Maven → Existing Maven Projects** → click **Next**
4. Click **Browse** and select the `sma-radar` folder
5. Make sure `pom.xml` is checked → click **Finish**
6. Eclipse will automatically download all dependencies (watch the bottom status bar)

### Step 4 — Enable Annotation Processing (Lombok)

Lombok requires one-time setup in Eclipse:

1. Download `lombok.jar` from https://projectlombok.org/download
2. Double-click the downloaded `lombok.jar`
3. It will detect Eclipse — click **Install / Update**
4. Restart Eclipse

### Step 5 — Run the Application

1. In **Package Explorer**, expand `src/main/java → com.smaradar`
2. Right-click `SmaRadarApplication.java`
3. Select **Run As → Spring Boot App**

### Step 6 — Open in Browser

```
http://localhost:8080
```

---

## 🌐 REST API Endpoints

| Method | URL | Description |
|---|---|---|
| `GET` | `/` | Main dashboard (Thymeleaf) |
| `GET` | `/api/v1/coins` | Filtered coins as JSON |
| `GET` | `/api/v1/coins/all` | All top 50 coins as JSON |
| `POST` | `/api/v1/refresh` | Trigger manual data refresh |
| `GET` | `/api/v1/status` | App + data source status |
| `GET` | `/actuator/health` | Spring Boot health check |

---

## 📊 SMA Calculation

- **Period**: SMA-20 (last 20 candles) for all timeframes
- **4H SMA** → Binance `4h` klines
- **Daily SMA** → Binance `1d` klines
- **Weekly SMA** → Binance `1w` klines
- **Monthly SMA** → Binance `1M` klines
- **% Below SMA** = `(SMA − Price) / SMA × 100`
  - Positive = coin is **below** SMA (signal)
  - Negative = coin is **above** SMA

---

## 🔄 Failover Logic

```
Every 15 minutes (or on manual refresh):
  1. Ping Binance → OK?  → Use Binance for all data
                  FAIL? → Use CoinGecko as fallback
                           FAIL? → Serve existing DB data, log error
```

---

## ⌨️ UI Keyboard Shortcuts

| Key | Action |
|---|---|
| `R` | Trigger manual refresh |
| `/` | Focus the search box |

---

## 📝 Key Config Options (`application.properties`)

```properties
# Change refresh interval (default every 15 min)
app.scheduler.refresh-cron=0 */15 * * * *

# Change server port
server.port=8080

# Show SQL in console (for debugging)
spring.jpa.show-sql=true
```
