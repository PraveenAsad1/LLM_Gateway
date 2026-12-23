package com.praveen.llm_gateway.api;

import com.praveen.llm_gateway.repository.RequestLogRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UsageControllerTest {

    @Test
    void testGetUsageByApiKey() {
        RequestLogRepository repo = mock(RequestLogRepository.class);
        UsageController controller = new UsageController(repo);

        when(repo.aggregateByApiKey("empty-key")).thenReturn(null);

        UsageController.UsageSummary emptySummary = controller.getUsageByApiKey("empty-key");
        assertEquals(0, emptySummary.totalRequests());
        assertEquals(0, emptySummary.totalInputTokens());
        assertEquals(0, emptySummary.totalOutputTokens());
        assertEquals(0.0, emptySummary.totalCostUsd(), 0.0001);
        assertFalse(emptySummary.hasFailover());

        RequestLogRepository.UsageAggregate agg = new RequestLogRepository.UsageAggregate() {
            @Override public long getTotalRequests() { return 2; }
            @Override public long getTotalInputTokens() { return 15; }
            @Override public long getTotalOutputTokens() { return 25; }
            @Override public double getTotalCostUsd() { return 0.06; }
            @Override public long getFailoverCount() { return 1; }
        };
        when(repo.aggregateByApiKey("key-1")).thenReturn(agg);

        UsageController.UsageSummary summary = controller.getUsageByApiKey("key-1");
        assertEquals(2, summary.totalRequests());
        assertEquals(15, summary.totalInputTokens());
        assertEquals(25, summary.totalOutputTokens());
        assertEquals(0.06, summary.totalCostUsd(), 0.0001);
        assertTrue(summary.hasFailover());
    }

    @Test
    void testGetGlobalSummary() {
        RequestLogRepository repo = mock(RequestLogRepository.class);
        UsageController controller = new UsageController(repo);

        RequestLogRepository.ProviderAggregate openai = new RequestLogRepository.ProviderAggregate() {
            @Override public String getProviderUsed() { return "openai"; }
            @Override public long getCount() { return 1; }
            @Override public long getInputTokens() { return 10; }
            @Override public long getOutputTokens() { return 20; }
            @Override public double getCostUsd() { return 0.05; }
        };
        RequestLogRepository.ProviderAggregate anthropic = new RequestLogRepository.ProviderAggregate() {
            @Override public String getProviderUsed() { return "anthropic"; }
            @Override public long getCount() { return 1; }
            @Override public long getInputTokens() { return 5; }
            @Override public long getOutputTokens() { return 5; }
            @Override public double getCostUsd() { return 0.01; }
        };

        when(repo.aggregateByProvider()).thenReturn(List.of(openai, anthropic));

        UsageController.GlobalUsageSummary summary = controller.getGlobalSummary();
        assertEquals(2, summary.totalRequests());
        assertEquals(15, summary.totalInputTokens());
        assertEquals(25, summary.totalOutputTokens());
        assertEquals(0.06, summary.totalCostUsd(), 0.0001);
        assertNotNull(summary.providerBreakdown());
        assertEquals(2, summary.providerBreakdown().size());
        assertEquals(1, summary.providerBreakdown().get("openai").count());
        assertEquals(0.05, summary.providerBreakdown().get("openai").costUsd(), 0.0001);
    }
}
