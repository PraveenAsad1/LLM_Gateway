package com.praveen.llm_gateway.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ModelPricingTest {

    @Test
    void calculatesExactKnownModelRate() {
        double cost = ModelPricing.calculateCost("openai/gpt-4o-mini", 1_000_000, 1_000_000);
        assertEquals(0.75, cost, 0.000001);
    }

    @Test
    void calculatesAnthropicAndGroqRates() {
        double anthropic = ModelPricing.calculateCost("anthropic/claude-3-haiku-20240307", 200_000, 100_000);
        assertEquals(0.175, anthropic, 0.000001);

        double groq = ModelPricing.calculateCost("groq/qwen/qwen3.8-27b", 500_000, 500_000);
        assertEquals(0.40, groq, 0.000001);
    }

    @Test
    void fallsBackToProviderDefaultForUnknownModel() {
        double cost = ModelPricing.calculateCost("openai/some-future-model", 1_000_000, 0);
        assertEquals(0.15, cost, 0.000001);
    }

    @Test
    void returnsZeroForMockOrUnknownProviderAndNegativeTokens() {
        assertEquals(0.0, ModelPricing.calculateCost("groq-mock", 100, 200), 0.000001);
        assertEquals(0.0, ModelPricing.calculateCost(null, 100, 200), 0.000001);
        assertEquals(0.0, ModelPricing.calculateCost("openai/gpt-4o-mini", -50, -10), 0.000001);
    }
}
