-- Seed demo content categories only content_categories is empty
WITH should_seed AS (SELECT 1
                     WHERE NOT EXISTS (SELECT 1
                                       FROM content_categories)),
     ins_notices AS (
         INSERT INTO content_categories (sort_order, is_active)
             SELECT 0, TRUE
             FROM should_seed
             RETURNING id),
     ins_events AS (
         INSERT INTO content_categories (sort_order, is_active)
             SELECT 1, TRUE
             FROM should_seed
             RETURNING id),
     ins_academic AS (
         INSERT INTO content_categories (sort_order, is_active)
             SELECT 2, TRUE
             FROM should_seed
             RETURNING id)
INSERT
INTO content_category_translations (category_id, locale_code, name, slug, description)
SELECT ins_notices.id, t.locale_code, t.name, t.slug, t.description
FROM ins_notices
         CROSS JOIN (VALUES ('zh', '校园通知', 'school-notices', '学期安排、到校常规、注册与放假提醒'),
                            ('es', 'Avisos del centro', 'avisos-del-centro',
                             'Calendario escolar, normas de asistencia, matrículas y festivos'),
                            ('en', 'School Notices', 'school-notices',
                             'Term schedules, arrival rules, enrollment, and holiday reminders'))
    AS t(locale_code, name, slug, description)
UNION ALL
SELECT ins_events.id, t.locale_code, t.name, t.slug, t.description
FROM ins_events
         CROSS JOIN (VALUES ('zh', '文化与活动', 'campus-events', '节庆亲子活动、结业典礼与夏令营汇报'),
                            ('es', 'Cultura y eventos', 'cultura-y-eventos',
                             'Celebraciones familiares, ceremonias de cierre y campamentos'),
                            ('en', 'Campus Events', 'campus-events',
                             'Cultural celebrations, end-of-term ceremonies, and camp showcases'))
    AS t(locale_code, name, slug, description)
UNION ALL
SELECT ins_academic.id, t.locale_code, t.name, t.slug, t.description
FROM ins_academic
         CROSS JOIN (VALUES ('zh', '教学与考级', 'academic-updates', '分班说明、语言水平测试成果与教材提醒'),
                            ('es', 'Enseñanza y exámenes', 'ensenanza-y-examenes',
                             'Agrupación por nivel, resultados de exámenes y materiales'),
                            ('en', 'Academics and Exams', 'academic-updates',
                             'Placement updates, proficiency exam results, and textbook guidance'))
    AS t(locale_code, name, slug, description);

-- Seed demo articles only articles is empty and a SUPER_ADMIN exists
WITH should_seed AS (SELECT 1 WHERE NOT EXISTS (SELECT 1 FROM articles)),
     seed_author AS (SELECT id
                     FROM admin_users
                     WHERE role = 'SUPER_ADMIN'
                     ORDER BY id
                     LIMIT 1),
     cat_notices AS (SELECT category_id
                     FROM content_category_translations
                     WHERE locale_code = 'zh'
                       AND slug = 'school-notices'
                     LIMIT 1),
     cat_events AS (SELECT category_id
                    FROM content_category_translations
                    WHERE locale_code = 'zh'
                      AND slug = 'campus-events'
                    LIMIT 1),
     cat_academic AS (SELECT category_id
                      FROM content_category_translations
                      WHERE locale_code = 'zh'
                        AND slug = 'academic-updates'
                      LIMIT 1),
     -- Article 1: Published in all 3 locales (Campus arrival & rules)
     ins_art_1 AS (
         INSERT INTO articles (category_id, cover_media_id, status, author_id, published_by, published_at)
             SELECT (SELECT category_id FROM cat_notices),
                    NULL,
                    'PUBLISHED',
                    seed_author.id,
                    seed_author.id,
                    CURRENT_TIMESTAMP - INTERVAL '14 days'
             FROM should_seed
                      CROSS JOIN seed_author
             RETURNING id),
     -- Article 2: Published in all 3 locales (HSK & textbook notice)
     ins_art_2 AS (
         INSERT INTO articles (category_id, cover_media_id, status, author_id, published_by, published_at)
             SELECT (SELECT category_id FROM cat_academic),
                    NULL,
                    'PUBLISHED',
                    seed_author.id,
                    seed_author.id,
                    CURRENT_TIMESTAMP - INTERVAL '7 days'
             FROM should_seed
                      CROSS JOIN seed_author
             RETURNING id),
     -- Article 3: Published in zh + es only (intentionally missing en to test locale fallback)
     ins_art_3 AS (
         INSERT INTO articles (category_id, cover_media_id, status, author_id, published_by, published_at)
             SELECT (SELECT category_id FROM cat_events),
                    NULL,
                    'PUBLISHED',
                    seed_author.id,
                    seed_author.id,
                    CURRENT_TIMESTAMP - INTERVAL '2 days'
             FROM should_seed
                      CROSS JOIN seed_author
             RETURNING id),
     -- Article 4: DRAFT (must never appear in public endpoints)
     ins_art_4 AS (
         INSERT INTO articles (category_id, cover_media_id, status, author_id, published_by, published_at)
             SELECT (SELECT category_id FROM cat_events),
                    NULL,
                    'DRAFT',
                    seed_author.id,
                    NULL,
                    NULL
             FROM should_seed
                      CROSS JOIN seed_author
             RETURNING id)
