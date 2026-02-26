package com.taamsha.controller;

import com.taamsha.dto.request.ContentRequest;
import com.taamsha.dto.response.ApiResponse;
import com.taamsha.dto.response.ContentResponse;
import com.taamsha.model.enums.UserRole;
import com.taamsha.security.JwtTokenProvider;
import com.taamsha.service.EncyclopediaContentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST API for Encyclopedia Content.
 *
 * Base path : /api/content
 *
 * ─── Public (no auth) ─────────────────────────────────────────
 * GET  /content                           → list by role (query param)
 * GET  /content/featured                  → featured cards (landing page)
 * GET  /content/search?role=&q=           → search by role + keyword
 * GET  /content/search/global?q=          → global search across all roles
 * GET  /content/{slug}                    → full article by slug
 * GET  /content/{id}/related              → related articles
 * GET  /content/{id}/children             → sub-articles
 *
 * ─── Authenticated ────────────────────────────────────────────
 * POST /content/{id}/like?liked=true      → toggle like
 * POST /content/{id}/bookmark?bookmarked= → toggle bookmark
 *
 * ─── Admin only ───────────────────────────────────────────────
 * POST   /content                         → create article
 * PUT    /content/{id}                    → update article
 * PATCH  /content/{id}/status             → publish / archive / draft
 * DELETE /content/{id}                    → delete article
 */
@RestController
@RequestMapping("/content")
@Validated
public class EncyclopediaContentController {

    private final EncyclopediaContentService contentService;
    private final JwtTokenProvider           jwtTokenProvider;

    public EncyclopediaContentController(EncyclopediaContentService contentService,
                                         JwtTokenProvider jwtTokenProvider) {
        this.contentService   = contentService;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    // ── GET /content?role=FARMER&page=0&size=20 ───────────────
    @GetMapping
    public ResponseEntity<ApiResponse<List<ContentResponse.Summary>>> listByRole(
            @RequestParam UserRole role,
            @RequestParam(defaultValue = "0")  @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {

        Page<ContentResponse.Summary> result = contentService.listByRole(role, page, size);

        return ResponseEntity.ok(ApiResponse.ok(
                "Content fetched successfully",
                result.getContent(),
                EncyclopediaContentService.toPageMeta(result)));
    }

    // ── GET /content/featured ─────────────────────────────────
    @GetMapping("/featured")
    public ResponseEntity<ApiResponse<List<ContentResponse.Summary>>> getFeatured() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Featured content fetched",
                contentService.listFeatured()));
    }

    // ── GET /content/search?role=FARMER&q=cotton&page=0 ───────
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<ContentResponse.Summary>>> search(
            @RequestParam UserRole role,
            @RequestParam String q,
            @RequestParam(defaultValue = "0")  @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {

        if (q.isBlank() || q.length() < 2) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Search query must be at least 2 characters"));
        }

        Page<ContentResponse.Summary> result = contentService.search(role, q.trim(), page, size);

        return ResponseEntity.ok(ApiResponse.ok(
                "Search results for: " + q,
                result.getContent(),
                EncyclopediaContentService.toPageMeta(result)));
    }

    // ── GET /content/search/global?q=soil ────────────────────
    @GetMapping("/search/global")
    public ResponseEntity<ApiResponse<List<ContentResponse.Summary>>> searchGlobal(
            @RequestParam String q,
            @RequestParam(defaultValue = "0")  @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {

        Page<ContentResponse.Summary> result = contentService.searchGlobal(q.trim(), page, size);

        return ResponseEntity.ok(ApiResponse.ok(
                "Global search results",
                result.getContent(),
                EncyclopediaContentService.toPageMeta(result)));
    }

    // ── GET /content/{slug} ───────────────────────────────────
    @GetMapping("/{slug}")
    public ResponseEntity<ApiResponse<ContentResponse>> getBySlug(
            @PathVariable String slug) {

        return ResponseEntity.ok(ApiResponse.ok(
                "Article fetched",
                contentService.getBySlug(slug)));
    }

    // ── GET /content/{id}/related?limit=4 ────────────────────
    @GetMapping("/{id}/related")
    public ResponseEntity<ApiResponse<List<ContentResponse.Summary>>> getRelated(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "4") @Min(1) @Max(10) int limit) {

        return ResponseEntity.ok(ApiResponse.ok(
                "Related content",
                contentService.getRelated(id, limit)));
    }

    // ── POST /content/{id}/like?liked=true ────────────────────
    @PostMapping("/{id}/like")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> toggleLike(
            @PathVariable UUID id,
            @RequestParam boolean liked) {

        contentService.toggleLike(id, liked);
        return ResponseEntity.ok(ApiResponse.ok(liked ? "Liked" : "Like removed"));
    }

    // ── POST /content/{id}/bookmark?bookmarked=true ───────────
    @PostMapping("/{id}/bookmark")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> toggleBookmark(
            @PathVariable UUID id,
            @RequestParam boolean bookmarked) {

        contentService.toggleBookmark(id, bookmarked);
        return ResponseEntity.ok(ApiResponse.ok(bookmarked ? "Bookmarked" : "Bookmark removed"));
    }

    // ═════════════════════════════════════════════════════════
    //  ADMIN ENDPOINTS
    // ═════════════════════════════════════════════════════════

    // ── POST /content ─────────────────────────────────────────
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ContentResponse>> create(
            @Valid @RequestBody ContentRequest.CreateOrUpdate request,
            Authentication authentication) {

        UUID authorId = extractUserId(authentication);
        ContentResponse created = contentService.create(request, authorId);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Article created successfully", created));
    }

    // ── PUT /content/{id} ─────────────────────────────────────
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ContentResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody ContentRequest.CreateOrUpdate request) {

        return ResponseEntity.ok(ApiResponse.ok(
                "Article updated successfully",
                contentService.update(id, request)));
    }

    // ── PATCH /content/{id}/status ────────────────────────────
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ContentResponse>> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody ContentRequest.UpdateStatus request) {

        return ResponseEntity.ok(ApiResponse.ok(
                "Status updated to: " + request.action(),
                contentService.updateStatus(id, request)));
    }

    // ── DELETE /content/{id} ──────────────────────────────────
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        contentService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Article deleted"));
    }

    // ── Helper: extract userId stored in JWT details ───────────
    private UUID extractUserId(Authentication authentication) {
        if (authentication.getDetails() instanceof UUID) {
            return (UUID) authentication.getDetails();
        }
        throw new IllegalStateException("User ID not found in authentication details");
    }
}
