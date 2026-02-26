-- =============================================================
--  Taamsha Village Portal — Database Schema
--  File    : V1__init_schema.sql
--  Engine  : PostgreSQL 15+ (compatible with MySQL 8+ with minor
--            syntax adjustments noted inline)
--  Charset : UTF-8  (essential for Telugu unicode content)
-- =============================================================

-- ─────────────────────────────────────────────────────────────
--  EXTENSIONS  (PostgreSQL only — remove for MySQL)
-- ─────────────────────────────────────────────────────────────
CREATE EXTENSION IF NOT EXISTS "pgcrypto";   -- gen_random_uuid()
CREATE EXTENSION IF NOT EXISTS "unaccent";   -- accent-insensitive search

-- ─────────────────────────────────────────────────────────────
--  ENUM TYPES
--  MySQL: replace with ENUM columns inline (noted per table)
-- ─────────────────────────────────────────────────────────────
CREATE TYPE user_role AS ENUM (
    'FARMER',    -- రైతులు
    'STUDENT',   -- విద్యార్థులు
    'CHILD',     -- పిల్లలు
    'YOUTH',     -- యువత
    'ADMIN'      -- Portal administrator
);

CREATE TYPE account_status AS ENUM (
    'ACTIVE',
    'INACTIVE',
    'PENDING_VERIFICATION',
    'SUSPENDED'
);

CREATE TYPE content_status AS ENUM (
    'DRAFT',
    'PUBLISHED',
    'ARCHIVED'
);

CREATE TYPE content_category AS ENUM (
    -- Farmer content categories
    'CROP_TECHNOLOGY',       -- ఆధునిక పంట సాంకేతికత
    'SOIL_HEALTH',           -- నేల ఆరోగ్యం
    'WEATHER_ADVISORY',      -- వాతావరణ సూచనలు
    'GOVERNMENT_SCHEMES',    -- ప్రభుత్వ పథకాలు
    'MARKET_PRICES',         -- మార్కెట్ ధరలు
    -- Student content categories
    'TECH_COURSES',          -- టెక్ కోర్సులు
    'SOFTWARE_ROADMAP',      -- సాఫ్ట్‌వేర్ రోడ్‌మ్యాప్
    'SCHOLARSHIPS',          -- స్కాలర్‌షిప్‌లు
    'GLOBAL_KNOWLEDGE',      -- ప్రపంచ విజ్ఞానం
    -- Children content categories
    'TELUGU_ALPHABET',       -- తెలుగు అక్షరమాల
    'ENGLISH_ALPHABET',      -- ఆంగ్లం అక్షరమాల
    'MATHEMATICS',           -- గణితం
    'INTERACTIVE_STORIES',   -- కథలు
    -- Youth content categories
    'COMPETITIVE_EXAMS',     -- పోటీ పరీక్షలు
    'CAREER_GUIDANCE',       -- కెరీర్ గైడెన్స్
    'CURRENT_AFFAIRS',       -- తాజా వార్తలు
    'SKILL_DEVELOPMENT',     -- నైపుణ్య అభివృద్ధి
    -- General
    'VILLAGE_HISTORY',       -- గ్రామ చరిత్ర
    'ANNOUNCEMENTS'          -- ప్రకటనలు
);

CREATE TYPE history_era AS ENUM (
    'ANCIENT',          -- పురాతన కాలం
    'MEDIEVAL',         -- మధ్య యుగం
    'NIZAM_ERA',        -- నిజాం కాలం
    'POST_INDEPENDENCE',-- స్వాతంత్ర్యానంతరం
    'TELANGANA_STATE',  -- తెలంగాణ రాష్ట్రం (2014+)
    'MODERN'            -- ఆధునిక కాలం
);

