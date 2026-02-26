package com.taamsha.service;

import com.taamsha.dto.request.ContentRequest;
import com.taamsha.dto.response.ApiResponse.PageMeta;
import com.taamsha.dto.response.ContentResponse;
import com.taamsha.exception.BusinessRuleException;
import com.taamsha.exception.DuplicateResourceException;
import com.taamsha.exception.ResourceNotFoundException;
import com.taamsha.model.EncyclopediaContent;
import com.taamsha.model.User;
import com.taamsha.model.enums.ContentStatus;
import com.taamsha.model.enums.UserRole;
import com.taamsha.repository.EncyclopediaContentRepository;
import com.taamsha.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class EncyclopediaContentService {

    private final EncyclopediaContentRepository contentRepository;
    private final UserRepository               userRepository;

    public EncyclopediaContentService(EncyclopediaContentRepository contentRepository,
                                      UserRepository userRepository) {
        this.contentRepository = contentRepository;
        this.userRepository    = userRepository;
    }

    // ── Public: list by role (dashboard entry) ────────────────
    public Page<ContentResponse.Summary> listByRole(UserRole role, int page, int size) {
        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "pinned")
                    .and(Sort.by(Sort.Direction.DESC, "publishedAt")));

        return contentRepository
                .findByTargetRoleAndStatus(role, ContentStatus.PUBLISHED, pageable)
                .map(ContentResponse.Summary::from);
    }

    // ── Public: list featured items (landing page cards) ──────
    public List<ContentResponse.Summary> listFeatured() {
        return contentRepository
                .findByFeaturedTrueAndStatusOrderByPublishedAtDesc(ContentStatus.PUBLISHED)
                .stream()
                .map(ContentResponse.Summary::from)
                .toList();
    }

    // ── Public: fetch single article by slug ──────────────────
    @Transactional
    public ContentResponse getBySlug(String slug) {
        EncyclopediaContent content = contentRepository
                .findBySlugAndStatus(slug, ContentStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Content", "slug", slug));

        contentRepository.incrementViewCount(content.getId());

        // Fetch children (sub-articles / accordion sections)
        return ContentResponse.from(content);
    }

    // ── Public: search within a role ──────────────────────────
    public Page<ContentResponse.Summary> search(UserRole role, String query, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return contentRepository
                .searchByRole(role, ContentStatus.PUBLISHED, query, pageable)
                .map(ContentResponse.Summary::from);
    }

    // ── Public: global search ─────────────────────────────────
    public Page<ContentResponse.Summary> searchGlobal(String query, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return contentRepository
                .searchGlobal(ContentStatus.PUBLISHED, query, pageable)
                .map(ContentResponse.Summary::from);
    }

    // ── Public: related content ───────────────────────────────
    public List<ContentResponse.Summary> getRelated(UUID contentId, int limit) {
        EncyclopediaContent content = contentRepository.findById(contentId)
                .orElseThrow(() -> new ResourceNotFoundException("Content", "id", contentId));

        return contentRepository.findRelated(
                content.getTargetRole(),
                content.getCategory(),
                contentId,
                PageRequest.of(0, limit)
        ).stream().map(ContentResponse.Summary::from).toList();
    }

    // ── Admin: create ─────────────────────────────────────────
    @Transactional
    public ContentResponse create(ContentRequest.CreateOrUpdate req, UUID authorId) {
        if (contentRepository.existsBySlug(req.slug())) {
            throw new DuplicateResourceException("Content", "slug", req.slug());
        }

        EncyclopediaContent content = new EncyclopediaContent();
        mapRequestToEntity(req, content);

        User author = userRepository.findById(authorId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", authorId));
        content.setAuthoredBy(author);

        if (req.parentId() != null) {
            EncyclopediaContent parent = contentRepository.findById(req.parentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Content (parent)", "id", req.parentId()));
            content.setParent(parent);
        }

        return ContentResponse.from(contentRepository.save(content));
    }

    // ── Admin: update ─────────────────────────────────────────
    @Transactional
    public ContentResponse update(UUID id, ContentRequest.CreateOrUpdate req) {
        EncyclopediaContent content = contentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Content", "id", id));

        // Only fail on duplicate slug if the slug is actually changing
        if (!content.getSlug().equals(req.slug()) && contentRepository.existsBySlug(req.slug())) {
            throw new DuplicateResourceException("Content", "slug", req.slug());
        }

        mapRequestToEntity(req, content);
        return ContentResponse.from(contentRepository.save(content));
    }

    // ── Admin: change status (publish / archive / draft) ──────
    @Transactional
    public ContentResponse updateStatus(UUID id, ContentRequest.UpdateStatus req) {
        EncyclopediaContent content = contentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Content", "id", id));

        switch (req.action().toLowerCase()) {
            case "publish" -> content.publish();
            case "archive" -> content.archive();
            case "draft"   -> content.setStatus(ContentStatus.DRAFT);
            default        -> throw new BusinessRuleException(
                    "Invalid status action. Use: publish, archive, draft");
        }

        return ContentResponse.from(contentRepository.save(content));
    }

    // ── Admin: delete ─────────────────────────────────────────
    @Transactional
    public void delete(UUID id) {
        if (!contentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Content", "id", id);
        }
        contentRepository.deleteById(id);
    }

    // ── Engagement: like toggle ───────────────────────────────
    @Transactional
    public void toggleLike(UUID contentId, boolean liked) {
        if (!contentRepository.existsById(contentId)) {
            throw new ResourceNotFoundException("Content", "id", contentId);
        }
        if (liked) contentRepository.incrementLikeCount(contentId);
        else       contentRepository.decrementLikeCount(contentId);
    }

    // ── Engagement: bookmark toggle ───────────────────────────
    @Transactional
    public void toggleBookmark(UUID contentId, boolean bookmarked) {
        if (!contentRepository.existsById(contentId)) {
            throw new ResourceNotFoundException("Content", "id", contentId);
        }
        if (bookmarked) contentRepository.incrementBookmarkCount(contentId);
        else            contentRepository.decrementBookmarkCount(contentId);
    }

    // ── Scheduled: auto-publish at publishAt time ─────────────
    @Transactional
    @Scheduled(fixedDelay = 60_000)   // every 60 seconds
    public void autoPublishScheduled() {
        List<EncyclopediaContent> due = contentRepository.findDueForPublishing(
                java.time.OffsetDateTime.now());
        due.forEach(c -> {
            c.publish();
            contentRepository.save(c);
        });
    }

    // ── Scheduled: auto-archive at expireAt time ─────────────
    @Transactional
    @Scheduled(fixedDelay = 60_000)
    public void autoArchiveExpired() {
        List<EncyclopediaContent> expired = contentRepository.findDueForExpiry(
                java.time.OffsetDateTime.now());
        expired.forEach(c -> {
            c.archive();
            contentRepository.save(c);
        });
    }

    // ── Helper: PageMeta builder ──────────────────────────────
    public static PageMeta toPageMeta(Page<?> page) {
        return new PageMeta(
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.hasNext(),
                page.hasPrevious()
        );
    }

    // ── Private: map DTO fields onto entity ───────────────────
    private void mapRequestToEntity(ContentRequest.CreateOrUpdate req,
                                    EncyclopediaContent entity) {
        entity.setTargetRole(req.targetRole());
        entity.setCategory(req.category());
        entity.setSortOrder(req.sortOrder());
        entity.setTitleTe(req.titleTe());
        entity.setTitleEn(req.titleEn());
        entity.setSlug(req.slug());
        entity.setSummaryTe(req.summaryTe());
        entity.setSummaryEn(req.summaryEn());
        entity.setBodyTe(req.bodyTe());
        entity.setBodyEn(req.bodyEn());
        entity.setFeaturedImage(req.featuredImage());
        entity.setVideoUrl(req.videoUrl());
        entity.setExternalLinks(req.externalLinks());
        entity.setAttachments(req.attachments());
        entity.setTags(req.tags());
        entity.setDifficultyLevel(req.difficultyLevel());
        entity.setEstimatedReadMin(req.estimatedReadMin());
        entity.setFeatured(req.featured());
        entity.setPinned(req.pinned());
        entity.setMetaDescription(req.metaDescription());
        entity.setPublishAt(req.publishAt());
        entity.setExpireAt(req.expireAt());
    }
}
