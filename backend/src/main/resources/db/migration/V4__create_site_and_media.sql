CREATE TABLE site_locales
(
    locale_code VARCHAR(10) PRIMARY KEY,
    native_name VARCHAR(100) NOT NULL,
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
    is_default  BOOLEAN      NOT NULL DEFAULT FALSE,
    sort_order  SMALLINT     NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT ck_site_locales_code_not_blank
        CHECK (btrim(locale_code) != ''),
    CONSTRAINT ck_site_locales_native_name_not_blank
        CHECK (btrim(native_name) != ''),
    CONSTRAINT ck_site_locales_sort_order_non_negative
        CHECK (sort_order >= 0),
    CONSTRAINT ck_site_locales_default_is_active
        CHECK (NOT is_default OR is_active)
);

CREATE UNIQUE INDEX uq_site_locales_default
    ON site_locales (is_default)
    WHERE is_default;

CREATE TABLE media_assets
(
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    storage_key TEXT         NOT NULL,
    filename    VARCHAR(255) NOT NULL,
    mime_type   VARCHAR(128) NOT NULL,
    file_size   BIGINT       NOT NULL,
    width       INTEGER               DEFAULT NULL,
    height      INTEGER               DEFAULT NULL,
    uploaded_by BIGINT       NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_media_assets_storage_key
        UNIQUE (storage_key),
    CONSTRAINT ck_media_assets_storage_key_not_blank
        CHECK (btrim(storage_key) != ''),
    CONSTRAINT ck_media_assets_filename_not_blank
        CHECK (btrim(filename) != ''),
    CONSTRAINT ck_media_assets_mime_type_not_blank
        CHECK (btrim(mime_type) != ''),
    CONSTRAINT ck_media_assets_file_size_non_negative
        CHECK (file_size >= 0),
    CONSTRAINT ck_media_assets_width_positive
        CHECK (width IS NULL OR width > 0),
    CONSTRAINT ck_media_assets_height_positive
        CHECK (height IS NULL OR height > 0),
    CONSTRAINT fk_media_assets_uploaded_by
        FOREIGN KEY (uploaded_by)
            REFERENCES admin_users (id)
            ON DELETE RESTRICT
);

CREATE INDEX idx_media_assets_uploaded_by_created_at
    ON media_assets (uploaded_by, created_at DESC);

CREATE TABLE media_asset_translations
(
    media_asset_id BIGINT      NOT NULL,
    locale_code    VARCHAR(10) NOT NULL,
    alt_text       VARCHAR(300)         DEFAULT NULL,
    caption        TEXT                 DEFAULT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_media_asset_translations
        PRIMARY KEY (media_asset_id, locale_code),
    CONSTRAINT fk_media_asset_translations_media_asset
        FOREIGN KEY (media_asset_id)
            REFERENCES media_assets (id)
            ON DELETE CASCADE,
    CONSTRAINT fk_media_asset_translations_locale
        FOREIGN KEY (locale_code)
            REFERENCES site_locales (locale_code)
            ON DELETE RESTRICT
);

CREATE TYPE site_theme_radius AS ENUM (
    'NONE',
    'SMALL',
    'MEDIUM',
    'LARGE'
    );

CREATE TABLE site_themes
(
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name          VARCHAR(80)       NOT NULL,
    primary_color CHAR(7)                    DEFAULT NULL,
    neutral_color CHAR(7)                    DEFAULT NULL,
    radius        site_theme_radius NOT NULL DEFAULT 'MEDIUM',
    created_at    TIMESTAMPTZ       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMPTZ       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version       BIGINT            NOT NULL DEFAULT 0,

    CONSTRAINT ck_site_themes_name_not_blank
        CHECK (btrim(name) != ''),
    CONSTRAINT ck_site_themes_primary_color_hex
        CHECK (primary_color IS NULL OR primary_color ~ '^#[0-9A-F]{6}$'),
    CONSTRAINT ck_site_themes_neutral_color_hex
        CHECK (neutral_color IS NULL OR neutral_color ~ '^#[0-9A-F]{6}$')
);

