package com.praveen.llm_gateway.api;

import com.praveen.llm_gateway.model.Department;
import com.praveen.llm_gateway.model.Team;
import com.praveen.llm_gateway.repository.DepartmentRepository;
import com.praveen.llm_gateway.repository.RequestLogRepository;
import com.praveen.llm_gateway.repository.TeamRepository;
import com.praveen.llm_gateway.security.AuthenticatedUser;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/usage/org")
public class OrgUsageController {

    private final DepartmentRepository departmentRepository;
    private final TeamRepository teamRepository;
    private final RequestLogRepository requestLogRepository;

    public OrgUsageController(DepartmentRepository departmentRepository,
                              TeamRepository teamRepository,
                              RequestLogRepository requestLogRepository) {
        this.departmentRepository = departmentRepository;
        this.teamRepository = teamRepository;
        this.requestLogRepository = requestLogRepository;
    }

    @GetMapping("/departments")
    @PreAuthorize("hasRole('ADMIN')")
    public List<DepartmentUsage> getAllDepartments() {
        List<Department> departments = departmentRepository.findAll();
        departments.sort(Comparator.comparing(Department::getName));
        List<Team> allTeams = teamRepository.findAll();
        allTeams.sort(Comparator.comparing(Team::getName));
        List<RequestLogRepository.OrgAggregate> rows = requestLogRepository.aggregateByDepartmentAndTeam();

        Map<String, RequestLogRepository.OrgAggregate> byDeptTeam = new HashMap<>();
        for (RequestLogRepository.OrgAggregate row : rows) {
            byDeptTeam.put(key(row.getDepartment(), row.getTeam()), row);
        }

        List<DepartmentUsage> result = new ArrayList<>();
        for (Department dept : departments) {
            List<TeamUsage> teamUsages = new ArrayList<>();
            long deptRequests = 0;
            long deptInput = 0;
            long deptOutput = 0;
            double deptCost = 0.0;

            for (Team team : allTeams) {
                if (!team.getDepartment().getId().equals(dept.getId())) {
                    continue;
                }
                RequestLogRepository.OrgAggregate agg = byDeptTeam.get(key(dept.getName(), team.getName()));
                long requests = agg != null ? agg.getCount() : 0;
                long input = agg != null ? agg.getInputTokens() : 0;
                long output = agg != null ? agg.getOutputTokens() : 0;
                double cost = agg != null ? agg.getCostUsd() : 0.0;

                teamUsages.add(new TeamUsage(team.getName(), team.getDisplayName(), team.getMonthlyBudgetUsd(), requests, input, output, cost));
                deptRequests += requests;
                deptInput += input;
                deptOutput += output;
                deptCost += cost;
            }

            result.add(new DepartmentUsage(dept.getName(), dept.getDisplayName(), dept.getMonthlyBudgetUsd(),
                    deptRequests, deptInput, deptOutput, deptCost, teamUsages));
        }

        return result;
    }

