package com.taamsha.dto.request;

import com.taamsha.model.enums.ContentCategory;
import com.taamsha.model.enums.UserRole;
import jakarta.validation.constraints.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ContentRequest {

    private ContentRequest() {}

    // ── POST /api/content  &  PUT /api/content/{id} ───────────
    public record CreateOrUpdate(

            @NotNull(message = "Target role is required")
            UserRole targetRole,

            @NotNull(message = "Category is required")
            ContentCategory category,

            UUID parentId,  // optional — for sub-articles

            @NotBlank(message = "Telugu title is required")
            @Size(max = 255)
            String titleTe,

            @Size(max = 255)
            String titleEn,

            @NotBlank(message = "URL slug is required")
            @Pattern(regexp = "^[a-z0-9-]+$", message = "Slug must be lowercase alphanumeric with hyphens")
            @Size(max = 255)
            String slug,

            @NotBlank(message = "Telugu summary is required")
            String summaryTe,

            String summaryEn,

            @NotBlank(message = "Telugu body content is required")
            String bodyTe,

            String bodyEn,

            String featuredImage,
            String videoUrl,

            List<Map<String, String>> externalLinks,
            List<Map<String, Object>> attachments,
            List<String> tags,

            @Min(1) @Max(5)
            Short difficultyLevel,

            @Min(1)
            Short estimatedReadMin,

            boolean featured,
            boolean pinned,

            @Size(max = 300)
            String metaDescription,

            OffsetDateTime publishAt,
            OffsetDateTime expireAt,

            short sortOrder
    ) {}

    // ── PATCH /api/content/{id}/status ────────────────────────
    public record UpdateStatus(
            @NotBlank String action  // "publish" | "archive" | "draft"
    ) {}
}