INSERT
INTO article_translations (article_id, locale_code, slug, title, excerpt, content, meta_title, meta_description)
SELECT ins_art_1.id,
       t.locale_code,
       t.slug,
       t.title,
       t.excerpt,
       t.content,
       t.meta_title,
       t.meta_description
FROM ins_art_1
         CROSS JOIN (VALUES ('zh',
                             'saturday-arrival-and-campus-rules',
                             '新学期周六到校须知与校园常规提醒',
                             '常规行课跟随本地公立学校校历，每周六 10:00 至 14:00 上课。请家长提前查看入校、物品与无手机约定。',
                             '<h2>一、按时到校与校历规则</h2><p>学校校历与假期跟随本地公立学校安排，凡周六不在法定假期内均照常上课。周六校门于 10:00 关闭，若因特殊情况迟到，请向值班老师说明原因后入校。</p><h2>二、携带物品</h2><p><strong>学习用品：</strong>课本、作业本、笔记本、文具、胶棒、橡皮及老师布置的补充资料。</p><p><strong>生活用品：</strong>足够的饮用水、面包或小点心、纸巾与湿巾。</p><h2>三、无电子产品校园</h2><p>在校期间禁止携带手机及其他电子产品。如确需联系家长，请通过值班人员或班主任协助。</p><h2>四、课间运动与阅读</h2><p>课间操场开放球类、跳绳与棋类器材借用，学校同时提供课外读物，鼓励孩子们强身健体、快乐交流。</p>',
                             '新学期周六到校须知与校园常规',
                             '周六 10:00 至 14:00 到校规则、学习与生活用品清单、无电子产品约定及课间活动说明。'),
                            ('es',
                             'normas-llegada-y-convivencia-sabados',
                             'Aviso de inicio de curso: llegada y normas de los sábados',
                             'El calendario sigue los festivos de los colegios públicos locales, con clases los sábados de 10:00 a 14:00.',
                             '<h2>1. Puntualidad y calendario</h2><p>Nuestro calendario escolar sigue el de los centros públicos locales: si el sábado no coincide con vacaciones o festivo, hay clase con normalidad. La puerta se cierra a las 10:00 y cualquier retraso deberá justificarse ante el profesorado de guardia.</p><h2>2. Material necesario</h2><p><strong>Material escolar:</strong> libros de texto, cuadernos, estuche, pegamento en barra, goma y fichas indicadas por cada docente.</p><p><strong>Almuerzo y aseo:</strong> agua suficiente, bocadillo o merienda ligera, pañuelos y toallitas.</p><h2>3. Centro sin dispositivos electrónicos</h2><p>No se permite traer teléfonos móviles ni otros dispositivos electrónicos. Para comunicarse con las familias está disponible el equipo de guardia o el tutor.</p><h2>4. Recreos activos y lectura</h2><p>Durante los descansos hay material deportivo (balones, comba, juegos de mesa) y libros de lectura en el patio y la sala común.</p>',
                             'Llegada y normas de los sábados',
                             'Horario de sábados de 10:00 a 14:00, lista de material, política sin móviles y actividades de recreo.'),
                            ('en',
                             'saturday-arrival-and-campus-rules',
                             'Saturday Arrival Guide and Campus Rules',
                             'Term dates follow local public school holidays with classes every non-holiday Saturday from 10:00 to 14:00.',
                             '<h2>1. Punctuality and Term Calendar</h2><p>Our calendar follows the local public school schedule: whenever a Saturday falls outside a school holiday, classes run as usual. Gates close at 10:00, and late arrivals should check in with the staff member on duty.</p><h2>2. What to Bring</h2><p><strong>Study supplies:</strong> textbooks, workbooks, notebooks, stationery, glue stick, eraser, and any extra sheets assigned by teachers.</p><p><strong>Personal items:</strong> plenty of water, a snack or sandwich, tissues, and wet wipes.</p><h2>3. Device-Free Campus</h2><p>Mobile phones and other electronic devices are not permitted at school. If a student needs to reach a parent, our duty staff or homeroom teacher will gladly help.</p><h2>4. Active Breaks and Reading</h2><p>Sports equipment, jump ropes, board games, and extra reading books are available during breaks so students can stay active and build friendships.</p>',
                             'Saturday Arrival Guide and Campus Rules',
                             'Saturday 10:00–14:00 arrival rules, packing checklist, device-free campus policy, and break activities.'))
    AS t(locale_code, slug, title, excerpt, content, meta_title, meta_description)
