package com.taamsha.repository;

import com.taamsha.model.EncyclopediaContent;
import com.taamsha.model.enums.ContentCategory;
import com.taamsha.model.enums.ContentStatus;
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

@Repository
public interface EncyclopediaContentRepository extends JpaRepository<EncyclopediaContent, UUID> {

    // ── Primary dashbord query: role + published ──────────────
    Page<EncyclopediaContent> findByTargetRoleAndStatus(
            UserRole role, ContentStatus status, Pageable pageable);

    // ── Drill-down: role + category ───────────────────────────
    Page<EncyclopediaContent> findByTargetRoleAndCategoryAndStatus(
            UserRole role, ContentCategory category,
            ContentStatus status, Pageable pageable);

    // ── Single article by slug (SEO-friendly URL lookup) ──────
    Optional<EncyclopediaContent> findBySlugAndStatus(String slug, ContentStatus status);
    Optional<EncyclopediaContent> findBySlug(String slug);   // admin use
    boolean existsBySlug(String slug);

    // ── Child content (breadcrumb / accordion) ────────────────
    List<EncyclopediaContent> findByParentIdOrderBySortOrder(UUID parentId);

    // ── Featured content for homepage hero cards ──────────────
    List<EncyclopediaContent> findByFeaturedTrueAndStatusOrderByPublishedAtDesc(
            ContentStatus status);

    // ── Pinned content (always shown at top of list) ──────────
    List<EncyclopediaContent> findByTargetRoleAndPinnedTrueAndStatus(
            UserRole role, ContentStatus status);

    // ── Bulk increment view count (no SELECT + save round-trip)
    @Modifying
    @Query("UPDATE EncyclopediaContent c SET c.viewCount = c.viewCount + 1 WHERE c.id = :id")
    int incrementViewCount(@Param("id") UUID id);

    // ── Bulk increment / decrement like count ─────────────────
    @Modifying
    @Query("UPDATE EncyclopediaContent c SET c.likeCount = c.likeCount + 1 WHERE c.id = :id")
    int incrementLikeCount(@Param("id") UUID id);

    @Modifying
    @Query("""
        UPDATE EncyclopediaContent c
        SET c.likeCount = CASE WHEN c.likeCount > 0 THEN c.likeCount - 1 ELSE 0 END
        WHERE c.id = :id
        """)
    int decrementLikeCount(@Param("id") UUID id);

    // ── Bookmark count ────────────────────────────────────────
    @Modifying
    @Query("UPDATE EncyclopediaContent c SET c.bookmarkCount = c.bookmarkCount + 1 WHERE c.id = :id")
    int incrementBookmarkCount(@Param("id") UUID id);

    @Modifying
    @Query("""
        UPDATE EncyclopediaContent c
        SET c.bookmarkCount = CASE WHEN c.bookmarkCount > 0 THEN c.bookmarkCount - 1 ELSE 0 END
        WHERE c.id = :id
        """)
    int decrementBookmarkCount(@Param("id") UUID id);

    // ── Full-text search across Telugu title + summary ────────
    @Query("""
        SELECT c FROM EncyclopediaContent c
        WHERE c.status = :status
          AND c.targetRole = :role
          AND (LOWER(c.titleTe)   LIKE LOWER(CONCAT('%', :query, '%'))
            OR LOWER(c.summaryTe) LIKE LOWER(CONCAT('%', :query, '%'))
            OR LOWER(c.titleEn)   LIKE LOWER(CONCAT('%', :query, '%')))
        """)
    Page<EncyclopediaContent> searchByRole(
            @Param("role") UserRole role,
            @Param("status") ContentStatus status,
            @Param("query") String query,
            Pageable pageable);

    // ── Global search (all roles) ─────────────────────────────
    @Query("""
        SELECT c FROM EncyclopediaContent c
        WHERE c.status = :status
          AND (LOWER(c.titleTe)   LIKE LOWER(CONCAT('%', :query, '%'))
            OR LOWER(c.summaryTe) LIKE LOWER(CONCAT('%', :query, '%'))
            OR LOWER(c.titleEn)   LIKE LOWER(CONCAT('%', :query, '%')))
        """)
    Page<EncyclopediaContent> searchGlobal(
            @Param("status") ContentStatus status,
            @Param("query") String query,
            Pageable pageable);

    // ── Scheduled publishing: items ready to go live ──────────
    @Query("""
        SELECT c FROM EncyclopediaContent c
        WHERE c.status = 'DRAFT'
          AND c.publishAt IS NOT NULL
          AND c.publishAt <= :now
        """)
    List<EncyclopediaContent> findDueForPublishing(@Param("now") OffsetDateTime now);

    // ── Scheduled expiry: published items past their expiry ───
    @Query("""
        SELECT c FROM EncyclopediaContent c
        WHERE c.status = 'PUBLISHED'
          AND c.expireAt IS NOT NULL
          AND c.expireAt <= :now
        """)
    List<EncyclopediaContent> findDueForExpiry(@Param("now") OffsetDateTime now);

    // ── Dashboard aggregate: count by role and status ─────────
    long countByTargetRoleAndStatus(UserRole role, ContentStatus status);

    // ── Top content by views for a given role ─────────────────
    @Query("""
        SELECT c FROM EncyclopediaContent c
        WHERE c.targetRole = :role AND c.status = 'PUBLISHED'
        ORDER BY c.viewCount DESC
        """)
    List<EncyclopediaContent> findTopViewedByRole(
            @Param("role") UserRole role,
            Pageable pageable);

    // ── Related content: same role + category, exclude self ───
    @Query("""
        SELECT c FROM EncyclopediaContent c
        WHERE c.targetRole = :role
          AND c.category   = :category
          AND c.status     = 'PUBLISHED'
          AND c.id        != :excludeId
        ORDER BY c.publishedAt DESC
        """)
    List<EncyclopediaContent> findRelated(
            @Param("role") UserRole role,
            @Param("category") ContentCategory category,
            @Param("excludeId") UUID excludeId,
            Pageable pageable);
}