-- ─────────────────────────────────────────────────────────────
--  TABLE: users
-- ─────────────────────────────────────────────────────────────
CREATE TABLE users (
    id                  UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    -- MySQL alternative: id CHAR(36) PRIMARY KEY DEFAULT (UUID()),

    -- Authentication
    username            VARCHAR(50)     NOT NULL UNIQUE,
    email               VARCHAR(255)    NOT NULL UNIQUE,
    password_hash       VARCHAR(255)    NOT NULL,   -- BCrypt hash

    -- Profile (supports Telugu names in full_name)
    full_name           VARCHAR(150)    NOT NULL,
    mobile_number       VARCHAR(15),
    village             VARCHAR(100)    DEFAULT 'Taamsha',
    district            VARCHAR(100)    DEFAULT 'Nirmal',
    state               VARCHAR(100)    DEFAULT 'Telangana',

    -- Role & Status
    role                user_role       NOT NULL DEFAULT 'FARMER',
    -- MySQL: role ENUM('FARMER','STUDENT','CHILD','YOUTH','ADMIN') NOT NULL DEFAULT 'FARMER',
    status              account_status  NOT NULL DEFAULT 'PENDING_VERIFICATION',
    -- MySQL: status ENUM('ACTIVE','INACTIVE','PENDING_VERIFICATION','SUSPENDED') NOT NULL DEFAULT 'PENDING_VERIFICATION',

    -- Security
    email_verified      BOOLEAN         NOT NULL DEFAULT FALSE,
    verification_token  VARCHAR(255),
    token_expiry        TIMESTAMPTZ,
    last_login          TIMESTAMPTZ,
    failed_attempts     SMALLINT        NOT NULL DEFAULT 0,
    locked_until        TIMESTAMPTZ,

    -- Audit
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    created_by          UUID            REFERENCES users(id) ON DELETE SET NULL,

    -- Constraints
    CONSTRAINT chk_email_format CHECK (email ~* '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$'),
    CONSTRAINT chk_failed_attempts CHECK (failed_attempts >= 0 AND failed_attempts <= 10)
);

-- Indexes for common query patterns
CREATE INDEX idx_users_role        ON users(role);
CREATE INDEX idx_users_status      ON users(status);
CREATE INDEX idx_users_email       ON users(email);
CREATE INDEX idx_users_village     ON users(village);
CREATE INDEX idx_users_created_at  ON users(created_at DESC);

-- ─────────────────────────────────────────────────────────────
--  TABLE: village_history
--  Stores the encyclopedic history of Taamsha across eras
-- ─────────────────────────────────────────────────────────────
CREATE TABLE village_history (
    id              UUID            PRIMARY KEY DEFAULT gen_random_uuid(),

    -- Identification
    era             history_era     NOT NULL,
    -- MySQL: era ENUM('ANCIENT','MEDIEVAL','NIZAM_ERA','POST_INDEPENDENCE','TELANGANA_STATE','MODERN') NOT NULL,
    sort_order      SMALLINT        NOT NULL DEFAULT 0,   -- display sequence within era

    -- Content (Telugu primary, English secondary)
    title_te        VARCHAR(255)    NOT NULL,   -- Telugu title
    title_en        VARCHAR(255),               -- English title (optional)
    summary_te      TEXT            NOT NULL,   -- Telugu short summary (for cards)
    summary_en      TEXT,                       -- English short summary
    body_te         TEXT            NOT NULL,   -- Full Telugu article body (Markdown supported)
    body_en         TEXT,                       -- Full English body

    -- Media
    featured_image  VARCHAR(500),   -- S3/CDN URL
    image_caption   VARCHAR(500),

    -- Metadata
    approximate_year    VARCHAR(50),     -- e.g., "circa 1850", "1947", "pre-1000 CE"
    sources             TEXT,            -- Comma-separated references / elder interviews
    tags                TEXT[],          -- Array of searchable tags
    -- MySQL: tags JSON,

    -- Author & Status
    authored_by     UUID            REFERENCES users(id) ON DELETE SET NULL,
    status          content_status  NOT NULL DEFAULT 'DRAFT',
    -- MySQL: status ENUM('DRAFT','PUBLISHED','ARCHIVED') NOT NULL DEFAULT 'DRAFT',
    is_featured     BOOLEAN         NOT NULL DEFAULT FALSE,
    view_count      INTEGER         NOT NULL DEFAULT 0,

    -- Audit
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    published_at    TIMESTAMPTZ
);

CREATE INDEX idx_history_era        ON village_history(era);
CREATE INDEX idx_history_status     ON village_history(status);
CREATE INDEX idx_history_sort       ON village_history(era, sort_order);
CREATE INDEX idx_history_featured   ON village_history(is_featured) WHERE is_featured = TRUE;
-- Full-text search index on Telugu and English content
CREATE INDEX idx_history_fts        ON village_history
    USING GIN(to_tsvector('simple', COALESCE(title_te,'') || ' ' || COALESCE(summary_te,'')));

