package com.taamsha.controller;

import com.taamsha.dto.request.HistoryRequest;
import com.taamsha.dto.response.ApiResponse;
import com.taamsha.dto.response.HistoryResponse;
import com.taamsha.model.enums.HistoryEra;
import com.taamsha.service.VillageHistoryService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST API for Village History entries.
 *
 * Base path : /api/history
 *
 * ─── Public ───────────────────────────────────────────────────
 * GET  /history/timeline              → full era-ordered list (for landing page)
 * GET  /history/featured              → featured entries only
 * GET  /history/era/{era}             → entries for a specific era
 * GET  /history/{id}                  → full article + increments view
 * GET  /history/search?q=             → Telugu keyword search
 *
 * ─── Admin only ───────────────────────────────────────────────
 * GET    /history                     → paginated admin list
 * POST   /history                     → create new entry
 * PUT    /history/{id}                → update entry
 * PATCH  /history/{id}/publish        → publish entry
 * DELETE /history/{id}                → delete entry
 */
@RestController
@RequestMapping("/history")
public class VillageHistoryController {

    private final VillageHistoryService historyService;

    public VillageHistoryController(VillageHistoryService historyService) {
        this.historyService = historyService;
    }

    // ── GET /history/timeline ─────────────────────────────────
    @GetMapping("/timeline")
    public ResponseEntity<ApiResponse<List<HistoryResponse.Summary>>> getTimeline() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Village history timeline",
                historyService.getTimeline()));
    }

    // ── GET /history/featured ─────────────────────────────────
    @GetMapping("/featured")
    public ResponseEntity<ApiResponse<List<HistoryResponse.Summary>>> getFeatured() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Featured history entries",
                historyService.getFeatured()));
    }

    // ── GET /history/era/{era} (e.g., NIZAM_ERA) ─────────────
    @GetMapping("/era/{era}")
    public ResponseEntity<ApiResponse<List<HistoryResponse.Summary>>> getByEra(
            @PathVariable HistoryEra era) {
        return ResponseEntity.ok(ApiResponse.ok(
                "History entries for era: " + era,
                historyService.getByEra(era)));
    }

    // ── GET /history/search?q=నిజాం ──────────────────────────
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<HistoryResponse.Summary>>> search(
            @RequestParam String q) {

        if (q.isBlank() || q.length() < 2) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Search query must be at least 2 characters"));
        }

        return ResponseEntity.ok(ApiResponse.ok(
                "History search results",
                historyService.search(q.trim())));
    }

    // ── GET /history/{id} ─────────────────────────────────────
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<HistoryResponse>> getById(
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                "History entry fetched",
                historyService.getById(id)));
    }

    // ═════════════════════════════════════════════════════════
    //  ADMIN ENDPOINTS
    // ═════════════════════════════════════════════════════════

    // ── GET /history?page=0&size=20 (admin list) ──────────────
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<HistoryResponse>>> listAll(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {

        Page<HistoryResponse> result = historyService.listAll(page, size);

        return ResponseEntity.ok(ApiResponse.ok(
                "All history entries",
                result.getContent(),
                new ApiResponse.PageMeta(
                        result.getNumber(), result.getSize(),
                        result.getTotalElements(), result.getTotalPages(),
                        result.hasNext(), result.hasPrevious())));
    }

    // ── POST /history ─────────────────────────────────────────
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<HistoryResponse>> create(
            @Valid @RequestBody HistoryRequest.CreateOrUpdate request,
            Authentication authentication) {

        UUID authorId = extractUserId(authentication);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok(
                        "History entry created",
                        historyService.create(request, authorId)));
    }

    // ── PUT /history/{id} ─────────────────────────────────────
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<HistoryResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody HistoryRequest.CreateOrUpdate request) {

        return ResponseEntity.ok(ApiResponse.ok(
                "History entry updated",
                historyService.update(id, request)));
    }

    // ── PATCH /history/{id}/publish ───────────────────────────
    @PatchMapping("/{id}/publish")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<HistoryResponse>> publish(
            @PathVariable UUID id) {

        return ResponseEntity.ok(ApiResponse.ok(
                "Entry published successfully",
                historyService.publish(id)));
    }

    // ── DELETE /history/{id} ──────────────────────────────────
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        historyService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("History entry deleted"));
    }

    // ── Helper ────────────────────────────────────────────────
    private UUID extractUserId(Authentication auth) {
        if (auth.getDetails() instanceof UUID) return (UUID) auth.getDetails();
        throw new IllegalStateException("UserId missing from authentication context");
    }
}
