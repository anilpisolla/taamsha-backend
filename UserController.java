package com.taamsha.controller;

import com.taamsha.dto.response.ApiResponse;
import com.taamsha.dto.response.AuthResponse;
import com.taamsha.exception.ResourceNotFoundException;
import com.taamsha.model.User;
import com.taamsha.model.enums.UserRole;
import com.taamsha.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * User profile and admin management endpoints.
 *
 * Base path : /api/users
 *
 * ─── Authenticated ────────────────────────────────────────────
 * GET  /users/me               → own profile
 *
 * ─── Admin only ───────────────────────────────────────────────
 * GET  /users                  → paginated user list
 * GET  /users/{id}             → single user
 * GET  /users/role/{role}      → users by role
 * GET  /users/stats            → count per role (dashboard widget)
 * PATCH /users/{id}/status     → activate / suspend
 */
@RestController
@RequestMapping("/users")
public class UserController {

    private final UserRepository userRepository;

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // ── GET /users/me ─────────────────────────────────────────
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<AuthResponse.UserProfile>> getMyProfile(
            Authentication authentication) {

        String email = (String) authentication.getPrincipal();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));

        return ResponseEntity.ok(ApiResponse.ok("Profile fetched", toProfile(user)));
    }

    // ── GET /users?page=0&size=20 ─────────────────────────────
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<AuthResponse.UserProfile>>> listAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Page<User> result = userRepository.findAll(
                PageRequest.of(page, size, Sort.by("createdAt").descending()));

        List<AuthResponse.UserProfile> profiles = result.stream()
                .map(this::toProfile).toList();

        return ResponseEntity.ok(ApiResponse.ok(
                "Users fetched",
                profiles,
                new ApiResponse.PageMeta(
                        result.getNumber(), result.getSize(),
                        result.getTotalElements(), result.getTotalPages(),
                        result.hasNext(), result.hasPrevious())));
    }

    // ── GET /users/{id} ───────────────────────────────────────
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AuthResponse.UserProfile>> getById(
            @PathVariable UUID id) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));

        return ResponseEntity.ok(ApiResponse.ok("User fetched", toProfile(user)));
    }

    // ── GET /users/role/{role} ────────────────────────────────
    @GetMapping("/role/{role}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<AuthResponse.UserProfile>>> getByRole(
            @PathVariable UserRole role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Page<User> result = userRepository.findByRole(role, PageRequest.of(page, size));

        return ResponseEntity.ok(ApiResponse.ok(
                "Users by role: " + role,
                result.stream().map(this::toProfile).toList(),
                new ApiResponse.PageMeta(
                        result.getNumber(), result.getSize(),
                        result.getTotalElements(), result.getTotalPages(),
                        result.hasNext(), result.hasPrevious())));
    }

    // ── GET /users/stats ──────────────────────────────────────
    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<RoleStats>> getStats() {
        RoleStats stats = new RoleStats(
                userRepository.countByRole(UserRole.FARMER),
                userRepository.countByRole(UserRole.STUDENT),
                userRepository.countByRole(UserRole.CHILD),
                userRepository.countByRole(UserRole.YOUTH),
                userRepository.count()
        );
        return ResponseEntity.ok(ApiResponse.ok("User statistics", stats));
    }

    // ── PATCH /users/{id}/status ──────────────────────────────
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> updateStatus(
            @PathVariable UUID id,
            @RequestParam String action) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));

        switch (action.toLowerCase()) {
            case "activate"  -> user.setStatus(com.taamsha.model.enums.AccountStatus.ACTIVE);
            case "suspend"   -> user.setStatus(com.taamsha.model.enums.AccountStatus.SUSPENDED);
            case "deactivate"-> user.setStatus(com.taamsha.model.enums.AccountStatus.INACTIVE);
            default -> {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("Invalid action. Use: activate, suspend, deactivate"));
            }
        }

        userRepository.save(user);
        return ResponseEntity.ok(ApiResponse.ok("User status updated to: " + action));
    }

    // ── Mapper ────────────────────────────────────────────────
    private AuthResponse.UserProfile toProfile(User u) {
        return new AuthResponse.UserProfile(
                u.getId(), u.getUsername(), u.getEmail(),
                u.getFullName(), u.getRole(),
                u.getVillage(), u.getDistrict()
        );
    }

    // ── Inner record: stats response ──────────────────────────
    public record RoleStats(
            long farmers,
            long students,
            long children,
            long youth,
            long total
    ) {}
}
