package com.smaradar.repository;

import com.smaradar.entity.CoinData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface CoinDataRepository extends JpaRepository<CoinData, Long> {

    Optional<CoinData> findBySymbol(String symbol);

    List<CoinData> findAllByIsActiveTrueOrderByRankByVolumeAsc();

    // Coins below 4H SMA
    @Query("SELECT c FROM CoinData c WHERE c.isActive = true AND c.pctBelowSma4h > 0 ORDER BY c.rankByVolume ASC")
    List<CoinData> findCoinsBelowSma4h();

    // Coins below Daily SMA
    @Query("SELECT c FROM CoinData c WHERE c.isActive = true AND c.pctBelowSmaDaily > 0 ORDER BY c.rankByVolume ASC")
    List<CoinData> findCoinsBelowSmaDaily();

    // Coins below Weekly SMA
    @Query("SELECT c FROM CoinData c WHERE c.isActive = true AND c.pctBelowSmaWeekly > 0 ORDER BY c.rankByVolume ASC")
    List<CoinData> findCoinsBelowSmaWeekly();

    // Coins below Monthly SMA
    @Query("SELECT c FROM CoinData c WHERE c.isActive = true AND c.pctBelowSmaMonthly > 0 ORDER BY c.rankByVolume ASC")
    List<CoinData> findCoinsBelowSmaMonthly();

    // Coins below ANY SMA
    @Query("SELECT c FROM CoinData c WHERE c.isActive = true AND " +
           "(c.pctBelowSma4h > 0 OR c.pctBelowSmaDaily > 0 OR c.pctBelowSmaWeekly > 0 OR c.pctBelowSmaMonthly > 0) " +
           "ORDER BY c.rankByVolume ASC")
    List<CoinData> findCoinsBelowAnySma();

    // Search by symbol or name
    @Query("SELECT c FROM CoinData c WHERE c.isActive = true AND " +
           "(UPPER(c.symbol) LIKE UPPER(CONCAT('%', :query, '%')) OR " +
           "UPPER(c.coinName) LIKE UPPER(CONCAT('%', :query, '%'))) " +
           "ORDER BY c.rankByVolume ASC")
    List<CoinData> searchCoins(@Param("query") String query);

    @Modifying
    @Transactional
    @Query("UPDATE CoinData c SET c.isActive = false WHERE c.symbol NOT IN :symbols")
    void deactivateCoinsNotIn(@Param("symbols") List<String> symbols);

    @Query("SELECT COUNT(c) FROM CoinData c WHERE c.isActive = true")
    long countActiveCoins();
}
