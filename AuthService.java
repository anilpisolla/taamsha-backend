package com.taamsha.service;

import com.taamsha.dto.request.AuthRequest;
import com.taamsha.dto.response.AuthResponse;
import com.taamsha.exception.BusinessRuleException;
import com.taamsha.exception.DuplicateResourceException;
import com.taamsha.exception.ResourceNotFoundException;
import com.taamsha.model.User;
import com.taamsha.model.enums.AccountStatus;
import com.taamsha.repository.UserRepository;
import com.taamsha.security.JwtTokenProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@Transactional
public class AuthService {

    private final UserRepository   userRepository;
    private final PasswordEncoder  passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider) {
        this.userRepository  = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    // ── Register ──────────────────────────────────────────────
    public AuthResponse.UserProfile register(AuthRequest.Register req) {
        if (userRepository.existsByEmail(req.email())) {
            throw new DuplicateResourceException("User", "email", req.email());
        }
        if (userRepository.existsByUsername(req.username())) {
            throw new DuplicateResourceException("User", "username", req.username());
        }

        User user = User.register(
                req.username(),
                req.email(),
                passwordEncoder.encode(req.password()),
                req.fullName(),
                req.role()
        );
        user.setMobileNumber(req.mobileNumber());

        // Generate email verification token
        user.setVerificationToken(UUID.randomUUID().toString());
        user.setTokenExpiry(OffsetDateTime.now().plusHours(24));

        User saved = userRepository.save(user);

        // TODO: dispatch email verification event here
        // eventPublisher.publishEvent(new UserRegisteredEvent(saved));

        return toProfile(saved);
    }

    // ── Login ─────────────────────────────────────────────────
    @Transactional
    public AuthResponse.TokenPair login(AuthRequest.Login req) {
        // Accept email OR username as identifier
        User user = req.identifier().contains("@")
                ? userRepository.findByEmail(req.identifier())
                        .orElseThrow(() -> new BadCredentialsException("Invalid credentials"))
                : userRepository.findByUsername(req.identifier())
                        .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        if (!user.isAccountNonLocked()) {
            throw new LockedException("Account is temporarily locked");
        }

        if (user.getStatus() == AccountStatus.SUSPENDED) {
            throw new BusinessRuleException("Account has been suspended. Please contact support.");
        }

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            userRepository.incrementFailedAttempts(user.getId());
            throw new BadCredentialsException("Invalid credentials");
        }

        if (!user.isEmailVerified()) {
            throw new BusinessRuleException("Please verify your email address before logging in.");
        }

        userRepository.updateLastLogin(user.getId(), OffsetDateTime.now());

        return buildTokenPair(user);
    }

    // ── Refresh token ─────────────────────────────────────────
    @Transactional(readOnly = true)
    public AuthResponse.TokenPair refresh(AuthRequest.RefreshToken req) {
        String token = req.refreshToken();

        if (!jwtTokenProvider.isValid(token) || !jwtTokenProvider.isRefreshToken(token)) {
            throw new BusinessRuleException("Invalid or expired refresh token");
        }

        UUID userId = jwtTokenProvider.extractUserId(token);
        User user   = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessRuleException("Account is not active");
        }

        return buildTokenPair(user);
    }

    // ── Email verification ────────────────────────────────────
    @Transactional
    public void verifyEmail(AuthRequest.VerifyEmail req) {
        User user = userRepository.findByVerificationToken(req.token())
                .orElseThrow(() -> new BusinessRuleException("Invalid verification token"));

        if (user.getTokenExpiry() == null || user.getTokenExpiry().isBefore(OffsetDateTime.now())) {
            throw new BusinessRuleException("Verification token has expired. Please request a new one.");
        }

        user.activate();
        userRepository.save(user);
    }

    // ── Helpers ───────────────────────────────────────────────
    private AuthResponse.TokenPair buildTokenPair(User user) {
        String access  = jwtTokenProvider.generateAccessToken(
                user.getId(), user.getEmail(), user.getRole().name());
        String refresh = jwtTokenProvider.generateRefreshToken(
                user.getId(), user.getEmail());

        return new AuthResponse.TokenPair(
                access, refresh,
                jwtTokenProvider.getAccessExpirationMs(),
                toProfile(user)
        );
    }

    private AuthResponse.UserProfile toProfile(User user) {
        return new AuthResponse.UserProfile(
                user.getId(), user.getUsername(), user.getEmail(),
                user.getFullName(), user.getRole(),
                user.getVillage(), user.getDistrict()
        );
    }
}
