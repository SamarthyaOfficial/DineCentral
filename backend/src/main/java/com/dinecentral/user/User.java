package com.dinecentral.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Entity for `users`. Only the HASH of the password is stored.
 * @Enumerated(STRING) stores "CUSTOMER", not 0/1/2: reordering the enum later can't
 * silently change what existing rows mean.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    /** The branch an employee works at (null for customers and for managers who see every branch). */
    @Column(name = "branch_id")
    private Long branchId;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt; // filled by the DB default now()

    protected User() {
    }

    public User(String email, String passwordHash, String fullName, Role role) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
    }

    public User(String email, String passwordHash, String fullName, Role role, Long branchId) {
        this(email, passwordHash, fullName, role);
        this.branchId = branchId;
    }

    public Long getId() { return id; }
    public Long getBranchId() { return branchId; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getFullName() { return fullName; }
    public Role getRole() { return role; }
    public Instant getCreatedAt() { return createdAt; }
}