-- ─────────────────────────────────────────────────────────────
--  TABLE: encyclopedia_content
--  Core content table — categorized by the 4 user roles
-- ─────────────────────────────────────────────────────────────
CREATE TABLE encyclopedia_content (
    id              UUID            PRIMARY KEY DEFAULT gen_random_uuid(),

    -- Classification
    target_role     user_role       NOT NULL,
    -- MySQL: target_role ENUM('FARMER','STUDENT','CHILD','YOUTH','ADMIN') NOT NULL,
    category        content_category NOT NULL,
    -- MySQL: category ENUM(...all values...) NOT NULL,

    -- Hierarchical structure (supports parent → child content)
    parent_id       UUID            REFERENCES encyclopedia_content(id) ON DELETE CASCADE,
    sort_order      SMALLINT        NOT NULL DEFAULT 0,

    -- Content (Telugu primary)
    title_te        VARCHAR(255)    NOT NULL,
    title_en        VARCHAR(255),
    slug            VARCHAR(255)    NOT NULL UNIQUE,   -- URL-friendly identifier
    summary_te      TEXT            NOT NULL,
    summary_en      TEXT,
    body_te         TEXT            NOT NULL,           -- Markdown / rich HTML
    body_en         TEXT,

    -- Media & Resources
    featured_image  VARCHAR(500),
    video_url       VARCHAR(500),
    external_links  JSONB,
    -- MySQL: external_links JSON,
    -- Example: [{"label": "APMC Portal", "url": "https://..."}]

    attachments     JSONB,
    -- MySQL: attachments JSON,
    -- Example: [{"name": "soil_guide.pdf", "url": "...", "size_kb": 245}]

    -- Discoverability
    tags            TEXT[],
    -- MySQL: tags JSON,
    difficulty_level SMALLINT      CHECK (difficulty_level BETWEEN 1 AND 5),
    estimated_read_min SMALLINT,   -- estimated read time in minutes

    -- Engagement metrics
    view_count      INTEGER         NOT NULL DEFAULT 0,
    like_count      INTEGER         NOT NULL DEFAULT 0,
    bookmark_count  INTEGER         NOT NULL DEFAULT 0,
    is_featured     BOOLEAN         NOT NULL DEFAULT FALSE,
    is_pinned       BOOLEAN         NOT NULL DEFAULT FALSE,  -- always shown at top

    -- Authoring
    authored_by     UUID            REFERENCES users(id) ON DELETE SET NULL,
    reviewed_by     UUID            REFERENCES users(id) ON DELETE SET NULL,
    status          content_status  NOT NULL DEFAULT 'DRAFT',
    -- MySQL: status ENUM('DRAFT','PUBLISHED','ARCHIVED') NOT NULL DEFAULT 'DRAFT',

    -- SEO / Metadata
    meta_description VARCHAR(300),
    structured_data  JSONB,         -- JSON-LD for SEO

    -- Scheduling
    publish_at      TIMESTAMPTZ,    -- NULL = publish immediately on status change
    expire_at       TIMESTAMPTZ,    -- NULL = never expires

    -- Audit
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    published_at    TIMESTAMPTZ,

    -- Constraints
    CONSTRAINT chk_slug_format CHECK (slug ~ '^[a-z0-9-]+$'),
    CONSTRAINT chk_like_count  CHECK (like_count >= 0),
    CONSTRAINT chk_view_count  CHECK (view_count >= 0)
);

-- Core query indexes
CREATE INDEX idx_content_role         ON encyclopedia_content(target_role);
CREATE INDEX idx_content_category     ON encyclopedia_content(category);
CREATE INDEX idx_content_status       ON encyclopedia_content(status);
CREATE INDEX idx_content_role_cat     ON encyclopedia_content(target_role, category);
CREATE INDEX idx_content_parent       ON encyclopedia_content(parent_id);
CREATE INDEX idx_content_featured     ON encyclopedia_content(is_featured) WHERE is_featured = TRUE;
CREATE INDEX idx_content_pinned       ON encyclopedia_content(is_pinned, sort_order);
CREATE INDEX idx_content_published_at ON encyclopedia_content(published_at DESC);
CREATE INDEX idx_content_slug         ON encyclopedia_content(slug);
CREATE INDEX idx_content_tags         ON encyclopedia_content USING GIN(tags);
-- Full-text search
CREATE INDEX idx_content_fts          ON encyclopedia_content
    USING GIN(to_tsvector('simple', COALESCE(title_te,'') || ' ' || COALESCE(summary_te,'') || ' ' || COALESCE(body_te,'')));

