package com.praveen.llm_gateway.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Thrown when a team or department has exhausted its monthly USD budget.
 */
public class BudgetExceededException extends ResponseStatusException {
    public BudgetExceededException(String message) {
        super(HttpStatus.TOO_MANY_REQUESTS, message);
    }
}
