package com.praveen.llm_gateway.config;

import com.praveen.llm_gateway.model.Department;
import com.praveen.llm_gateway.model.Role;
import com.praveen.llm_gateway.model.Team;
import com.praveen.llm_gateway.model.User;
import com.praveen.llm_gateway.repository.DepartmentRepository;
import com.praveen.llm_gateway.repository.TeamRepository;
import com.praveen.llm_gateway.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

// Demo-only seeding for a portfolio project with no public registration flow.
// A real system would have a proper signup/invite process, not hardcoded demo accounts.
@Component
public class DataSeeder implements CommandLineRunner {

    private record TeamSeed(String name, String displayName, double monthlyBudgetUsd) {}
    private record DeptSeed(String name, String displayName, double monthlyBudgetUsd, List<TeamSeed> teams) {}

    private static final List<DeptSeed> ORG_SEED = List.of(
            new DeptSeed("development", "Development", 500.0, List.of(
                    new TeamSeed("backend-platform", "Backend & Platform", 300.0),
                    new TeamSeed("qa-testing", "QA & Testing", 200.0)
            )),
            new DeptSeed("marketing", "Marketing", 300.0, List.of(
                    new TeamSeed("content-copy", "Content & Copy", 150.0),
                    new TeamSeed("growth-campaigns", "Growth & Campaigns", 150.0)
            )),
            new DeptSeed("hr", "Human Resources", 150.0, List.of(
                    new TeamSeed("recruiting", "Recruiting", 90.0),
                    new TeamSeed("people-ops", "People Ops", 60.0)
            )),
            new DeptSeed("others", "Others", 100.0, List.of(
                    new TeamSeed("finance-legal", "Finance & Legal", 50.0),
                    new TeamSeed("general-ops", "General Ops", 50.0)
            ))
    );

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final TeamRepository teamRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository,
                      DepartmentRepository departmentRepository,
                      TeamRepository teamRepository,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.teamRepository = teamRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        upsertUser("admin", "admin123", Role.ADMIN, null, null);

        for (DeptSeed deptSeed : ORG_SEED) {
            Department dept = departmentRepository.findByName(deptSeed.name())
                    .orElseGet(() -> departmentRepository.save(
                            new Department(deptSeed.name(), deptSeed.displayName(), deptSeed.monthlyBudgetUsd())
                    ));

            upsertUser(deptSeed.name() + "-lead", deptSeed.name() + "123", Role.DEPT_LEAD, dept, null);

            for (TeamSeed teamSeed : deptSeed.teams()) {
                Team team = teamRepository.findByName(teamSeed.name())
                        .orElseGet(() -> teamRepository.save(
                                new Team(teamSeed.name(), teamSeed.displayName(), dept, teamSeed.monthlyBudgetUsd())
                        ));

                upsertUser(teamSeed.name(), teamSeed.name() + "123", Role.DEVELOPER, dept, team);
            }
        }

        // Preserve legacy demo accounts mapped to the new org structure
        Department devDept = departmentRepository.findByName("development").orElse(null);
        Team backendTeam = teamRepository.findByName("backend-platform").orElse(null);
        Team qaTeam = teamRepository.findByName("qa-testing").orElse(null);
        Department mktDept = departmentRepository.findByName("marketing").orElse(null);
        Team contentTeam = teamRepository.findByName("content-copy").orElse(null);
        Department otherDept = departmentRepository.findByName("others").orElse(null);
        Team generalTeam = teamRepository.findByName("general-ops").orElse(null);

        upsertUser("developer", "developer123", Role.DEVELOPER, devDept, backendTeam);
        upsertUser("testing", "testing123", Role.DEVELOPER, devDept, qaTeam);
        upsertUser("marketing", "marketing123", Role.DEVELOPER, mktDept, contentTeam);
        upsertUser("other", "other123", Role.DEVELOPER, otherDept, generalTeam);
    }

    private void upsertUser(String username, String rawPassword, Role role, Department department, Team team) {
        userRepository.findByUsername(username).ifPresentOrElse(
                existing -> {
                    existing.setPasswordHash(passwordEncoder.encode(rawPassword));
                    if (existing.getDepartment() == null && department != null) {
                        existing.setDepartment(department);
                    }
                    if (existing.getTeam() == null && team != null) {
                        existing.setTeam(team);
                    }
                    userRepository.save(existing);
                },
                () -> {
                    String apiKey = username + "-key-" + UUID.randomUUID().toString().substring(0, 8);
                    userRepository.save(new User(username, passwordEncoder.encode(rawPassword), role, apiKey, department, team));
                    System.out.println("Seeded " + username + " (" + role + ") — password: " + rawPassword + " (DEV/DEMO ONLY) — apiKey: " + apiKey);
                }
        );
    }
}
