package com.taamsha.controller;

import com.taamsha.dto.request.AuthRequest;
import com.taamsha.dto.response.ApiResponse;
import com.taamsha.dto.response.AuthResponse;
import com.taamsha.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Authentication endpoints — all public (no JWT required).
 *
 * Base path : /api/auth
 *
 * POST /api/auth/register              → create account
 * POST /api/auth/login                 → get token pair
 * POST /api/auth/refresh               → rotate tokens
 * POST /api/auth/verify-email          → confirm email address
 * POST /api/auth/reset-password-request → send reset link
 * POST /api/auth/reset-password        → set new password
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    // ── POST /auth/register ───────────────────────────────────
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse.UserProfile>> register(
            @Valid @RequestBody AuthRequest.Register request) {

        AuthResponse.UserProfile profile = authService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok(
                        "Registration successful. Please verify your email to activate your account.",
                        profile));
    }

    // ── POST /auth/login ──────────────────────────────────────
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse.TokenPair>> login(
            @Valid @RequestBody AuthRequest.Login request) {

        AuthResponse.TokenPair tokens = authService.login(request);

        return ResponseEntity.ok(
                ApiResponse.ok("Login successful", tokens));
    }

    // ── POST /auth/refresh ────────────────────────────────────
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse.TokenPair>> refresh(
            @Valid @RequestBody AuthRequest.RefreshToken request) {

        AuthResponse.TokenPair tokens = authService.refresh(request);

        return ResponseEntity.ok(
                ApiResponse.ok("Tokens refreshed", tokens));
    }

    // ── POST /auth/verify-email ───────────────────────────────
    @PostMapping("/verify-email")
    public ResponseEntity<ApiResponse<Void>> verifyEmail(
            @Valid @RequestBody AuthRequest.VerifyEmail request) {

        authService.verifyEmail(request);

        return ResponseEntity.ok(
                ApiResponse.ok("Email verified successfully. You can now log in."));
    }

    // ── POST /auth/reset-password-request ─────────────────────
    @PostMapping("/reset-password-request")
    public ResponseEntity<ApiResponse<Void>> requestPasswordReset(
            @Valid @RequestBody AuthRequest.PasswordResetRequest request) {

        // Always return 200 regardless of email existence (security best practice)
        // authService.requestPasswordReset(request.email());
        // TODO: implement email service and dispatch reset link

        return ResponseEntity.ok(
                ApiResponse.ok("If that email exists, a reset link has been sent."));
    }

    // ── POST /auth/reset-password ─────────────────────────────
    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody AuthRequest.PasswordReset request) {

        // authService.resetPassword(request);
        // TODO: implement when email service is ready

        return ResponseEntity.ok(
                ApiResponse.ok("Password has been reset successfully."));
    }
}
