package com.taamsha.repository;

import com.taamsha.model.VillageHistory;
import com.taamsha.model.enums.ContentStatus;
import com.taamsha.model.enums.HistoryEra;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface VillageHistoryRepository extends JpaRepository<VillageHistory, UUID> {

    // ── Timeline view: all published entries ordered by era ───
    List<VillageHistory> findByStatusOrderByEraAscSortOrderAsc(ContentStatus status);

    // ── Per-era entries ───────────────────────────────────────
    List<VillageHistory> findByEraAndStatusOrderBySortOrder(
            HistoryEra era, ContentStatus status);

    // ── Featured entries for landing page ────────────────────
    List<VillageHistory> findByFeaturedTrueAndStatusOrderBySortOrderAsc(ContentStatus status);

    // ── Admin pagination ──────────────────────────────────────
    Page<VillageHistory> findByStatus(ContentStatus status, Pageable pageable);
    Page<VillageHistory> findByEra(HistoryEra era, Pageable pageable);

    // ── Telugu content search ─────────────────────────────────
    @Query("""
        SELECT h FROM VillageHistory h
        WHERE h.status = :status
          AND (LOWER(h.titleTe)   LIKE LOWER(CONCAT('%', :query, '%'))
            OR LOWER(h.summaryTe) LIKE LOWER(CONCAT('%', :query, '%')))
        ORDER BY h.era ASC, h.sortOrder ASC
        """)
    List<VillageHistory> searchPublished(
            @Param("status") ContentStatus status,
            @Param("query") String query);

    // ── View count increment ──────────────────────────────────
    @Modifying
    @Query("UPDATE VillageHistory h SET h.viewCount = h.viewCount + 1 WHERE h.id = :id")
    int incrementViewCount(@Param("id") UUID id);

    long countByEra(HistoryEra era);
}