UNION ALL
SELECT ins_art_2.id,
       t.locale_code,
       t.slug,
       t.title,
       t.excerpt,
       t.content,
       t.meta_title,
       t.meta_description
FROM ins_art_2
         CROSS JOIN (VALUES ('zh',
                             'hsk-results-and-textbook-reminder',
                             '本学期汉语水平测试成果喜报与正规教材选用提醒',
                             '祝贺同学们在官方汉语水平测试与口语考试中全员顺利通过，并提醒家长关注新旧教材过渡期版本选择。',
                             '<h2>考试成果回顾</h2><p>在上一次汉语水平测试（HSK 及口语）中，我校多名不同年龄段的学员集体赴考，全部顺利通过并取得优异成绩，相关官方证书与成绩单将于结业典礼统一颁发。</p><h2>正规教材选用提醒</h2><p>目前考试体系正处于新旧版本过渡期，部分级别的新版官方教材仍在陆续出版中。请家长以学校教研组通知的版本为准，切勿轻信非官方渠道推荐的山寨套装，以免耽误孩子备考节奏。</p>',
                             '汉语水平测试喜报与教材选用提醒',
                             '回顾学员官方汉语水平测试成绩，并提醒家长在教材过渡期选择正规官方版本。'),
                            ('es',
                             'resultados-hsk-y-aviso-de-manuales',
                             'Resultados de exámenes oficiales HSK y aviso sobre manuales',
                             'Enhorabuena a todo el alumnado aprobado en las últimas pruebas oficiales y recomendaciones para elegir libros válidos.',
                             '<h2>Resultados destacados</h2><p>En la última convocatoria oficial de exámenes de nivel de chino (HSK y prueba oral), todo el alumnado participante superó la prueba con excelentes calificaciones. Los certificados oficiales se entregarán durante la ceremonia de fin de curso.</p><h2>Aviso sobre ediciones de libros</h2><p>Durante el periodo de transición entre versiones del temario, algunos niveles superiores aún no cuentan con la nueva edición oficial. Recomendamos confirmar siempre el manual con el centro antes de comprar lotes en línea.</p>',
                             'Resultados HSK y aviso sobre manuales',
                             'Resumen de los últimos resultados oficiales de nivel de chino y recomendaciones sobre libros de texto.'),
                            ('en',
                             'hsk-results-and-textbook-reminder',
                             'Proficiency Exam Results and Official Textbook Reminder',
                             'Congratulations to every student who passed the latest official exam session, plus a quick note on choosing official textbooks.',
                             '<h2>Exam Highlights</h2><p>Students across multiple age groups represented our school at the latest official Chinese proficiency and speaking exams, with all candidates passing with strong results. Official certificates and score reports will be presented at the end-of-term ceremony.</p><h2>Textbook Transition Notice</h2><p>As updated exam syllabus editions are being released gradually, please double-check with our academic office before purchasing complete book sets online so students use approved editions for each level.</p>',
                             'Exam Results and Textbook Reminder',
                             'Celebration of student proficiency exam outcomes and guidance on selecting approved study editions.'))
    AS t(locale_code, slug, title, excerpt, content, meta_title, meta_description)
UNION ALL
SELECT ins_art_3.id,
       t.locale_code,
       t.slug,
       t.title,
       t.excerpt,
       t.content,
       t.meta_title,
       t.meta_description
FROM ins_art_3
         CROSS JOIN (VALUES ('zh',
                             'mid-autumn-and-term-closing-ceremony',
                             '中秋亲子活动暨学期结业典礼安排预告',
                             '邀请家长走进校园共同参与节日互动，并在学期最后一天见证综合评估反馈、优秀表彰与颁证时刻。',
                             '<h2>中秋亲子文化时光</h2><p>值此传统佳节之际，学校将在周六下午安排温馨的节日故事会与亲子互动环节，欢迎家长抽空到校陪伴孩子感受传统文化氛围。</p><h2>学期最后一天安排</h2><p>第一、二节课进行班级总结、试卷讲评与假期作业布置，第三、四节课举行结业典礼，颁发荣誉证书、奖品与官方水平测试证书。</p>',
                             '中秋亲子活动与结业典礼预告',
                             '周六中秋亲子互动与学期末结业典礼、表彰颁证的时间流程预告。'),
                            ('es',
                             'encuentro-otono-y-ceremonia-cierre',
                             'Encuentro familiar de otoño y ceremonia de fin de curso',
                             'Invitamos a las familias a participar en las actividades culturales y acompañar al alumnado en la entrega de diplomas.',
                             '<h2>Actividad cultural en familia</h2><p>Con motivo de la festividad tradicional de otoño, celebraremos una sesión especial de relatos y actividades participativas en el horario del sábado.</p><h2>Último día del trimestre</h2><p>Las dos primeras clases se dedicarán al repaso general y tareas de vacaciones, y las dos últimas a la ceremonia de cierre con entrega de diplomas, premios y certificados oficiales.</p>',
                             'Encuentro cultural y cierre de curso',
                             'Programa del encuentro familiar cultural y la ceremonia de fin de trimestre.'))
    AS t(locale_code, slug, title, excerpt, content, meta_title, meta_description)
