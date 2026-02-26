package com.taamsha.dto.request;

import com.taamsha.model.enums.UserRole;
import jakarta.validation.constraints.*;

/**
 * DTOs for authentication endpoints.
 * Using Java records for concise, immutable data carriers.
 */
public final class AuthRequest {

    private AuthRequest() {}

    // ── POST /api/auth/register ───────────────────────────────
    public record Register(

            @NotBlank(message = "Username is required")
            @Size(min = 3, max = 50, message = "Username must be 3–50 characters")
            @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "Username may only contain letters, numbers, underscores")
            String username,

            @NotBlank(message = "Email is required")
            @Email(message = "Invalid email format")
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 72, message = "Password must be 8–72 characters")
            @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$",
                message = "Password must contain uppercase, lowercase, digit and special character"
            )
            String password,

            @NotBlank(message = "Full name is required")
            @Size(max = 150)
            String fullName,

            @Pattern(regexp = "^[+]?[0-9]{10,15}$", message = "Invalid mobile number")
            String mobileNumber,

            @NotNull(message = "Role is required")
            UserRole role
    ) {}

    // ── POST /api/auth/login ──────────────────────────────────
    public record Login(

            @NotBlank(message = "Email or username is required")
            String identifier,   // accepts email OR username

            @NotBlank(message = "Password is required")
            String password
    ) {}

    // ── POST /api/auth/refresh ────────────────────────────────
    public record RefreshToken(

            @NotBlank(message = "Refresh token is required")
            String refreshToken
    ) {}

    // ── POST /api/auth/verify-email ───────────────────────────
    public record VerifyEmail(

            @NotBlank(message = "Token is required")
            String token
    ) {}

    // ── POST /api/auth/reset-password-request ─────────────────
    public record PasswordResetRequest(

            @NotBlank @Email
            String email
    ) {}

    // ── POST /api/auth/reset-password ─────────────────────────
    public record PasswordReset(

            @NotBlank String token,

            @NotBlank
            @Size(min = 8, max = 72)
            @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$",
                message = "Password must contain uppercase, lowercase, digit and special character"
            )
            String newPassword
    ) {}
}
