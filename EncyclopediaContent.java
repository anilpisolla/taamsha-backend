package com.taamsha.model;

import com.taamsha.model.enums.ContentCategory;
import com.taamsha.model.enums.ContentStatus;
import com.taamsha.model.enums.UserRole;
import io.hypersistence.utils.hibernate.type.array.ListArrayType;
import io.hypersistence.utils.hibernate.type.json.JsonBinaryType;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.Type;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Core content entity for the Taamsha encyclopedia portal.
 *
 * Supports:
 *   - Bilingual content (Telugu primary, English secondary)
 *   - Hierarchical content structure via self-referencing parent_id
 *   - JSONB fields for rich metadata (links, attachments, structured data)
 *   - PostgreSQL native array for tags (full GIN index support)
 *   - Engagement metrics (views, likes, bookmarks)
 *   - Scheduled publishing and expiry
 */
@Entity
@Table(
    name = "encyclopedia_content",
    indexes = {
        @Index(name = "idx_content_role",         columnList = "target_role"),
        @Index(name = "idx_content_category",     columnList = "category"),
        @Index(name = "idx_content_status",       columnList = "status"),
        @Index(name = "idx_content_role_cat",     columnList = "target_role, category"),
        @Index(name = "idx_content_slug",         columnList = "slug"),
        @Index(name = "idx_content_published_at", columnList = "published_at")
    }
)
public class EncyclopediaContent {

    // ── Identity ──────────────────────────────────────────────
    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    @Column(updatable = false, nullable = false, columnDefinition = "uuid")
    private UUID id;