CREATE TABLE site_configuration
(
    id                      SMALLINT PRIMARY KEY  DEFAULT 1,
    default_locale_code     VARCHAR(10)  NOT NULL,
    timezone                VARCHAR(32)  NOT NULL,
    show_header_school_name BOOLEAN      NOT NULL DEFAULT TRUE,
    public_email            VARCHAR(255) NOT NULL,
    public_phone            VARCHAR(25)  NOT NULL,
    address_line1           VARCHAR(255) NOT NULL,
    address_line2           VARCHAR(255)          DEFAULT NULL,
    city                    VARCHAR(100) NOT NULL,
    state_province          VARCHAR(100)          DEFAULT NULL,
    postal_code             VARCHAR(30)           DEFAULT NULL,
    country_code            CHAR(2)      NOT NULL,
    latitude                NUMERIC(9, 6)         DEFAULT NULL,
    longitude               NUMERIC(9, 6)         DEFAULT NULL,
    map_url                 TEXT                  DEFAULT NULL,
    logo                    BIGINT                DEFAULT NULL,
    active_theme_id         BIGINT                DEFAULT NULL,
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version                 BIGINT       NOT NULL DEFAULT 0,

    CONSTRAINT ck_site_configuration_singleton
        CHECK (id = 1),
    CONSTRAINT ck_site_configuration_timezone_not_blank
        CHECK (btrim(timezone) != ''),
    CONSTRAINT ck_site_configuration_public_email_not_blank
        CHECK (btrim(public_email) != ''),
    CONSTRAINT ck_site_configuration_public_phone_not_blank
        CHECK (btrim(public_phone) != ''),
    CONSTRAINT ck_site_configuration_coordinates_pair
        CHECK ((latitude IS NULL) = (longitude IS NULL)),
    CONSTRAINT ck_site_configuration_latitude_range
        CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_site_configuration_longitude_range
        CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180),
    CONSTRAINT ck_site_configuration_map_url_https
        CHECK (map_url IS NULL OR map_url ~ '^https://'),
    CONSTRAINT fk_site_configuration_default_locale
        FOREIGN KEY (default_locale_code)
            REFERENCES site_locales (locale_code)
            ON DELETE RESTRICT,
    CONSTRAINT fk_site_configuration_logo
        FOREIGN KEY (logo)
            REFERENCES media_assets (id)
            ON DELETE SET NULL,
    CONSTRAINT fk_site_configuration_active_theme
        FOREIGN KEY (active_theme_id)
            REFERENCES site_themes (id)
            ON DELETE SET NULL,
    CONSTRAINT fk_site_configuration_country
        FOREIGN KEY (country_code)
            REFERENCES countries (code)
            ON DELETE RESTRICT
);

CREATE TABLE site_configuration_translations
(
    locale_code      VARCHAR(10) PRIMARY KEY,
    school_name      VARCHAR(255) NOT NULL,
    tagline          VARCHAR(200)          DEFAULT NULL,
    footer_text      VARCHAR(200)          DEFAULT NULL,
    office_hours     VARCHAR(200)          DEFAULT NULL,
    meta_title       VARCHAR(200)          DEFAULT NULL,
    meta_description VARCHAR(300)          DEFAULT NULL,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version          BIGINT       NOT NULL DEFAULT 0,

    CONSTRAINT ck_site_configuration_translations_school_name_not_blank
        CHECK (btrim(school_name) != ''),
    CONSTRAINT ck_site_configuration_translations_tagline_not_blank
        CHECK (tagline IS NULL OR btrim(tagline) != ''),
    CONSTRAINT ck_site_configuration_translations_footer_text_not_blank
        CHECK (footer_text IS NULL OR btrim(footer_text) != ''),
    CONSTRAINT ck_site_configuration_translations_office_hours_not_blank
        CHECK (office_hours IS NULL OR btrim(office_hours) != ''),
    CONSTRAINT ck_site_configuration_translations_meta_title_not_blank
        CHECK (meta_title IS NULL OR btrim(meta_title) != ''),
    CONSTRAINT ck_site_configuration_translations_meta_description_not_blank
        CHECK (meta_description IS NULL OR btrim(meta_description) != ''),
    CONSTRAINT fk_site_configuration_translations_locale
        FOREIGN KEY (locale_code)
            REFERENCES site_locales (locale_code)
            ON DELETE RESTRICT
);

CREATE TYPE site_link_platform AS ENUM (
    'WHATSAPP',
    'TELEGRAM',
    'FACEBOOK',
    'INSTAGRAM',
    'YOUTUBE',
    'TIKTOK',
    'WECHAT',
    'XIAOHONGSHU',
    'DOUYIN',
    'LINE',
    'KAKAOTALK',
    'VK',
    'WEBSITE',
    'OTHER'
    );

CREATE TABLE site_links
(
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    platform    site_link_platform NOT NULL,
    url         TEXT                        DEFAULT NULL,
    handle      VARCHAR(100)                DEFAULT NULL,
    qr_media_id BIGINT                      DEFAULT NULL,
    is_visible  BOOLEAN            NOT NULL DEFAULT TRUE,
    sort_order  SMALLINT           NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_site_links_qr_media
        FOREIGN KEY (qr_media_id)
            REFERENCES media_assets (id)
            ON DELETE RESTRICT,
    CONSTRAINT ck_site_links_url_https
        CHECK (url IS NULL OR url ~ '^https://'),
    CONSTRAINT ck_site_links_handle_not_blank
        CHECK (handle IS NULL OR btrim(handle) != ''),
    CONSTRAINT ck_site_links_reachable
        CHECK (url IS NOT NULL OR handle IS NOT NULL OR qr_media_id IS NOT NULL),
    CONSTRAINT ck_site_links_sort_order_non_negative
        CHECK (sort_order >= 0)
);

