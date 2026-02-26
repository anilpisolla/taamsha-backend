package com.taamsha.model;

import com.taamsha.model.enums.ContentStatus;
import com.taamsha.model.enums.HistoryEra;
import io.hypersistence.utils.hibernate.type.array.ListArrayType;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.Type;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Represents a historical record of Taamsha village, grouped by era.
 *
 * Content is bilingual (Telugu mandatory, English optional).
 * Entries are ordered within their era by sort_order for the timeline UI.
 */
@Entity
@Table(
    name = "village_history",
    indexes = {
        @Index(name = "idx_history_era",      columnList = "era"),
        @Index(name = "idx_history_status",   columnList = "status"),
        @Index(name = "idx_history_sort",     columnList = "era, sort_order"),
        @Index(name = "idx_history_featured", columnList = "is_featured")
    }
)
public class VillageHistory {

    // ── Identity ──────────────────────────────────────────────
    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    @Column(updatable = false, nullable = false, columnDefinition = "uuid")
    private UUID id;

    // ── Classification ────────────────────────────────────────
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private HistoryEra era;

    @Column(name = "sort_order", nullable = false)
    private short sortOrder = 0;

    // ── Bilingual Content ─────────────────────────────────────
    @NotBlank
    @Size(max = 255)
    @Column(name = "title_te", nullable = false, length = 255)
    private String titleTe;

    @Size(max = 255)
    @Column(name = "title_en", length = 255)
    private String titleEn;

    @NotBlank
    @Column(name = "summary_te", nullable = false, columnDefinition = "TEXT")
    private String summaryTe;

    @Column(name = "summary_en", columnDefinition = "TEXT")
    private String summaryEn;

    @NotBlank
    @Column(name = "body_te", nullable = false, columnDefinition = "TEXT")
    private String bodyTe;

    @Column(name = "body_en", columnDefinition = "TEXT")
    private String bodyEn;

    // ── Media ─────────────────────────────────────────────────
    @Column(name = "featured_image", length = 500)
    private String featuredImage;

    @Size(max = 500)
    @Column(name = "image_caption", length = 500)
    private String imageCaption;

    // ── Historical Metadata ───────────────────────────────────
    @Size(max = 50)
    @Column(name = "approximate_year", length = 50)
    private String approximateYear;  // e.g., "circa 1850", "1947"

    @Column(columnDefinition = "TEXT")
    private String sources;          // References, elder interviews, books

    @Type(ListArrayType.class)
    @Column(columnDefinition = "text[]")
    private List<String> tags;

    // ── Publishing ────────────────────────────────────────────
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "authored_by")
    private User authoredBy;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ContentStatus status = ContentStatus.DRAFT;

    @Column(name = "is_featured", nullable = false)
    private boolean featured = false;

    @Column(name = "view_count", nullable = false)
    private int viewCount = 0;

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

    // ── Constructor ───────────────────────────────────────────
    protected VillageHistory() {}

    // ── Business Methods ──────────────────────────────────────
    public void publish() {
        this.status      = ContentStatus.PUBLISHED;
        this.publishedAt = OffsetDateTime.now();
    }

    public void incrementViewCount() { this.viewCount++; }

    // ── Getters & Setters ─────────────────────────────────────
    public UUID getId()                         { return id; }
    public HistoryEra getEra()                  { return era; }
    public void setEra(HistoryEra e)            { this.era = e; }
    public short getSortOrder()                 { return sortOrder; }
    public void  setSortOrder(short s)          { this.sortOrder = s; }
    public String getTitleTe()                  { return titleTe; }
    public void   setTitleTe(String t)          { this.titleTe = t; }
    public String getTitleEn()                  { return titleEn; }
    public void   setTitleEn(String t)          { this.titleEn = t; }
    public String getSummaryTe()                { return summaryTe; }
    public void   setSummaryTe(String s)        { this.summaryTe = s; }
    public String getSummaryEn()                { return summaryEn; }
    public void   setSummaryEn(String s)        { this.summaryEn = s; }
    public String getBodyTe()                   { return bodyTe; }
    public void   setBodyTe(String b)           { this.bodyTe = b; }
    public String getBodyEn()                   { return bodyEn; }
    public void   setBodyEn(String b)           { this.bodyEn = b; }
    public String getFeaturedImage()            { return featuredImage; }
    public void   setFeaturedImage(String u)    { this.featuredImage = u; }
    public String getImageCaption()             { return imageCaption; }
    public void   setImageCaption(String c)     { this.imageCaption = c; }
    public String getApproximateYear()          { return approximateYear; }
    public void   setApproximateYear(String y)  { this.approximateYear = y; }
    public String getSources()                  { return sources; }
    public void   setSources(String s)          { this.sources = s; }
    public List<String> getTags()               { return tags; }
    public void setTags(List<String> t)         { this.tags = t; }
    public User getAuthoredBy()                 { return authoredBy; }
    public void setAuthoredBy(User u)           { this.authoredBy = u; }
    public ContentStatus getStatus()            { return status; }
    public void setStatus(ContentStatus s)      { this.status = s; }
    public boolean isFeatured()                 { return featured; }
    public void    setFeatured(boolean f)       { this.featured = f; }
    public int     getViewCount()               { return viewCount; }
    public OffsetDateTime getCreatedAt()        { return createdAt; }
    public OffsetDateTime getUpdatedAt()        { return updatedAt; }
    public OffsetDateTime getPublishedAt()      { return publishedAt; }
}
