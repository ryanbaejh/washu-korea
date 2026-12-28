package com.washukorean.community.user;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "account_status", nullable = false)
    private String accountStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "affiliation")
    private Affiliation affiliation;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "washu_email_verified_at")
    private Instant washuEmailVerifiedAt;

    public enum Role { MEMBER, ADMIN, SUPER_ADMIN }

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @org.hibernate.annotations.ColumnDefault("'MEMBER'")
    private Role role = Role.MEMBER;

    public Role getRole() { return role; }

    protected User() {
    }

    public User(String email, String passwordHash, Affiliation affiliation) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.affiliation = affiliation;
        this.accountStatus = "ACTIVE";
        this.createdAt = Instant.now();
    }

    Long getId() {
        return id;
    }

    static boolean hasWashuEmail(String normalizedEmail) {
        return normalizedEmail.endsWith("@wustl.edu");
    }

    boolean canVerifyWashuEmail() {
        return "ACTIVE".equals(accountStatus) && hasWashuEmail(email)
                && affiliation != null && affiliation != Affiliation.COMMUNITY_MEMBER;
    }

    boolean isWashuEmailVerified() {
        return washuEmailVerifiedAt != null;
    }

    void markWashuEmailVerified(Instant verifiedAt) {
        washuEmailVerifiedAt = verifiedAt;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getAccountStatus() {
        return accountStatus;
    }
}