CREATE INDEX idx_site_links_visible_order
    ON site_links (sort_order, id)
    WHERE is_visible;

CREATE TABLE site_link_translations
(
    site_link_id BIGINT      NOT NULL,
    locale_code  VARCHAR(10) NOT NULL,
    label        VARCHAR(80) NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_site_link_translations
        PRIMARY KEY (site_link_id, locale_code),
    CONSTRAINT fk_site_link_translations_link
        FOREIGN KEY (site_link_id)
            REFERENCES site_links (id)
            ON DELETE CASCADE,
    CONSTRAINT fk_site_link_translations_locale
        FOREIGN KEY (locale_code)
            REFERENCES site_locales (locale_code)
            ON DELETE RESTRICT,
    CONSTRAINT ck_site_link_translations_label_not_blank
        CHECK (btrim(label) != '')
);

COMMENT ON TABLE site_themes IS 'Reusable public site theme presets/configurations. / 可复用的公网站点主题配置。';
COMMENT ON COLUMN site_themes.primary_color IS 'Optional uppercase #RRGGBB brand primary seed; NULL uses neutral primary. / 可选大写 #RRGGBB 品牌主色种子；NULL 表示中性主色。';
COMMENT ON COLUMN site_themes.neutral_color IS 'Optional uppercase #RRGGBB neutral surface tint seed; NULL uses pure neutral. / 可选大写 #RRGGBB 中性底色倾向种子；NULL 表示纯中性。';
COMMENT ON COLUMN site_themes.radius IS 'Semantic border radius scale mapped by frontend (NONE|SMALL|MEDIUM|LARGE). / 前端映射的语义圆角档位（NONE|SMALL|MEDIUM|LARGE）。';
COMMENT ON COLUMN site_configuration.show_header_school_name IS 'Whether to render school_name next to the logo in the site header. / 页头 Logo 旁是否显示校名。';
COMMENT ON COLUMN site_configuration.active_theme_id IS 'Currently active public site theme; NULL falls back to frontend default neutral theme. / 当前生效的公网主题；NULL 时回退至前端默认中性主题。';
COMMENT ON COLUMN site_configuration.address_line1 IS 'Street name and number. / 街道名与门牌号。';
COMMENT ON COLUMN site_configuration.address_line2 IS 'Apartment, unit, floor, building. / 公寓、单元、楼层、楼栋。';
COMMENT ON COLUMN site_configuration.city IS 'City or locality. / 城市或地区。';
COMMENT ON COLUMN site_configuration.state_province IS 'State, province or region. / 州、省或地区。';
COMMENT ON COLUMN site_configuration.postal_code IS 'Postal or ZIP code. / 邮政编码。';
COMMENT ON COLUMN site_configuration.country_code IS 'ISO 3166-1 alpha-2, references countries.code. / ISO 3166-1 两字母代码，引用 countries.code。';
COMMENT ON COLUMN site_configuration.latitude IS 'Optional WGS-84 latitude for OSM embed map. / 可选 WGS-84 纬度，用于点击加载 OSM 地图。';
COMMENT ON COLUMN site_configuration.longitude IS 'Optional WGS-84 longitude for OSM embed map. / 可选 WGS-84 经度，用于点击加载 OSM 地图。';
COMMENT ON COLUMN site_configuration.map_url IS 'Optional custom https:// map URL overriding auto-generated OSM link. / 可选自定义 https:// 地图外链，覆盖自动生成的 OSM 链接。';
COMMENT ON COLUMN site_configuration_translations.tagline IS 'Short school motto (max 200 chars). / 学校简短标语（最多 200 字）。';
COMMENT ON COLUMN site_configuration_translations.footer_text IS 'Optional free-form footer note without copyright symbol (max 200 chars). / 可选页脚附加说明，不含 ©（最多 200 字）。';
COMMENT ON COLUMN site_configuration_translations.office_hours IS 'Short multi-line school/office hours in local time (max 200 chars, <= 4 lines). / 简短上课或接待时间，当地时间（最多 200 字，建议不超过 4 行）。';
COMMENT ON COLUMN site_configuration_translations.meta_title IS 'Optional locale-specific SEO <title> override (max 200 chars). / 可选按语言覆盖的站点默认 SEO 标题（最多 200 字）。';
COMMENT ON COLUMN site_configuration_translations.meta_description IS 'Optional locale-specific SEO meta description (max 300 chars). / 可选按语言覆盖的站点默认 SEO 描述（最多 300 字）。';
COMMENT ON TABLE site_links IS 'School social and contact channels displayed in the site footer. / 页脚展示的学校社交与联络渠道。';