UNION ALL
SELECT ins_art_4.id,
       t.locale_code,
       t.slug,
       t.title,
       t.excerpt,
       t.content,
       t.meta_title,
       t.meta_description
FROM ins_art_4
         CROSS JOIN (VALUES ('zh',
                             'summer-camp-draft-plan',
                             '【草稿】下季暑期双语夏令营筹备草案',
                             '内部草稿，用于验证公网列表与详情接口绝不会返回未发布内容。',
                             '<p>本篇为内部筹备草稿，正式日期与名额待教务确认后发布。</p>',
                             NULL,
                             NULL),
                            ('es',
                             'borrador-campamento-verano',
                             '[Borrador] Planificación del próximo campamento de verano',
                             'Borrador interno para verificar el filtrado de artículos no publicados.',
                             '<p>Este borrador no debe aparecer nunca en las rutas públicas.</p>',
                             NULL,
                             NULL),
                            ('en',
                             'summer-camp-draft-plan',
                             '[Draft] Next Season Summer Camp Planning Notes',
                             'Internal draft used to verify public endpoints exclude unpublished articles.',
                             '<p>This draft article must remain hidden from public queries.</p>',
                             NULL,
                             NULL))
    AS t(locale_code, slug, title, excerpt, content, meta_title, meta_description);

-- Seed demo programs only programs is empty and a SUPER_ADMIN exists
WITH should_seed AS (SELECT 1 WHERE NOT EXISTS (SELECT 1 FROM programs)),
     seed_author AS (SELECT id
                     FROM admin_users
                     WHERE role = 'SUPER_ADMIN'
                     ORDER BY id
                     LIMIT 1),
     ins_prog_1 AS (
         INSERT INTO programs (cover_media_id, status, sort_order, author_id, published_by, published_at)
             SELECT NULL, 'PUBLISHED', 0, seed_author.id, seed_author.id, CURRENT_TIMESTAMP - INTERVAL '25 days'
             FROM should_seed
                      CROSS JOIN seed_author
             RETURNING id),
     ins_prog_2 AS (
         INSERT INTO programs (cover_media_id, status, sort_order, author_id, published_by, published_at)
             SELECT NULL, 'PUBLISHED', 1, seed_author.id, seed_author.id, CURRENT_TIMESTAMP - INTERVAL '18 days'
             FROM should_seed
                      CROSS JOIN seed_author
             RETURNING id),
     -- Program 3: Published in zh + es only (intentionally missing en to test locale fallback)
     ins_prog_3 AS (
         INSERT INTO programs (cover_media_id, status, sort_order, author_id, published_by, published_at)
             SELECT NULL, 'PUBLISHED', 2, seed_author.id, seed_author.id, CURRENT_TIMESTAMP - INTERVAL '10 days'
             FROM should_seed
                      CROSS JOIN seed_author
             RETURNING id)
INSERT
INTO program_translations (program_id, locale_code, slug, title, summary, content, meta_title, meta_description)
SELECT ins_prog_1.id,
       t.locale_code,
       t.slug,
       t.title,
       t.summary,
       t.content,
       t.meta_title,
       t.meta_description
