package com.taamsha.model;

import com.taamsha.model.enums.AccountStatus;
import com.taamsha.model.enums.UserRole;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.hibernate.annotations.GenericGenerator;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * JPA Entity representing an authenticated Taamsha portal user.
 *
 * Immutable audit fields (createdAt) are set once at persist time.
 * updatedAt is managed by a database trigger to guarantee consistency
 * even for bulk updates that bypass the JPA layer.
 */
@Entity
@Table(
    name = "users",
    indexes = {
        @Index(name = "idx_users_role",       columnList = "role"),
        @Index(name = "idx_users_status",     columnList = "status"),
        @Index(name = "idx_users_email",      columnList = "email")
    }
)
public class User {

    // ── Identity ──────────────────────────────────────────────
    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    @Column(updatable = false, nullable = false, columnDefinition = "uuid")
    private UUID id;

    @NotBlank
    @Size(min = 3, max = 50)
    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @NotBlank
    @Email
    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @NotBlank
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    // ── Profile ───────────────────────────────────────────────
    @NotBlank
    @Size(max = 150)
    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Pattern(regexp = "^[+]?[0-9]{10,15}$", message = "Invalid mobile number")
    @Column(name = "mobile_number", length = 15)
    private String mobileNumber;

    @Column(length = 100)
    private String village = "Taamsha";

    @Column(length = 100)
    private String district = "Nirmal";

    @Column(length = 100)
    private String state = "Telangana";

    // ── Role & Status ─────────────────────────────────────────
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role = UserRole.FARMER;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AccountStatus status = AccountStatus.PENDING_VERIFICATION;

    // ── Security ──────────────────────────────────────────────
    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified = false;

    @Column(name = "verification_token", length = 255)
    private String verificationToken;

    @Column(name = "token_expiry")
    private OffsetDateTime tokenExpiry;

    @Column(name = "last_login")
    private OffsetDateTime lastLogin;

    @Min(0) @Max(10)
    @Column(name = "failed_attempts", nullable = false)
    private short failedAttempts = 0;

    @Column(name = "locked_until")
    private OffsetDateTime lockedUntil;

    // ── Audit ─────────────────────────────────────────────────
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    // ── Lifecycle ─────────────────────────────────────────────
    @PrePersist
    private void onPersist() {
        this.createdAt = OffsetDateTime.now();
        this.updatedAt = OffsetDateTime.now();
    }

    @PreUpdate
    private void onUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }

    // ── Constructors ──────────────────────────────────────────
    protected User() {} // JPA requires no-arg constructor

    /** Factory method for registering a new portal user. */
    public static User register(String username, String email,
                                String passwordHash, String fullName,
                                UserRole role) {
        User user = new User();
        user.username     = username;
        user.email        = email;
        user.passwordHash = passwordHash;
        user.fullName     = fullName;
        user.role         = role;
        return user;
    }

    // ── Business Methods ──────────────────────────────────────
    public boolean isAccountNonLocked() {
        return lockedUntil == null || lockedUntil.isBefore(OffsetDateTime.now());
    }

    public void recordSuccessfulLogin() {
        this.lastLogin      = OffsetDateTime.now();
        this.failedAttempts = 0;
        this.lockedUntil    = null;
    }

    public void recordFailedLogin() {
        this.failedAttempts++;
        if (this.failedAttempts >= 5) {
            this.lockedUntil = OffsetDateTime.now().plusMinutes(30);
        }
    }

    public void activate() {
        this.emailVerified      = true;
        this.status             = AccountStatus.ACTIVE;
        this.verificationToken  = null;
        this.tokenExpiry        = null;
    }

    // ── Getters & Setters ─────────────────────────────────────
    // (using explicit methods instead of Lombok for full IDE transparency)

    public UUID getId()                     { return id; }
    public String getUsername()             { return username; }
    public String getEmail()               { return email; }
    public String getPasswordHash()        { return passwordHash; }
    public void   setPasswordHash(String h){ this.passwordHash = h; }
    public String getFullName()            { return fullName; }
    public void   setFullName(String fn)   { this.fullName = fn; }
    public String getMobileNumber()        { return mobileNumber; }
    public void   setMobileNumber(String m){ this.mobileNumber = m; }
    public String getVillage()             { return village; }
    public String getDistrict()            { return district; }
    public String getState()               { return state; }
    public UserRole getRole()              { return role; }
    public void     setRole(UserRole r)    { this.role = r; }
    public AccountStatus getStatus()       { return status; }
    public void          setStatus(AccountStatus s) { this.status = s; }
    public boolean isEmailVerified()       { return emailVerified; }
    public String getVerificationToken()   { return verificationToken; }
    public void   setVerificationToken(String t) { this.verificationToken = t; }
    public OffsetDateTime getTokenExpiry() { return tokenExpiry; }
    public void   setTokenExpiry(OffsetDateTime t){ this.tokenExpiry = t; }
    public OffsetDateTime getLastLogin()   { return lastLogin; }
    public short  getFailedAttempts()      { return failedAttempts; }
    public OffsetDateTime getLockedUntil() { return lockedUntil; }
    public OffsetDateTime getCreatedAt()   { return createdAt; }
    public OffsetDateTime getUpdatedAt()   { return updatedAt; }
    public User   getCreatedBy()           { return createdBy; }
    public void   setCreatedBy(User u)     { this.createdBy = u; }
}