-- ─────────────────────────────────────────────────────────────
--  TABLE: user_bookmarks
--  Many-to-many: users ↔ encyclopedia_content
-- ─────────────────────────────────────────────────────────────
CREATE TABLE user_bookmarks (
    user_id     UUID    NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    content_id  UUID    NOT NULL REFERENCES encyclopedia_content(id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, content_id)
);

-- ─────────────────────────────────────────────────────────────
--  TABLE: content_feedback
--  Likes + optional text feedback per content item
-- ─────────────────────────────────────────────────────────────
CREATE TABLE content_feedback (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    content_id  UUID        NOT NULL REFERENCES encyclopedia_content(id) ON DELETE CASCADE,
    user_id     UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    is_liked    BOOLEAN     NOT NULL DEFAULT FALSE,
    comment     TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (content_id, user_id)
);

CREATE INDEX idx_feedback_content ON content_feedback(content_id);
CREATE INDEX idx_feedback_user    ON content_feedback(user_id);

-- ─────────────────────────────────────────────────────────────
--  TRIGGER: auto-update updated_at columns
-- ─────────────────────────────────────────────────────────────
CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_users_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER trg_history_updated_at
    BEFORE UPDATE ON village_history
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER trg_content_updated_at
    BEFORE UPDATE ON encyclopedia_content
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ─────────────────────────────────────────────────────────────
--  SEED DATA: Default admin user
--  Password: Admin@Taamsha2025 (BCrypt hash below)
-- ─────────────────────────────────────────────────────────────
INSERT INTO users (username, email, password_hash, full_name, role, status, email_verified)
VALUES (
    'admin',
    'admin@taamsha.in',
    '$2a$12$Kn1Xq8ZmVk7JvB3RtLw9OeT5pMdCuA6YjHfGsWnIbXlQrDvEyUzP2',
    'Taamsha Admin',
    'ADMIN',
    'ACTIVE',
    TRUE
);

-- ─────────────────────────────────────────────────────────────
--  SEED DATA: Sample village history entries
-- ─────────────────────────────────────────────────────────────
INSERT INTO village_history (era, sort_order, title_te, title_en, summary_te, summary_en, body_te, approximate_year, status, is_featured)
VALUES
(
    'NIZAM_ERA', 1,
    'నిజాం పాలనలో తాంషా',
    'Taamsha Under Nizam Rule',
    'నిజాం పాలనా కాలంలో తాంషా గ్రామం వ్యవసాయంలో విశేషమైన అభివృద్ధిని సాధించింది.',
    'During the Nizam era, Taamsha village achieved significant agricultural development.',
    'హైదరాబాద్ నిజాం పాలనలో నిర్మల్ తాలూకాలో భాగమైన తాంషా గ్రామం పత్తి మరియు జొన్న సాగులో అగ్రభాగంలో నిలిచింది. ఆ కాలంలో నిర్మించిన నీటి పారుదల కాలువలు ఇప్పటికీ ఉపయోగపడుతున్నాయి.',
    'circa 1900-1948',
    'PUBLISHED',
    TRUE
),
(
    'TELANGANA_STATE', 2,
    'తెలంగాణ రాష్ట్రంలో నూతన అవకాశాలు',
    'New Opportunities in Telangana State',
    '2014లో తెలంగాణ రాష్ట్రం ఏర్పడిన తర్వాత తాంషా గ్రామం వేగంగా అభివృద్ధి చెందింది.',
    'After the formation of Telangana state in 2014, Taamsha village developed rapidly.',
    'తెలంగాణ రాష్ట్ర అవతరణతో రైతు బంధు, కళ్యాణ లక్ష్మీ, ఆసరా పెన్షన్ వంటి పథకాలు తాంషా గ్రామస్థుల జీవన స్థాయిని గణనీయంగా మెరుగుపరిచాయి. సత్వర నీటిపారుదల పనులు, రహదారుల అభివృద్ధి మరియు విద్యుత్ సౌకర్యాలు గ్రామాన్ని ఆధునిక యుగంలోకి తీసుకువెళ్ళాయి.',
    '2014-present',
    'PUBLISHED',
    FALSE
);