FROM ins_prog_1
         CROSS JOIN (VALUES ('zh',
                             'weekend-graded-chinese-program',
                             '周末分级中文项目（1–5 年级）',
                             '按实际中文水平而非仅按年龄科学分班，周六四节课循序渐进提升听说读写与文化素养。',
                             '<h2>分班与校历原则</h2><p>原则上招收年满 6 周岁及以上适龄儿童（特殊情况可联系教务沟通评估）。1 至 5 年级依据学生实际听说读写水平动态分班。全年学期与假期跟随本地公立学校校历，凡周六不在假期内均正常上课。</p><h2>周六作息时间表</h2><table><thead><tr><th>节次</th><th>时间</th><th>备注</th></tr></thead><tbody><tr><td>第一节</td><td>10:00 – 10:45</td><td>45 分钟</td></tr><tr><td>课间休息</td><td>10:45 – 11:00</td><td>15 分钟</td></tr><tr><td>第二节</td><td>11:00 – 11:45</td><td>45 分钟</td></tr><tr><td>大课间</td><td>11:45 – 12:15</td><td>30 分钟（点心与操场活动）</td></tr><tr><td>第三节</td><td>12:15 – 13:00</td><td>45 分钟</td></tr><tr><td>课间休息</td><td>13:00 – 13:15</td><td>15 分钟</td></tr><tr><td>第四节</td><td>13:15 – 14:00</td><td>45 分钟</td></tr></tbody></table><h2>收费标准与家庭优惠</h2><p>常规学期收费：<strong>280 欧元 / 学生 / 学期</strong>。</p><p>家庭优惠：<strong>三个或三个以上同父母的孩子报名，仅收两个孩子的费用。</strong></p>',
                             '周末分级中文项目（1–5 年级）',
                             '按实际水平分班的 1–5 年级周末中文课程，含周六四节作息时间表、公立校历同步规则与家庭优惠说明。'),
                            ('es',
                             'programa-chino-por-niveles',
                             'Programa de chino por niveles (cursos 1.º a 5.º)',
                             'Agrupación según el nivel real de idioma y no solo por edad, los sábados de 10:00 a 14:00.',
                             '<h2>Criterio de nivel y calendario</h2><p>Se admiten alumnos a partir de 6 años cumplidos (casos especiales se valoran con secretaría). Los cursos de 1.º a 5.º se asignan según la competencia real en chino. El calendario y los festivos siguen los de los colegios públicos locales: si el sábado no es festivo, se mantiene la clase.</p><h2>Horario de los sábados</h2><table><thead><tr><th>Sesión</th><th>Horario</th><th>Detalle</th></tr></thead><tbody><tr><td>1.ª clase</td><td>10:00 – 10:45</td><td>45 min</td></tr><tr><td>Descanso</td><td>10:45 – 11:00</td><td>15 min</td></tr><tr><td>2.ª clase</td><td>11:00 – 11:45</td><td>45 min</td></tr><tr><td>Recreo largo</td><td>11:45 – 12:15</td><td>30 min (almuerzo y patio)</td></tr><tr><td>3.ª clase</td><td>12:15 – 13:00</td><td>45 min</td></tr><tr><td>Descanso</td><td>13:00 – 13:15</td><td>15 min</td></tr><tr><td>4.ª clase</td><td>13:15 – 14:00</td><td>45 min</td></tr></tbody></table><h2>Cuota y descuento familiar</h2><p>Tarifa trimestral de referencia: <strong>280 € / alumno / periodo</strong>.</p><p>Descuento para familias: <strong>con tres o más hermanos del mismo núcleo familiar, abonan solo dos plazas.</strong></p>',
                             'Programa de chino por niveles (1.º a 5.º)',
                             'Clases de chino los sábados por nivel real, horario de cuatro sesiones y descuento familiar.'),
                            ('en',
                             'weekend-graded-chinese-program',
                             'Weekend Graded Chinese Program (Levels 1–5)',
                             'Students are placed by actual language proficiency rather than age alone, every non-holiday Saturday.',
                             '<h2>Placement and Calendar</h2><p>Enrollment generally starts at age 6 and above, with flexible review for special cases. Levels 1 through 5 are grouped by real listening, speaking, reading, and writing ability. Term holidays follow local public schools: whenever Saturday falls outside a holiday break, classes run normally.</p><h2>Saturday Timetable</h2><table><thead><tr><th>Period</th><th>Time</th><th>Notes</th></tr></thead><tbody><tr><td>Period 1</td><td>10:00 – 10:45</td><td>45 min</td></tr><tr><td>Break</td><td>10:45 – 11:00</td><td>15 min</td></tr><tr><td>Period 2</td><td>11:00 – 11:45</td><td>45 min</td></tr><tr><td>Long Break</td><td>11:45 – 12:15</td><td>30 min (snack and playground)</td></tr><tr><td>Period 3</td><td>12:15 – 13:00</td><td>45 min</td></tr><tr><td>Break</td><td>13:00 – 13:15</td><td>15 min</td></tr><tr><td>Period 4</td><td>13:15 – 14:00</td><td>45 min</td></tr></tbody></table><h2>Tuition and Family Discount</h2><p>Standard term tuition: <strong>€280 per student per term</strong>.</p><p>Family discount: <strong>families enrolling three or more siblings pay for only two students.</strong></p>',
                             'Weekend Graded Chinese Program (Levels 1–5)',
                             'Proficiency-based weekend program with four-period Saturday timetable, tuition, and sibling discount.'))
    AS t(locale_code, slug, title, summary, content, meta_title, meta_description)
