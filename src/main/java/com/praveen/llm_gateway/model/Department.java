package com.praveen.llm_gateway.model;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "departments")
public class Department {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(unique = true, nullable = false)
    private String name;

    @Column(nullable = false)
    private String displayName;

    @Column(nullable = false)
    private double monthlyBudgetUsd;

    public Department() {}

    public Department(String name, String displayName, double monthlyBudgetUsd) {
        this.name = name;
        this.displayName = displayName;
        this.monthlyBudgetUsd = monthlyBudgetUsd;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getDisplayName() { return displayName; }
    public double getMonthlyBudgetUsd() { return monthlyBudgetUsd; }

    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public void setMonthlyBudgetUsd(double monthlyBudgetUsd) { this.monthlyBudgetUsd = monthlyBudgetUsd; }
}
