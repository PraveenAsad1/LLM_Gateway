package com.praveen.llm_gateway.model;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "teams")
public class Team {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(unique = true, nullable = false)
    private String name;

    @Column(nullable = false)
    private String displayName;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(nullable = false)
    private double monthlyBudgetUsd;

    public Team() {}

    public Team(String name, String displayName, Department department, double monthlyBudgetUsd) {
        this.name = name;
        this.displayName = displayName;
        this.department = department;
        this.monthlyBudgetUsd = monthlyBudgetUsd;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getDisplayName() { return displayName; }
    public Department getDepartment() { return department; }
    public double getMonthlyBudgetUsd() { return monthlyBudgetUsd; }

    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public void setDepartment(Department department) { this.department = department; }
    public void setMonthlyBudgetUsd(double monthlyBudgetUsd) { this.monthlyBudgetUsd = monthlyBudgetUsd; }
}