UNION ALL
SELECT ins_prog_2.id,
       t.locale_code,
       t.slug,
       t.title,
       t.summary,
       t.content,
       t.meta_title,
       t.meta_description
FROM ins_prog_2
         CROSS JOIN (VALUES ('zh',
                             'summer-bilingual-culture-camp',
                             '暑期双语文化与实践夏令营',
                             '7–8 月分期开展，融合中文巩固、朗读与创意美术、科技启蒙及户外活动，提供半天与全天选择。',
                             '<h2>班型与时间</h2><p><strong>半天营：</strong>周一至周五 10:00 – 13:00。</p><p><strong>全天营：</strong>周一至周五 10:00 – 16:00（含午餐），收费标准参考 <strong>468 欧元</strong>。</p><h2>课程亮点</h2><ul><li>按基础衔接分级中文与水平测试备考进度。</li><li>特邀主题朗读、创意美术、音乐律动与英语口语辅助。</li><li>趣味科学实验与人工智能实践体验。</li></ul><h2>入营准备提示</h2><p>请准备 A4 笔记本与美术本、常规文具（彩笔、胶棒、平头手工剪刀等）、水瓶、耐高温小点心、太阳帽与防晒用品。若孩子需按时服用维生素或常规药物，请家长提前写明用量与注意事项并交由老师保管。</p>',
                             '暑期双语文化与实践夏令营',
                             '暑期半天营与全天营时间、费用参考、语言与艺术科学亮点及入营物品准备指南。'),
                            ('es',
                             'campamento-verano-idioma-y-cultura',
                             'Campamento de verano de idioma y cultura',
                             'Turnos en julio y agosto que combinan refuerzo de chino, lectura, arte creativo, ciencia y ocio.',
                             '<h2>Modalidades y horarios</h2><p><strong>Media jornada:</strong> lunes a viernes de 10:00 a 13:00.</p><p><strong>Jornada completa:</strong> lunes a viernes de 10:00 a 16:00 con almuerzo incluido (tarifa de referencia <strong>468 €</strong>).</p><h2>Actividades destacadas</h2><ul><li>Consolidación de chino por niveles y preparación de exámenes.</li><li>Talleres de lectura expresiva, arte creativo, música y apoyo en inglés.</li><li>Introducción práctica a la ciencia y nuevas tecnologías.</li></ul><h2>Lista orientativa</h2><p>Cuadernos A4, bloc de dibujo, estuche escolar (rotuladores, pegamento, tijeras de punta redonda), botella de agua, almuerzo ligero, gorra y protector solar. Si el alumno toma alguna medicación, deberá entregarse con instrucciones por escrito.</p>',
                             'Campamento de verano idioma y cultura',
                             'Horarios de media jornada y jornada completa, tarifa de referencia y lista de preparación.'),
                            ('en',
                             'summer-bilingual-culture-camp',
                             'Summer Language and Culture Camp',
                             'July and August sessions blending Chinese consolidation, arts, reading workshops, STEM discovery, and outdoor play.',
                             '<h2>Formats and Schedule</h2><p><strong>Half-day camp:</strong> Monday to Friday, 10:00 – 13:00.</p><p><strong>Full-day camp:</strong> Monday to Friday, 10:00 – 16:00 including lunch (reference fee <strong>€468</strong>).</p><h2>Program Highlights</h2><ul><li>Graded Chinese progression aligned with term levels and exam goals.</li><li>Expressive reading, creative art, music, and English reinforcement.</li><li>Hands-on science and age-appropriate AI exploration.</li></ul><h2>Packing Reminder</h2><p>Please bring A4 notebooks, a sketchbook, stationery (markers, glue stick, blunt craft scissors), a refillable water bottle, snacks, sun hat, and sunscreen. Any vitamins or medication must be handed to staff with written instructions.</p>',
                             'Summer Language and Culture Camp',
                             'Half-day and full-day summer camp schedule, fee overview, highlights, and packing checklist.'))
    AS t(locale_code, slug, title, summary, content, meta_title, meta_description)
UNION ALL
SELECT ins_prog_3.id,
       t.locale_code,
       t.slug,
       t.title,
       t.summary,
       t.content,
       t.meta_title,
       t.meta_description
