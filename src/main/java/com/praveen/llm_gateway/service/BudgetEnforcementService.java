package com.praveen.llm_gateway.service;

import com.praveen.llm_gateway.model.Department;
import com.praveen.llm_gateway.model.Team;
import com.praveen.llm_gateway.model.User;
import com.praveen.llm_gateway.repository.RequestLogRepository;
import com.praveen.llm_gateway.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Optional;

@Service
public class BudgetEnforcementService {

    private final UserRepository userRepository;
    private final RequestLogRepository requestLogRepository;

    public BudgetEnforcementService(UserRepository userRepository, RequestLogRepository requestLogRepository) {
        this.userRepository = userRepository;
        this.requestLogRepository = requestLogRepository;
    }

    /**
     * Checks both the team and department monthly budgets (UTC calendar month)
     * for the given API key. Throws {@link BudgetExceededException} if either cap
     * has been reached. Unknown/unassigned API keys are allowed through.
     */
    public void checkBudget(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            return;
        }
        Optional<User> userOpt = userRepository.findByApiKey(apiKey);
        if (userOpt.isEmpty()) {
            return;
        }

        User user = userOpt.get();
        Instant monthStart = YearMonth.now(ZoneOffset.UTC)
                .atDay(1)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        Team team = user.getTeam();
        if (team != null && team.getMonthlyBudgetUsd() > 0) {
            double teamSpend = requestLogRepository.sumCostByTeamSince(team.getName(), monthStart);
            if (teamSpend >= team.getMonthlyBudgetUsd()) {
                throw new BudgetExceededException(String.format(
                        "Team '%s' monthly budget exceeded ($%.4f / $%.2f).",
                        team.getName(), teamSpend, team.getMonthlyBudgetUsd()
                ));
            }
        }

        Department department = user.getDepartment();
        if (department != null && department.getMonthlyBudgetUsd() > 0) {
            double deptSpend = requestLogRepository.sumCostByDepartmentSince(department.getName(), monthStart);
            if (deptSpend >= department.getMonthlyBudgetUsd()) {
                throw new BudgetExceededException(String.format(
                        "Department '%s' monthly budget exceeded ($%.4f / $%.2f).",
                        department.getName(), deptSpend, department.getMonthlyBudgetUsd()
                ));
            }
        }
    }
}
