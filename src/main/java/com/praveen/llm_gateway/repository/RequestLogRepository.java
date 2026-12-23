package com.praveen.llm_gateway.repository;

import com.praveen.llm_gateway.model.RequestLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RequestLogRepository extends JpaRepository<RequestLog, UUID> {
    List<RequestLog> findByApiKey(String apiKey);
    List<RequestLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
    List<RequestLog> findByDepartmentOrderByCreatedAtDesc(String department, Pageable pageable);
    List<RequestLog> findByApiKeyOrderByCreatedAtDesc(String apiKey, Pageable pageable);

    interface UsageAggregate {
        long getTotalRequests();
        long getTotalInputTokens();
        long getTotalOutputTokens();
        double getTotalCostUsd();
        long getFailoverCount();
    }

    interface ProviderAggregate {
        String getProviderUsed();
        long getCount();
        long getInputTokens();
        long getOutputTokens();
        double getCostUsd();
    }

    interface OrgAggregate {
        String getDepartment();
        String getTeam();
        long getCount();
        long getInputTokens();
        long getOutputTokens();
        double getCostUsd();
    }

    @Query("""
            SELECT COUNT(r) AS totalRequests,
                   COALESCE(SUM(r.inputTokens), 0) AS totalInputTokens,
                   COALESCE(SUM(r.outputTokens), 0) AS totalOutputTokens,
                   COALESCE(SUM(r.costUsd), 0.0) AS totalCostUsd,
                   COALESCE(SUM(CASE WHEN r.wasFailover = true THEN 1 ELSE 0 END), 0) AS failoverCount
            FROM RequestLog r
            WHERE r.apiKey = :apiKey
            """)
    UsageAggregate aggregateByApiKey(@Param("apiKey") String apiKey);

    @Query("""
            SELECT r.providerUsed AS providerUsed,
                   COUNT(r) AS count,
                   COALESCE(SUM(r.inputTokens), 0) AS inputTokens,
                   COALESCE(SUM(r.outputTokens), 0) AS outputTokens,
                   COALESCE(SUM(r.costUsd), 0.0) AS costUsd
            FROM RequestLog r
            GROUP BY r.providerUsed
            """)
    List<ProviderAggregate> aggregateByProvider();

    @Query("""
            SELECT COALESCE(r.department, 'unassigned') AS department,
                   COALESCE(r.team, 'unassigned') AS team,
                   COUNT(r) AS count,
                   COALESCE(SUM(r.inputTokens), 0) AS inputTokens,
                   COALESCE(SUM(r.outputTokens), 0) AS outputTokens,
                   COALESCE(SUM(r.costUsd), 0.0) AS costUsd
            FROM RequestLog r
            GROUP BY COALESCE(r.department, 'unassigned'), COALESCE(r.team, 'unassigned')
            """)
    List<OrgAggregate> aggregateByDepartmentAndTeam();

    @Query("""
            SELECT COALESCE(r.department, 'unassigned') AS department,
                   COALESCE(r.team, 'unassigned') AS team,
                   COUNT(r) AS count,
                   COALESCE(SUM(r.inputTokens), 0) AS inputTokens,
                   COALESCE(SUM(r.outputTokens), 0) AS outputTokens,
                   COALESCE(SUM(r.costUsd), 0.0) AS costUsd
            FROM RequestLog r
            WHERE r.department = :department
            GROUP BY COALESCE(r.department, 'unassigned'), COALESCE(r.team, 'unassigned')
            """)
    List<OrgAggregate> aggregateByDepartment(@Param("department") String department);

    @Query("""
            SELECT COALESCE(SUM(r.costUsd), 0.0)
            FROM RequestLog r
            WHERE r.team = :team AND r.createdAt >= :since
            """)
    double sumCostByTeamSince(@Param("team") String team, @Param("since") java.time.Instant since);

    @Query("""
            SELECT COALESCE(SUM(r.costUsd), 0.0)
            FROM RequestLog r
            WHERE r.department = :department AND r.createdAt >= :since
            """)
    double sumCostByDepartmentSince(@Param("department") String department, @Param("since") java.time.Instant since);
}