FROM ins_prog_3
         CROSS JOIN (VALUES ('zh',
                             'hsk-exam-preparation-track',
                             '汉语水平测试（HSK / 口语）备考项目',
                             '面向计划参加全球官方汉语水平测试的学员，系统梳理高频词汇、真题节奏与口语表达训练。',
                             '<h2>备考与发证流程</h2><p>课程紧扣官方考纲分级推进，涵盖笔试与口语模拟训练。学校定期组织集体赴考并跟进官方成绩单与证书发放，结业典礼集中表彰优秀学员。</p><h2>教材说明</h2><p>请统一使用学校推荐的官方正版教材，避免新旧版本混用影响备考效果。</p>',
                             '汉语水平测试备考项目',
                             'HSK 与口语分级备考、模拟训练、集体赴考与证书颁发说明。'),
                            ('es',
                             'preparacion-examenes-hsk',
                             'Preparación para exámenes oficiales HSK y oral',
                             'Entrenamiento sistemático de vocabulario, comprensión y expresión oral para convocatorias oficiales.',
                             '<h2>Metodología y certificados</h2><p>El programa sigue el temario oficial por niveles con simulacros escritos y orales. El centro coordina convocatorias grupales y entrega los certificados oficiales en la ceremonia de cierre.</p><h2>Materiales</h2><p>Se emplean únicamente manuales oficiales recomendados por el equipo docente.</p>',
                             'Preparación exámenes HSK y oral',
                             'Preparación estructurada para pruebas oficiales escritas y orales de chino.'))
    AS t(locale_code, slug, title, summary, content, meta_title, meta_description);

-- 4. Seed demo static pages only once (when pages is empty and a SUPER_ADMIN exists)
WITH should_seed AS (SELECT 1
                     WHERE NOT EXISTS (SELECT 1 FROM pages)),
     seed_author AS (SELECT id
                     FROM admin_users
                     WHERE role = 'SUPER_ADMIN'
                     ORDER BY id
                     LIMIT 1),
     ins_about AS (
         INSERT INTO pages (page_key, cover_media_id, status, author_id, published_by, published_at)
             SELECT 'about', NULL, 'PUBLISHED', seed_author.id, seed_author.id, CURRENT_TIMESTAMP - INTERVAL '30 days'
             FROM should_seed
                      CROSS JOIN seed_author
             RETURNING id),
     ins_admissions AS (
         INSERT INTO pages (page_key, cover_media_id, status, author_id, published_by, published_at)
             SELECT 'admissions',
                    NULL,
                    'PUBLISHED',
                    seed_author.id,
                    seed_author.id,
                    CURRENT_TIMESTAMP - INTERVAL '30 days'
             FROM should_seed
                      CROSS JOIN seed_author
             RETURNING id),
     ins_privacy AS (
         INSERT INTO pages (page_key, cover_media_id, status, author_id, published_by, published_at)
             SELECT 'privacy', NULL, 'PUBLISHED', seed_author.id, seed_author.id, CURRENT_TIMESTAMP - INTERVAL '30 days'
             FROM should_seed
                      CROSS JOIN seed_author
             RETURNING id)
INSERT
INTO page_translations (page_id, locale_code, slug, title, content, meta_title, meta_description)
SELECT ins_about.id, t.locale_code, t.slug, t.title, t.content, t.meta_title, t.meta_description
FROM ins_about
         CROSS JOIN (VALUES ('zh',
                             'about',
                             '关于我们',
                             '<h2>办学理念</h2><p>朗语社周末中文学校是一所用于展示 Langora 通用多语言 CMS 能力的虚构示范学校，致力为孩子打造学习中文、理解传统文化、结交同龄伙伴的温暖平台。</p><h2>校园氛围</h2><p>学校推行无电子产品校园与积极健康的课间活动，配备球类、跳绳、棋类与课外读物角，让孩子们在快乐学习中健康成长。</p>',
                             '关于我们 · 朗语社周末中文学校',
                             '了解我们的办学理念、按水平分班原则以及健康积极的周末校园文化。'),
                            ('es',
                             'about',
                             'Sobre nosotros',
                             '<h2>Nuestra filosofía</h2><p>La Escuela de Chino Langora es un centro ficticio de demostración del CMS multilingüe Langora, pensado como un espacio cercano para aprender el idioma y compartir la cultura en comunidad.</p><h2>Vida escolar</h2><p>Promovemos un entorno libre de móviles y recreos activos con deporte, juegos de mesa y lectura para que el alumnado aprenda con ilusión.</p>',
                             'Sobre nosotros · Escuela de Chino Langora',
                             'Conoce la filosofía educativa, la agrupación por nivel y el ambiente escolar de nuestra escuela de demostración.'),
                            ('en',
                             'about',
                             'About Us',
                             '<h2>Our Philosophy</h2><p>Langora Weekend Chinese School is a fictional demo school showcasing the Langora multilingual CMS template, built to help learners grow their language skills and cultural connection every weekend.</p><h2>Campus Life</h2><p>We maintain a device-free environment paired with active breaks featuring sports, board games, and a shared reading corner.</p>',
                             'About Us · Langora Weekend Chinese School',
                             'Discover our teaching philosophy, proficiency-based classrooms, and active weekend community.'))
    AS t(locale_code, slug, title, content, meta_title, meta_description)