    // ── Classification ────────────────────────────────────────
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "target_role", nullable = false, length = 20)
    private UserRole targetRole;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ContentCategory category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private EncyclopediaContent parent;

    @Column(name = "sort_order", nullable = false)
    private short sortOrder = 0;

    // ── Bilingual Content ─────────────────────────────────────
    @NotBlank
    @Size(max = 255)
    @Column(name = "title_te", nullable = false, length = 255)
    private String titleTe; // Telugu title

    @Size(max = 255)
    @Column(name = "title_en", length = 255)
    private String titleEn; // English title

    @NotBlank
    @Pattern(regexp = "^[a-z0-9-]+$", message = "Slug must be lowercase alphanumeric with hyphens")
    @Column(nullable = false, unique = true, length = 255)
    private String slug;    // e.g., "soil-health-nirmal-district"

    @NotBlank
    @Column(name = "summary_te", nullable = false, columnDefinition = "TEXT")
    private String summaryTe;

    @Column(name = "summary_en", columnDefinition = "TEXT")
    private String summaryEn;

    @NotBlank
    @Column(name = "body_te", nullable = false, columnDefinition = "TEXT")
    private String bodyTe;  // Markdown / rich text

    @Column(name = "body_en", columnDefinition = "TEXT")
    private String bodyEn;

    // ── Media ─────────────────────────────────────────────────
    @Column(name = "featured_image", length = 500)
    private String featuredImage;   // CDN/S3 URL

    @Column(name = "video_url", length = 500)
    private String videoUrl;

    /**
     * JSONB: List of external link objects.
     * Shape: [{"label": "APMC Portal", "url": "https://..."}]
     */
    @Type(JsonBinaryType.class)
    @Column(name = "external_links", columnDefinition = "jsonb")
    private List<Map<String, String>> externalLinks;

    /**
     * JSONB: List of attachment metadata objects.
     * Shape: [{"name": "guide.pdf", "url": "...", "sizeKb": 245}]
     */
    @Type(JsonBinaryType.class)
    @Column(name = "attachments", columnDefinition = "jsonb")
    private List<Map<String, Object>> attachments;

    // ── Discoverability ───────────────────────────────────────
    /**
     * PostgreSQL TEXT[] — GIN indexed for fast tag-based filtering.
     * Example: ["cotton", "kharif", "soil-testing"]
     */
    @Type(ListArrayType.class)
    @Column(name = "tags", columnDefinition = "text[]")
    private List<String> tags;

    @Min(1) @Max(5)
    @Column(name = "difficulty_level")
    private Short difficultyLevel;      // 1=Beginner → 5=Expert

    @Column(name = "estimated_read_min")
    private Short estimatedReadMin;

    // ── Engagement Metrics ────────────────────────────────────
    @Column(name = "view_count", nullable = false)
    private int viewCount = 0;

    @Column(name = "like_count", nullable = false)
    private int likeCount = 0;

    @Column(name = "bookmark_count", nullable = false)
    private int bookmarkCount = 0;

    @Column(name = "is_featured", nullable = false)
    private boolean featured = false;

    @Column(name = "is_pinned", nullable = false)
    private boolean pinned = false;

    // ── Authoring ─────────────────────────────────────────────
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "authored_by")
    private User authoredBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ContentStatus status = ContentStatus.DRAFT;

    // ── SEO ───────────────────────────────────────────────────
    @Size(max = 300)
    @Column(name = "meta_description", length = 300)
    private String metaDescription;

    @Type(JsonBinaryType.class)
    @Column(name = "structured_data", columnDefinition = "jsonb")
    private Map<String, Object> structuredData;   // JSON-LD

    // ── Scheduling ────────────────────────────────────────────
    @Column(name = "publish_at")
    private OffsetDateTime publishAt;

    @Column(name = "expire_at")
    private OffsetDateTime expireAt;

    // ── Audit ─────────────────────────────────────────────────
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "published_at")
    private OffsetDateTime publishedAt;

    // ── Lifecycle ─────────────────────────────────────────────
    @PrePersist
    private void onPersist() {
        this.createdAt = OffsetDateTime.now();
        this.updatedAt = OffsetDateTime.now();
    }

    @PreUpdate
    private void onUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }

    // ── Constructors ──────────────────────────────────────────
    protected EncyclopediaContent() {}

    // ── Business Methods ──────────────────────────────────────
    public void publish() {
        if (this.status == ContentStatus.DRAFT) {
            this.status      = ContentStatus.PUBLISHED;
            this.publishedAt = OffsetDateTime.now();
        }
    }

    public void archive() {
        this.status = ContentStatus.ARCHIVED;
    }

    public void incrementViewCount() {
        this.viewCount++;
    }

    public void incrementLikeCount() {
        this.likeCount++;
    }

    public void decrementLikeCount() {
        if (this.likeCount > 0) this.likeCount--;
    }

    public boolean isPublished() {
        return this.status == ContentStatus.PUBLISHED &&
               (this.expireAt == null || this.expireAt.isAfter(OffsetDateTime.now()));
    }

    // ── Getters & Setters ─────────────────────────────────────
    public UUID getId()                        { return id; }
    public UserRole getTargetRole()            { return targetRole; }
    public void setTargetRole(UserRole r)      { this.targetRole = r; }
    public ContentCategory getCategory()       { return category; }
    public void setCategory(ContentCategory c) { this.category = c; }
    public EncyclopediaContent getParent()     { return parent; }
    public void setParent(EncyclopediaContent p){ this.parent = p; }
    public short getSortOrder()                { return sortOrder; }
    public void  setSortOrder(short s)         { this.sortOrder = s; }
    public String getTitleTe()                 { return titleTe; }
    public void   setTitleTe(String t)         { this.titleTe = t; }
    public String getTitleEn()                 { return titleEn; }
    public void   setTitleEn(String t)         { this.titleEn = t; }
    public String getSlug()                    { return slug; }
    public void   setSlug(String s)            { this.slug = s; }
    public String getSummaryTe()               { return summaryTe; }
    public void   setSummaryTe(String s)       { this.summaryTe = s; }
    public String getSummaryEn()               { return summaryEn; }
    public void   setSummaryEn(String s)       { this.summaryEn = s; }
    public String getBodyTe()                  { return bodyTe; }
    public void   setBodyTe(String b)          { this.bodyTe = b; }
    public String getBodyEn()                  { return bodyEn; }
    public void   setBodyEn(String b)          { this.bodyEn = b; }
    public String getFeaturedImage()           { return featuredImage; }
    public void   setFeaturedImage(String u)   { this.featuredImage = u; }
    public String getVideoUrl()                { return videoUrl; }
    public void   setVideoUrl(String u)        { this.videoUrl = u; }
    public List<Map<String, String>> getExternalLinks()             { return externalLinks; }
    public void setExternalLinks(List<Map<String, String>> l)      { this.externalLinks = l; }
    public List<Map<String, Object>> getAttachments()              { return attachments; }
    public void setAttachments(List<Map<String, Object>> a)        { this.attachments = a; }
    public List<String> getTags()              { return tags; }
    public void setTags(List<String> t)        { this.tags = t; }
    public Short getDifficultyLevel()          { return difficultyLevel; }
    public void  setDifficultyLevel(Short d)   { this.difficultyLevel = d; }
    public Short getEstimatedReadMin()         { return estimatedReadMin; }
    public void  setEstimatedReadMin(Short m)  { this.estimatedReadMin = m; }
    public int   getViewCount()                { return viewCount; }
    public int   getLikeCount()                { return likeCount; }
    public int   getBookmarkCount()            { return bookmarkCount; }
    public void  incrementBookmarkCount()      { this.bookmarkCount++; }
    public void  decrementBookmarkCount()      { if(bookmarkCount > 0) bookmarkCount--; }
    public boolean isFeatured()                { return featured; }
    public void    setFeatured(boolean f)      { this.featured = f; }
    public boolean isPinned()                  { return pinned; }
    public void    setPinned(boolean p)        { this.pinned = p; }
    public User  getAuthoredBy()               { return authoredBy; }
    public void  setAuthoredBy(User u)         { this.authoredBy = u; }
    public User  getReviewedBy()               { return reviewedBy; }
    public void  setReviewedBy(User u)         { this.reviewedBy = u; }
    public ContentStatus getStatus()           { return status; }
    public void setStatus(ContentStatus s)     { this.status = s; }
    public String getMetaDescription()         { return metaDescription; }
    public void   setMetaDescription(String m) { this.metaDescription = m; }
    public Map<String, Object> getStructuredData()        { return structuredData; }
    public void setStructuredData(Map<String, Object> sd) { this.structuredData = sd; }
    public OffsetDateTime getPublishAt()       { return publishAt; }
    public void setPublishAt(OffsetDateTime t) { this.publishAt = t; }
    public OffsetDateTime getExpireAt()        { return expireAt; }
    public void setExpireAt(OffsetDateTime t)  { this.expireAt = t; }
    public OffsetDateTime getCreatedAt()       { return createdAt; }
    public OffsetDateTime getUpdatedAt()       { return updatedAt; }
    public OffsetDateTime getPublishedAt()     { return publishedAt; }
}
