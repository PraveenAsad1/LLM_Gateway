package com.praveen.llm_gateway.api;

import com.praveen.llm_gateway.model.RequestLog;
import com.praveen.llm_gateway.repository.RequestLogRepository;
import com.praveen.llm_gateway.security.AuthenticatedUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/usage")
public class UsageController {

    private final RequestLogRepository repository;

    public UsageController(RequestLogRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/logs")
    @PreAuthorize("isAuthenticated()")
    public List<RequestLogDto> getRecentLogs(
            @RequestParam(defaultValue = "25") int limit,
            @AuthenticationPrincipal AuthenticatedUser user) {
        int clamped = Math.max(1, Math.min(100, limit));
        Pageable pageable = PageRequest.of(0, clamped);
        List<RequestLog> logs;

        if ("ADMIN".equals(user.role())) {
            logs = repository.findAllByOrderByCreatedAtDesc(pageable);
        } else if ("DEPT_LEAD".equals(user.role()) && user.department() != null) {
            logs = repository.findByDepartmentOrderByCreatedAtDesc(user.department(), pageable);
        } else {
            logs = repository.findByApiKeyOrderByCreatedAtDesc(user.apiKey(), pageable);
        }

        return logs.stream()
                .map(log -> new RequestLogDto(
                        log.getId(),
                        log.getCreatedAt(),
                        log.getDepartment(),
                        log.getTeam(),
                        log.getProviderUsed(),
                        log.getInputTokens(),
                        log.getOutputTokens(),
                        log.getCostUsd(),
                        log.getTotalLatencyMs(),
                        log.isWasFailover()
                ))
                .toList();
    }

    @GetMapping("/{apiKey}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('DEVELOPER') and principal.apiKey() == #apiKey)")
    public UsageSummary getUsageByApiKey(@PathVariable String apiKey) {
        RequestLogRepository.UsageAggregate agg = repository.aggregateByApiKey(apiKey);
        if (agg == null) {
            return new UsageSummary(0, 0, 0, 0.0, false);
        }
        return new UsageSummary(
                agg.getTotalRequests(),
                agg.getTotalInputTokens(),
                agg.getTotalOutputTokens(),
                agg.getTotalCostUsd(),
                agg.getFailoverCount() > 0
        );
    }

    @GetMapping("/summary")
    @PreAuthorize("hasRole('ADMIN')")
    public GlobalUsageSummary getGlobalSummary() {
        List<RequestLogRepository.ProviderAggregate> rows = repository.aggregateByProvider();

        long totalRequests = 0;
        long totalInputTokens = 0;
        long totalOutputTokens = 0;
        double totalCostUsd = 0.0;
        Map<String, ProviderStats> providerBreakdown = new LinkedHashMap<>();

        for (RequestLogRepository.ProviderAggregate row : rows) {
            totalRequests += row.getCount();
            totalInputTokens += row.getInputTokens();
            totalOutputTokens += row.getOutputTokens();
            totalCostUsd += row.getCostUsd();
            providerBreakdown.put(row.getProviderUsed(), new ProviderStats(row.getCount(), row.getCostUsd()));
        }

        return new GlobalUsageSummary(totalRequests, totalInputTokens, totalOutputTokens, totalCostUsd, providerBreakdown);
    }

    public record UsageSummary(long totalRequests, long totalInputTokens, long totalOutputTokens, double totalCostUsd, boolean hasFailover) {}
    public record ProviderStats(long count, double costUsd) {}
    public record GlobalUsageSummary(long totalRequests, long totalInputTokens, long totalOutputTokens, double totalCostUsd, Map<String, ProviderStats> providerBreakdown) {}
    public record RequestLogDto(UUID id, Instant createdAt, String department, String team, String providerUsed,
                                int inputTokens, int outputTokens, double costUsd, long totalLatencyMs, boolean wasFailover) {}
}
