package com.praveen.llm_gateway.service;

import java.util.Map;

/**
 * Per-provider/model token pricing in USD per 1,000,000 tokens.
 */
public final class ModelPricing {

    public record Rate(double inputPerMillionUsd, double outputPerMillionUsd) {
        public double costFor(int inputTokens, int outputTokens) {
            return (inputTokens / 1_000_000.0) * inputPerMillionUsd
                    + (outputTokens / 1_000_000.0) * outputPerMillionUsd;
        }
    }

    // Approximate public API rates (USD per 1M tokens)
    private static final Map<String, Rate> MODEL_RATES = Map.of(
            "openai/gpt-4o-mini", new Rate(0.15, 0.60),
            "openai/gpt-4o", new Rate(2.50, 10.00),
            "anthropic/claude-3-haiku-20240307", new Rate(0.25, 1.25),
            "anthropic/claude-3-5-sonnet-20241022", new Rate(3.00, 15.00),
            "groq/qwen/qwen3.8-27b", new Rate(0.20, 0.60)
    );

    // Provider-level fallbacks when a specific model isn't listed
    private static final Map<String, Rate> PROVIDER_DEFAULTS = Map.of(
            "openai/", new Rate(0.15, 0.60),
            "anthropic/", new Rate(0.25, 1.25),
            "groq/", new Rate(0.20, 0.60)
    );

    private static final Rate FALLBACK_RATE = new Rate(0.0, 0.0);

    private ModelPricing() {
    }

    public static Rate rateFor(String providerUsed) {
        if (providerUsed == null || providerUsed.isBlank()) {
            return FALLBACK_RATE;
        }
        String normalized = providerUsed.toLowerCase();
        Rate exact = MODEL_RATES.get(normalized);
        if (exact != null) {
            return exact;
        }
        for (Map.Entry<String, Rate> entry : PROVIDER_DEFAULTS.entrySet()) {
            if (normalized.startsWith(entry.getKey())) {
                return entry.getValue();
            }
        }
        return FALLBACK_RATE;
    }

    public static double calculateCost(String providerUsed, int inputTokens, int outputTokens) {
        int safeInput = Math.max(0, inputTokens);
        int safeOutput = Math.max(0, outputTokens);
        return rateFor(providerUsed).costFor(safeInput, safeOutput);
    }
}
