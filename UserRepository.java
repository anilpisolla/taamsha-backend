package com.taamsha.repository;

import com.taamsha.model.User;
import com.taamsha.model.enums.AccountStatus;
import com.taamsha.model.enums.UserRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for {@link User} persistence operations.
 *
 * Naming conventions:
 *   - findBy*        → SELECT queries (return Optional or Page)
 *   - existsBy*      → COUNT-based boolean checks
 *   - countBy*       → aggregate counts
 *   - update*        → @Modifying JPQL updates (avoid SELECT + setField + save)
 */
@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    // ── Lookup by unique identifiers ──────────────────────────
    Optional<User> findByEmail(String email);
    Optional<User> findByUsername(String username);
    Optional<User> findByVerificationToken(String token);

    // Spring Data derives the JOIN automatically from the entity graph
    Optional<User> findByEmailAndStatus(String email, AccountStatus status);

    // ── Existence checks (used in registration validation) ────
    boolean existsByEmail(String email);
    boolean existsByUsername(String username);

    // ── Role-based queries ────────────────────────────────────
    Page<User> findByRole(UserRole role, Pageable pageable);
    Page<User> findByRoleAndStatus(UserRole role, AccountStatus status, Pageable pageable);
    List<User> findByRoleAndVillage(UserRole role, String village);

    // ── Status queries ────────────────────────────────────────
    Page<User> findByStatus(AccountStatus status, Pageable pageable);

    // ── Admin: count by role ──────────────────────────────────
    long countByRole(UserRole role);
    long countByStatus(AccountStatus status);

    // ── Bulk JPQL update: record login (avoids extra SELECT) ──
    @Modifying
    @Query("""
        UPDATE User u
        SET u.lastLogin = :loginTime,
            u.failedAttempts = 0,
            u.lockedUntil = NULL
        WHERE u.id = :id
        """)
    int updateLastLogin(@Param("id") UUID id,
                        @Param("loginTime") OffsetDateTime loginTime);

    // ── Bulk JPQL update: increment failed attempt ────────────
    @Modifying
    @Query("""
        UPDATE User u
        SET u.failedAttempts = u.failedAttempts + 1
        WHERE u.id = :id
        """)
    int incrementFailedAttempts(@Param("id") UUID id);

    // ── Scheduled cleanup: find expired, unverified accounts ──
    @Query("""
        SELECT u FROM User u
        WHERE u.status = 'PENDING_VERIFICATION'
          AND u.tokenExpiry < :cutoff
        """)
    List<User> findExpiredUnverifiedAccounts(@Param("cutoff") OffsetDateTime cutoff);

    // ── Village-based lookup (for future geo-filtering) ───────
    Page<User> findByVillageAndDistrict(String village, String district, Pageable pageable);

    // ── Full-text search by name or username ──────────────────
    @Query("""
        SELECT u FROM User u
        WHERE LOWER(u.fullName) LIKE LOWER(CONCAT('%', :query, '%'))
           OR LOWER(u.username) LIKE LOWER(CONCAT('%', :query, '%'))
        """)
    Page<User> searchByNameOrUsername(@Param("query") String query, Pageable pageable);
}