    @GetMapping("/departments/{departmentName}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('DEPT_LEAD') and principal.department() == #departmentName)")
    public DepartmentUsage getDepartment(@PathVariable String departmentName) {
        Department dept = departmentRepository.findByName(departmentName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found: " + departmentName));

        List<Team> teams = teamRepository.findByDepartment_Name(departmentName);
        teams.sort(Comparator.comparing(Team::getName));
        List<RequestLogRepository.OrgAggregate> rows = requestLogRepository.aggregateByDepartment(departmentName);

        Map<String, RequestLogRepository.OrgAggregate> byTeam = new HashMap<>();
        for (RequestLogRepository.OrgAggregate row : rows) {
            byTeam.put(row.getTeam(), row);
        }

        List<TeamUsage> teamUsages = new ArrayList<>();
        long deptRequests = 0;
        long deptInput = 0;
        long deptOutput = 0;
        double deptCost = 0.0;

        for (Team team : teams) {
            RequestLogRepository.OrgAggregate agg = byTeam.get(team.getName());
            long requests = agg != null ? agg.getCount() : 0;
            long input = agg != null ? agg.getInputTokens() : 0;
            long output = agg != null ? agg.getOutputTokens() : 0;
            double cost = agg != null ? agg.getCostUsd() : 0.0;

            teamUsages.add(new TeamUsage(team.getName(), team.getDisplayName(), team.getMonthlyBudgetUsd(), requests, input, output, cost));
            deptRequests += requests;
            deptInput += input;
            deptOutput += output;
            deptCost += cost;
        }

        return new DepartmentUsage(dept.getName(), dept.getDisplayName(), dept.getMonthlyBudgetUsd(),
                deptRequests, deptInput, deptOutput, deptCost, teamUsages);
    }

    @GetMapping("/export.csv")
    @PreAuthorize("hasRole('ADMIN') or hasRole('DEPT_LEAD')")
    public ResponseEntity<String> exportCsv(@AuthenticationPrincipal AuthenticatedUser user) {
        List<DepartmentUsage> depts;
        if ("ADMIN".equals(user.role())) {
            depts = getAllDepartments();
        } else if (user.department() != null) {
            depts = List.of(getDepartment(user.department()));
        } else {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No department assigned");
        }

        StringBuilder csv = new StringBuilder();
        csv.append("department,team,requests,input_tokens,output_tokens,cost_usd,team_monthly_budget_usd,department_monthly_budget_usd\n");
        for (DepartmentUsage dept : depts) {
            for (TeamUsage team : dept.teams()) {
                csv.append(escapeCsv(dept.name())).append(',')
                        .append(escapeCsv(team.name())).append(',')
                        .append(team.totalRequests()).append(',')
                        .append(team.totalInputTokens()).append(',')
                        .append(team.totalOutputTokens()).append(',')
                        .append(String.format(java.util.Locale.ROOT, "%.6f", team.totalCostUsd())).append(',')
                        .append(String.format(java.util.Locale.ROOT, "%.2f", team.monthlyBudgetUsd())).append(',')
                        .append(String.format(java.util.Locale.ROOT, "%.2f", dept.monthlyBudgetUsd()))
                        .append('\n');
            }
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"llm-gateway-usage.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv.toString());
    }

    @PatchMapping("/departments/{departmentName}/budget")
    @PreAuthorize("hasRole('ADMIN')")
    public BudgetUpdateResponse updateDepartmentBudget(@PathVariable String departmentName,
                                                       @RequestBody BudgetUpdateRequest request) {
        validateBudget(request);
        Department dept = departmentRepository.findByName(departmentName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found: " + departmentName));
        dept.setMonthlyBudgetUsd(request.monthlyBudgetUsd());
        departmentRepository.save(dept);
        return new BudgetUpdateResponse("department", dept.getName(), dept.getMonthlyBudgetUsd());
    }

    @PatchMapping("/teams/{teamName}/budget")
    @PreAuthorize("hasRole('ADMIN')")
    public BudgetUpdateResponse updateTeamBudget(@PathVariable String teamName,
                                                 @RequestBody BudgetUpdateRequest request) {
        validateBudget(request);
        Team team = teamRepository.findByName(teamName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Team not found: " + teamName));
        team.setMonthlyBudgetUsd(request.monthlyBudgetUsd());
        teamRepository.save(team);
        return new BudgetUpdateResponse("team", team.getName(), team.getMonthlyBudgetUsd());
    }

    private static void validateBudget(BudgetUpdateRequest request) {
        if (request == null || request.monthlyBudgetUsd() < 0 || Double.isNaN(request.monthlyBudgetUsd()) || Double.isInfinite(request.monthlyBudgetUsd())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "monthlyBudgetUsd must be a non-negative number");
        }
    }

    private static String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private static String key(String dept, String team) {
        return dept + "::" + team;
    }

    public record BudgetUpdateRequest(double monthlyBudgetUsd) {}
    public record BudgetUpdateResponse(String scope, String name, double monthlyBudgetUsd) {}

    public record TeamUsage(String name, String displayName, double monthlyBudgetUsd,
                            long totalRequests, long totalInputTokens, long totalOutputTokens, double totalCostUsd) {}

    public record DepartmentUsage(String name, String displayName, double monthlyBudgetUsd,
                                  long totalRequests, long totalInputTokens, long totalOutputTokens, double totalCostUsd,
                                  List<TeamUsage> teams) {}
}