UNION ALL
SELECT ins_admissions.id, t.locale_code, t.slug, t.title, t.content, t.meta_title, t.meta_description
FROM ins_admissions
         CROSS JOIN (VALUES ('zh',
                             'admissions',
                             '报名与收费须知',
                             '<h2>入学年龄与分班</h2><p>原则上招收年满 6 周岁及以上儿童，特殊情况可与教务沟通评估。1–5 年级按学生实际中文水平分班，而非仅按年龄划分。</p><h2>作息与校历</h2><p>校历与假期跟随本地公立学校，凡周六不在假期内均照常行课：<strong>10:00–10:45、11:00–11:45、12:15–13:00、13:15–14:00</strong>，中间穿插休息与课间活动。</p><h2>收费标准</h2><ul><li>常规学期：<strong>280 欧元 / 学生 / 学期</strong>。</li><li>家庭优惠：<strong>三个或三个以上同父母的孩子报名，交两个孩子的费用。</strong></li><li>暑期全天营参考：<strong>468 欧元</strong>（周一至周五 10:00–16:00，含午餐）。</li></ul>',
                             '报名与收费须知',
                             '入学年龄、按水平分班、周六四节作息时间、280 欧元学期费用与多子女家庭优惠说明。'),
                            ('es',
                             'admissions',
                             'Inscripción y tarifas',
                             '<h2>Edad y asignación de grupo</h2><p>Admitimos alumnado a partir de los 6 años cumplidos (con valoración flexible en casos especiales). Los grupos de 1.º a 5.º se forman según el nivel real de chino.</p><h2>Calendario y horario</h2><p>Seguimos el calendario escolar público local. Cuando el sábado no es festivo, las clases se imparten en cuatro sesiones: <strong>10:00–10:45, 11:00–11:45, 12:15–13:00 y 13:15–14:00</strong>.</p><h2>Tarifas de referencia</h2><ul><li>Curso regular: <strong>280 € / alumno / periodo</strong>.</li><li>Descuento familiar: <strong>tres o más hermanos pagan únicamente dos plazas.</strong></li><li>Campamento de verano (jornada completa, con almuerzo): <strong>468 €</strong>.</li></ul>',
                             'Inscripción y tarifas',
                             'Requisitos de edad, agrupación por nivel, horario de sábados y descuentos familiares.'),
                            ('en',
                             'admissions',
                             'Admissions and Tuition',
                             '<h2>Age and Placement</h2><p>Students generally enroll from age 6 onward, with individual review available for special cases. Levels 1–5 are placed by real language ability rather than age alone.</p><h2>Calendar and Hours</h2><p>We follow the local public school holiday calendar. On non-holiday Saturdays, classes run in four periods: <strong>10:00–10:45, 11:00–11:45, 12:15–13:00, and 13:15–14:00</strong>.</p><h2>Tuition Overview</h2><ul><li>Regular term: <strong>€280 per student per term</strong>.</li><li>Family discount: <strong>families with three or more siblings pay for only two.</strong></li><li>Full-day summer camp (with lunch): <strong>€468</strong>.</li></ul>',
                             'Admissions and Tuition',
                             'Enrollment age, proficiency placement, Saturday hours, €280 term fee, and sibling discount.'))
    AS t(locale_code, slug, title, content, meta_title, meta_description)
UNION ALL
SELECT ins_privacy.id, t.locale_code, t.slug, t.title, t.content, t.meta_title, t.meta_description
FROM ins_privacy
         CROSS JOIN (VALUES ('zh',
                             'privacy',
                             '隐私政策',
                             '<p>本页面为虚构演示隐私声明模板。正式部署时请由学校根据所在地数据保护法规补充数据收集范围、保存期限与联系方式。</p>',
                             '隐私政策',
                             '站点演示隐私声明与数据保护说明模板。'),
                            ('es',
                             'privacy',
                             'Política de privacidad',
                             '<p>Esta página es un texto de demostración. Cada centro deberá sustituirlo por su aviso legal y política de protección de datos vigente.</p>',
                             'Política de privacidad',
                             'Plantilla de demostración de política de privacidad y protección de datos.'),
                            ('en',
                             'privacy',
                             'Privacy Policy',
                             '<p>This page is placeholder demo copy. Replace it with your school data protection notice before going live.</p>',
                             'Privacy Policy',
                             'Demo placeholder privacy notice template for school deployment.'))
    AS t(locale_code, slug, title, content, meta_title, meta_description);