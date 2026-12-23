package com.praveen.llm_gateway.model;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue
    private UUID id;
    
    @Column(unique = true, nullable = false)
    private String username;
    
    @Column(nullable = false)
    private String passwordHash;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;
    
    @Column(unique = true, nullable = false)
    private String apiKey;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "team_id")
    private Team team;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "department_id")
    private Department department;

    public User() {}

    public User(String username, String passwordHash, Role role, String apiKey) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.apiKey = apiKey;
    }

    public User(String username, String passwordHash, Role role, String apiKey, Department department, Team team) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.apiKey = apiKey;
        this.department = department;
        this.team = team;
    }

    public UUID getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public Role getRole() { return role; }
    public String getApiKey() { return apiKey; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public Team getTeam() { return team; }
    public void setTeam(Team team) { this.team = team; }
}
