package com.praveen.llm_gateway.service;

import com.praveen.llm_gateway.model.Department;
import com.praveen.llm_gateway.model.Role;
import com.praveen.llm_gateway.model.Team;
import com.praveen.llm_gateway.model.User;
import com.praveen.llm_gateway.repository.RequestLogRepository;
import com.praveen.llm_gateway.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BudgetEnforcementServiceTest {

    @Test
    void allowsUnknownApiKey() {
        UserRepository users = mock(UserRepository.class);
        RequestLogRepository logs = mock(RequestLogRepository.class);
        when(users.findByApiKey("unknown")).thenReturn(Optional.empty());

        BudgetEnforcementService service = new BudgetEnforcementService(users, logs);
        assertDoesNotThrow(() -> service.checkBudget("unknown"));
    }

    @Test
    void allowsRequestWithinTeamAndDepartmentBudgets() {
        UserRepository users = mock(UserRepository.class);
        RequestLogRepository logs = mock(RequestLogRepository.class);
        Department dept = new Department("marketing", "Marketing", 300.0);
        Team team = new Team("content-copy", "Content & Copy", dept, 150.0);
        User user = new User("content-copy", "hash", Role.DEVELOPER, "key-1", dept, team);

        when(users.findByApiKey("key-1")).thenReturn(Optional.of(user));
        when(logs.sumCostByTeamSince(eq("content-copy"), any(Instant.class))).thenReturn(120.0);
        when(logs.sumCostByDepartmentSince(eq("marketing"), any(Instant.class))).thenReturn(200.0);

        BudgetEnforcementService service = new BudgetEnforcementService(users, logs);
        assertDoesNotThrow(() -> service.checkBudget("key-1"));
    }

    @Test
    void blocksWhenTeamBudgetExceeded() {
        UserRepository users = mock(UserRepository.class);
        RequestLogRepository logs = mock(RequestLogRepository.class);
        Department dept = new Department("marketing", "Marketing", 300.0);
        Team team = new Team("content-copy", "Content & Copy", dept, 150.0);
        User user = new User("content-copy", "hash", Role.DEVELOPER, "key-1", dept, team);

        when(users.findByApiKey("key-1")).thenReturn(Optional.of(user));
        when(logs.sumCostByTeamSince(eq("content-copy"), any(Instant.class))).thenReturn(150.0);

        BudgetEnforcementService service = new BudgetEnforcementService(users, logs);
        assertThrows(BudgetExceededException.class, () -> service.checkBudget("key-1"));
    }

    @Test
    void blocksWhenDepartmentBudgetExceededEvenIfTeamHasHeadroom() {
        UserRepository users = mock(UserRepository.class);
        RequestLogRepository logs = mock(RequestLogRepository.class);
        Department dept = new Department("hr", "Human Resources", 150.0);
        Team team = new Team("people-ops", "People Ops", dept, 60.0);
        User user = new User("people-ops", "hash", Role.DEVELOPER, "key-2", dept, team);

        when(users.findByApiKey("key-2")).thenReturn(Optional.of(user));
        when(logs.sumCostByTeamSince(eq("people-ops"), any(Instant.class))).thenReturn(10.0);
        when(logs.sumCostByDepartmentSince(eq("hr"), any(Instant.class))).thenReturn(155.0);

        BudgetEnforcementService service = new BudgetEnforcementService(users, logs);
        assertThrows(BudgetExceededException.class, () -> service.checkBudget("key-2"));
    }
}
