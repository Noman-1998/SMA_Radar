package com.smaradar.repository;

import com.smaradar.entity.ApiCallLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ApiCallLogRepository extends JpaRepository<ApiCallLog, Long> {

    List<ApiCallLog> findTop10ByOrderByCalledAtDesc();

    @Query("SELECT COUNT(l) FROM ApiCallLog l WHERE l.apiProvider = :provider AND l.status = 'ERROR' AND l.calledAt > :since")
    long countRecentErrors(String provider, LocalDateTime since);

    @Query("SELECT l.apiProvider, COUNT(l) as calls, AVG(l.responseTimeMs) as avgMs FROM ApiCallLog l " +
           "WHERE l.calledAt > :since GROUP BY l.apiProvider")
    List<Object[]> getProviderStats(LocalDateTime since);
}
