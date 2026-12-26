INSERT INTO site_locales (locale_code, native_name, is_active, is_default, sort_order)
VALUES ('zh', '中文', TRUE, TRUE, 0),
       ('es', 'Español', TRUE, FALSE, 1),
       ('en', 'English', TRUE, FALSE, 2)
ON CONFLICT (locale_code) DO NOTHING;

-- Seed demo themes only when site_themes is empty
INSERT INTO site_themes (name, primary_color, neutral_color, radius)
SELECT v.name, v.primary_color, v.neutral_color, v.radius::site_theme_radius
FROM (VALUES ('默认中性', NULL, NULL, 'MEDIUM'),
             ('中国红', '#C8102E', '#78716C', 'MEDIUM'),
             ('青瓷净白', '#2E7D6F', NULL, 'MEDIUM'),
             ('学院靛蓝', '#2F4E8C', '#64748B', 'SMALL'))
         AS v(name, primary_color, neutral_color, radius)
WHERE NOT EXISTS (SELECT 1 FROM site_themes);


INSERT INTO site_configuration (id,
                                default_locale_code,
                                timezone,
                                show_header_school_name,
                                public_email,
                                public_phone,
                                address_line1,
                                address_line2,
                                city,
                                state_province,
                                postal_code,
                                country_code,
                                latitude,
                                longitude,
                                map_url,
                                logo,
                                active_theme_id)
VALUES (1,
        'zh',
        'Europe/Madrid',
        TRUE,
        'hello@demo-school.example.org',
        '+34 000 000 000',
        'Calle de la Brisa 18',
        'Edificio Norte, Planta 2',
        'Madrid',
        'Madrid',
        '28000',
        'ES',
        40.416775,
        -3.703790,
        NULL,
        NULL,
        (SELECT id FROM site_themes WHERE name = '默认中性' ORDER BY id LIMIT 1))
ON CONFLICT (id) DO NOTHING;

INSERT INTO site_configuration_translations (locale_code,
                                             school_name,
                                             tagline,
                                             footer_text,
                                             office_hours,
                                             meta_title,
                                             meta_description)
VALUES ('zh',
        '朗语社周末中文学校',
        '让孩子在异乡，也听得懂故乡的故事。',
        '演示站点 · 学校名称、地址与联系方式均为虚构数据',
        E'周六 10:00 – 14:00（学期内）\n周三 17:00 – 19:00（咨询接待）',
        '朗语社周末中文学校 · 虚构演示站点',
        '面向儿童与青少年的周末母语与多语言课程演示站点，提供分级小班、故事工坊与文化体验。'),
       ('es',
        'Escuela de Chino Langora',
        'Un lugar donde la lengua materna se vive cada semana.',
        'Sitio de demostración · Todos los datos de la escuela son ficticios',
        E'Sábados 10:00 – 14:00 (periodo lectivo)\nMiércoles 17:00 – 19:00 (secretaría)',
        'Escuela de Chino Langora · Sitio de demostración',
        'Sitio de demostración de escuela de idiomas de fin de semana para niños y jóvenes con grupos reducidos y talleres culturales.'),
       ('en',
        'Langora Weekend Chinese School',
        'Where heritage language stays alive, one weekend at a time.',
        'Demo site · All school details, contacts, and links are fictional',
        E'Saturdays 10:00 – 14:00 (term time)\nWednesdays 17:00 – 19:00 (office hours)',
        'Langora Weekend Chinese School · Demo Site',
        'Fictional demo weekend language school offering graded small-group programs, storytelling workshops, and cultural activities.')
ON CONFLICT (locale_code) DO NOTHING;

-- Seed demo social/contact links only site_links is empty
WITH should_seed AS (SELECT 1
                     WHERE NOT EXISTS (SELECT 1 FROM site_links)),
     ins_wechat AS (
         INSERT INTO site_links (platform, url, handle, qr_media_id, is_visible, sort_order)
             SELECT 'WECHAT', NULL, 'langora_demo_id', NULL, TRUE, 0
             FROM should_seed
             RETURNING id),
     ins_whatsapp AS (
         INSERT INTO site_links (platform, url, handle, qr_media_id, is_visible, sort_order)
             SELECT 'WHATSAPP', 'https://wa.me/34000000000', '+34 000 000 000', NULL, TRUE, 1
             FROM should_seed
             RETURNING id),
     ins_instagram AS (
         INSERT INTO site_links (platform, url, handle, qr_media_id, is_visible, sort_order)
             SELECT 'INSTAGRAM', 'https://www.instagram.com/langora.demo.school', '@langora.demo.school', NULL, TRUE, 2
             FROM should_seed
             RETURNING id),
     ins_youtube AS (
         INSERT INTO site_links (platform, url, handle, qr_media_id, is_visible, sort_order)
             SELECT 'YOUTUBE', 'https://www.youtube.com/@YuZhang-zb1ck', '@YuZhang-zb1ck', NULL, TRUE, 3
             FROM should_seed
             RETURNING id),
     ins_xiaohongshu AS (
         INSERT INTO site_links (platform, url, handle, qr_media_id, is_visible, sort_order)
             SELECT 'XIAOHONGSHU',
                    'https://www.xiaohongshu.com/user/profile/000000000000000000000000',
                    NULL,
                    NULL,
                    TRUE,
                    4
             FROM should_seed
             RETURNING id),
     ins_other AS (
         INSERT INTO site_links (platform, url, handle, qr_media_id, is_visible, sort_order)
             SELECT 'OTHER', 'https://calendarioescolar-es.es/', NULL, NULL, TRUE, 5
             FROM should_seed
             RETURNING id)
INSERT
INTO site_link_translations (site_link_id, locale_code, label)
SELECT ins_other.id, t.locale_code, t.label
FROM ins_other
         CROSS JOIN (VALUES ('zh', '家长校历'),
                            ('es', 'Calendario escolar'),
                            ('en', 'School Calendar')) AS t(locale_code, label);