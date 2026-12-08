package com.pos.system.auth;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "users")
public class UserEntity {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name="first_name", nullable=false) private String firstName;
    @Column(name="last_name", nullable=false) private String lastName;
    @Column(nullable=false) private String email;
    @Column(name="normalized_email", nullable=false, unique=true) private String normalizedEmail;
    private String phone;
    @Column(name="password_hash", nullable=false) private String passwordHash;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private AccountStatus status;
    @Column(name="email_verified_at") private Instant emailVerifiedAt;
    @Column(name="last_login_at") private Instant lastLoginAt;
    @Column(name="password_changed_at", nullable=false) private Instant passwordChangedAt;
    @Column(name="failed_login_attempts", nullable=false) private int failedLoginAttempts;
    @Column(name="locked_until") private Instant lockedUntil;
    @Column(name="mfa_enabled", nullable=false) private boolean mfaEnabled;
    @Column(name="security_version", nullable=false) private long securityVersion;
    @Column(name="created_at", nullable=false, updatable=false) private Instant createdAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;
    @Version @Column(nullable=false) private long version;
    protected UserEntity() {}
    public UserEntity(String firstName, String lastName, String email, String normalizedEmail, String phone, String passwordHash) {
        this.firstName=firstName; this.lastName=lastName; this.email=email; this.normalizedEmail=normalizedEmail; this.phone=phone; this.passwordHash=passwordHash; this.status=AccountStatus.PENDING_VERIFICATION; this.passwordChangedAt=Instant.now(); this.createdAt=Instant.now(); this.updatedAt=Instant.now();
    }
    @PreUpdate void touch() { updatedAt=Instant.now(); }
    public UUID getId(){return id;} public String getFirstName(){return firstName;} public String getLastName(){return lastName;} public String getEmail(){return email;} public String getNormalizedEmail(){return normalizedEmail;} public String getPhone(){return phone;} public String getPasswordHash(){return passwordHash;} public AccountStatus getStatus(){return status;} public Instant getEmailVerifiedAt(){return emailVerifiedAt;} public Instant getLastLoginAt(){return lastLoginAt;} public int getFailedLoginAttempts(){return failedLoginAttempts;} public Instant getLockedUntil(){return lockedUntil;} public boolean isMfaEnabled(){return mfaEnabled;} public long getSecurityVersion(){return securityVersion;}
    public void markVerified(){emailVerifiedAt=Instant.now(); status=AccountStatus.ACTIVE;}
    public void loginSuccess(){failedLoginAttempts=0; lockedUntil=null; lastLoginAt=Instant.now();}
    public void loginFailure(int maxAttempts, Instant lockUntil){failedLoginAttempts++; if(failedLoginAttempts>=maxAttempts){status=AccountStatus.LOCKED; lockedUntil=lockUntil;}}
    public void restore(){if(status==AccountStatus.LOCKED || status==AccountStatus.SUSPENDED) status=AccountStatus.ACTIVE;}
    public void changePassword(String hash){passwordHash=hash; passwordChangedAt=Instant.now(); securityVersion++;}
    public void disable(){status=AccountStatus.DISABLED; securityVersion++;}
}
