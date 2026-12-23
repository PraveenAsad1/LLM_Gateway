package com.praveen.llm_gateway.api;

import com.praveen.llm_gateway.security.AuthenticatedUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class OrgUsageControllerSecurityTest {

    @Autowired
    private OrgUsageController controller;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void setSecurityContext(String username, String role, String apiKey, String department, String team) {
        AuthenticatedUser user = new AuthenticatedUser(username, role, apiKey, department, team);
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    void adminSeesAllFourDepartmentsWithTwoTeamsEach() {
        setSecurityContext("admin", "ADMIN", "admin-key", null, null);
        List<OrgUsageController.DepartmentUsage> depts = controller.getAllDepartments();
        assertEquals(4, depts.size());
        for (OrgUsageController.DepartmentUsage dept : depts) {
            assertEquals(2, dept.teams().size());
        }
    }

    @Test
    void deptLeadCanAccessOwnDepartment() {
        setSecurityContext("marketing-lead", "DEPT_LEAD", "mkt-lead-key", "marketing", null);
        OrgUsageController.DepartmentUsage dept = controller.getDepartment("marketing");
        assertEquals("marketing", dept.name());
        assertEquals(2, dept.teams().size());
    }

    @Test
    void deptLeadCannotAccessOtherDepartment() {
        setSecurityContext("marketing-lead", "DEPT_LEAD", "mkt-lead-key", "marketing", null);
        assertThrows(AccessDeniedException.class, () -> controller.getDepartment("hr"));
    }

    @Test
    void developerCannotAccessOrgEndpoints() {
        setSecurityContext("backend-platform", "DEVELOPER", "be-key", "development", "backend-platform");
        assertThrows(AccessDeniedException.class, () -> controller.getAllDepartments());
        assertThrows(AccessDeniedException.class, () -> controller.getDepartment("development"));
        assertThrows(AccessDeniedException.class, () -> controller.exportCsv(
                new AuthenticatedUser("backend-platform", "DEVELOPER", "be-key", "development", "backend-platform")));
        assertThrows(AccessDeniedException.class, () -> controller.updateDepartmentBudget(
                "development", new OrgUsageController.BudgetUpdateRequest(999.0)));
    }

    @Test
    void adminCanExportCsvAndUpdateBudgets() {
        AuthenticatedUser admin = new AuthenticatedUser("admin", "ADMIN", "admin-key", null, null);
        setSecurityContext("admin", "ADMIN", "admin-key", null, null);

        var csvResponse = controller.exportCsv(admin);
        assertEquals(200, csvResponse.getStatusCode().value());
        assertTrue(csvResponse.getBody().startsWith("department,team,requests,"));
        assertTrue(csvResponse.getBody().contains("marketing,content-copy"));

        var updatedDept = controller.updateDepartmentBudget("others", new OrgUsageController.BudgetUpdateRequest(225.0));
        assertEquals(225.0, updatedDept.monthlyBudgetUsd(), 0.001);

        var updatedTeam = controller.updateTeamBudget("general-ops", new OrgUsageController.BudgetUpdateRequest(125.0));
        assertEquals(125.0, updatedTeam.monthlyBudgetUsd(), 0.001);
    }

    @Test
    void deptLeadCanExportOwnDepartmentCsvOnly() {
        AuthenticatedUser lead = new AuthenticatedUser("marketing-lead", "DEPT_LEAD", "mkt-lead-key", "marketing", null);
        setSecurityContext("marketing-lead", "DEPT_LEAD", "mkt-lead-key", "marketing", null);

        var csvResponse = controller.exportCsv(lead);
        assertEquals(200, csvResponse.getStatusCode().value());
        assertTrue(csvResponse.getBody().contains("marketing,content-copy"));
        assertTrue(!csvResponse.getBody().contains("hr,recruiting"));

        assertThrows(AccessDeniedException.class, () -> controller.updateTeamBudget(
                "content-copy", new OrgUsageController.BudgetUpdateRequest(999.0)));
    }
}
