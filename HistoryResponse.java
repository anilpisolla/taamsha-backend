package com.taamsha.dto.response;

import com.taamsha.model.VillageHistory;
import com.taamsha.model.enums.ContentStatus;
import com.taamsha.model.enums.HistoryEra;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record HistoryResponse(
        UUID          id,
        HistoryEra    era,
        short         sortOrder,

        String        titleTe,
        String        titleEn,
        String        summaryTe,
        String        summaryEn,
        String        bodyTe,
        String        bodyEn,

        String        featuredImage,
        String        imageCaption,
        String        approximateYear,
        String        sources,
        List<String>  tags,

        String        authorUsername,
        ContentStatus status,
        boolean       featured,
        int           viewCount,

        OffsetDateTime publishedAt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {

    public static HistoryResponse from(VillageHistory h) {
        return new HistoryResponse(
                h.getId(), h.getEra(), h.getSortOrder(),
                h.getTitleTe(), h.getTitleEn(),
                h.getSummaryTe(), h.getSummaryEn(),
                h.getBodyTe(), h.getBodyEn(),
                h.getFeaturedImage(), h.getImageCaption(),
                h.getApproximateYear(), h.getSources(), h.getTags(),
                h.getAuthoredBy() != null ? h.getAuthoredBy().getUsername() : null,
                h.getStatus(), h.isFeatured(), h.getViewCount(),
                h.getPublishedAt(), h.getCreatedAt(), h.getUpdatedAt()
        );
    }

    /** Card-only summary for the landing page timeline. */
    public record Summary(
            UUID         id,
            HistoryEra   era,
            short        sortOrder,
            String       titleTe,
            String       titleEn,
            String       summaryTe,
            String       featuredImage,
            String       approximateYear,
            boolean      featured
    ) {
        public static Summary from(VillageHistory h) {
            return new Summary(
                    h.getId(), h.getEra(), h.getSortOrder(),
                    h.getTitleTe(), h.getTitleEn(), h.getSummaryTe(),
                    h.getFeaturedImage(), h.getApproximateYear(), h.isFeatured()
            );
        }
    }
}
