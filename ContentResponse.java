package com.taamsha.dto.response;

import com.taamsha.model.EncyclopediaContent;
import com.taamsha.model.enums.ContentCategory;
import com.taamsha.model.enums.ContentStatus;
import com.taamsha.model.enums.UserRole;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Outbound DTO for encyclopedia content.
 * Never expose JPA entities directly — always project to this record.
 */
public record ContentResponse(
        UUID            id,
        UserRole        targetRole,
        ContentCategory category,
        UUID            parentId,
        short           sortOrder,

        // Bilingual fields
        String titleTe,
        String titleEn,
        String slug,
        String summaryTe,
        String summaryEn,
        String bodyTe,
        String bodyEn,

        // Media
        String featuredImage,
        String videoUrl,
        List<Map<String, String>> externalLinks,
        List<Map<String, Object>> attachments,

        // Discovery
        List<String> tags,
        Short difficultyLevel,
        Short estimatedReadMin,

        // Metrics
        int viewCount,
        int likeCount,
        int bookmarkCount,
        boolean featured,
        boolean pinned,

        // Author
        String authorUsername,

        // Status
        ContentStatus status,
        String metaDescription,

        // Timestamps
        OffsetDateTime publishedAt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {

    /**
     * Map a JPA entity to this DTO.
     * Called inside the service layer — controllers never touch entities.
     */
    public static ContentResponse from(EncyclopediaContent e) {
        return new ContentResponse(
                e.getId(),
                e.getTargetRole(),
                e.getCategory(),
                e.getParent() != null ? e.getParent().getId() : null,
                e.getSortOrder(),
                e.getTitleTe(),
                e.getTitleEn(),
                e.getSlug(),
                e.getSummaryTe(),
                e.getSummaryEn(),
                e.getBodyTe(),
                e.getBodyEn(),
                e.getFeaturedImage(),
                e.getVideoUrl(),
                e.getExternalLinks(),
                e.getAttachments(),
                e.getTags(),
                e.getDifficultyLevel(),
                e.getEstimatedReadMin(),
                e.getViewCount(),
                e.getLikeCount(),
                e.getBookmarkCount(),
                e.isFeatured(),
                e.isPinned(),
                e.getAuthoredBy() != null ? e.getAuthoredBy().getUsername() : null,
                e.getStatus(),
                e.getMetaDescription(),
                e.getPublishedAt(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }

    /** Lightweight summary projection for list/card views (no body). */
    public record Summary(
            UUID            id,
            UserRole        targetRole,
            ContentCategory category,
            String          titleTe,
            String          titleEn,
            String          slug,
            String          summaryTe,
            String          featuredImage,
            List<String>    tags,
            Short           difficultyLevel,
            Short           estimatedReadMin,
            int             viewCount,
            int             likeCount,
            boolean         featured,
            boolean         pinned,
            ContentStatus   status,
            OffsetDateTime  publishedAt
    ) {
        public static Summary from(EncyclopediaContent e) {
            return new Summary(
                    e.getId(), e.getTargetRole(), e.getCategory(),
                    e.getTitleTe(), e.getTitleEn(), e.getSlug(),
                    e.getSummaryTe(), e.getFeaturedImage(), e.getTags(),
                    e.getDifficultyLevel(), e.getEstimatedReadMin(),
                    e.getViewCount(), e.getLikeCount(),
                    e.isFeatured(), e.isPinned(),
                    e.getStatus(), e.getPublishedAt()
            );
        }
    }
}
