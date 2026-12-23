package com.praveen.llm_gateway.security;

public record AuthenticatedUser(String username, String role, String apiKey, String department, String team) {
    public AuthenticatedUser(String username, String role, String apiKey) {
        this(username, role, apiKey, null, null);
    }
}
