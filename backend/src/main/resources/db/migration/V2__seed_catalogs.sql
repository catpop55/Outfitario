-- =====================================================================
--  OUTFITARIO · V2 · Datos maestros (catálogos, planes, flags, textos legales)
-- ---------------------------------------------------------------------
--  Los nombres visibles NO se guardan aquí: el frontend los traduce con
--  la clave i18n `catalog.<tipo>.<CODE>` (ej. catalog.category.JEANS).
--  Así añadir un idioma no exige tocar la base de datos.
-- =====================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- Roles
-- ---------------------------------------------------------------------
INSERT INTO roles (id, name, description) VALUES
 (1, 'ROLE_USER',  'Usuario registrado'),
 (2, 'ROLE_ADMIN', 'Administrador de la plataforma');

-- ---------------------------------------------------------------------
-- Categorías · grupos (padres)
-- formalidad 1 deportivo … 5 etiqueta · abrigo 1 muy fresco … 5 muy abrigado
-- ---------------------------------------------------------------------
INSERT INTO categories (id, parent_id, code, slot, layer_level, target, default_formality, default_warmth, sort_order) VALUES
 (1, NULL, 'TOPS',        'TOP',       20, 'UNISEX', 2, 2, 10),
 (2, NULL, 'MIDLAYERS',   'MIDLAYER',  30, 'UNISEX', 3, 3, 20),
 (3, NULL, 'BOTTOMS',     'BOTTOM',    10, 'UNISEX', 3, 3, 30),
 (4, NULL, 'ONE_PIECES',  'ONE_PIECE', 20, 'UNISEX', 3, 2, 40),
 (5, NULL, 'OUTERWEAR',   'OUTERWEAR', 40, 'UNISEX', 3, 4, 50),
 (6, NULL, 'FOOTWEAR',    'FOOTWEAR',   5, 'UNISEX', 3, 3, 60),
 (7, NULL, 'BAGS',        'BAG',       50, 'UNISEX', 3, 3, 70),
 (8, NULL, 'HEADWEAR',    'HEADWEAR',  60, 'UNISEX', 2, 3, 80),
 (9, NULL, 'ACCESSORIES', 'ACCESSORY', 55, 'UNISEX', 3, 3, 90);

-- Categorías · tipos concretos
INSERT INTO categories (parent_id, code, slot, layer_level, target, default_formality, default_warmth, sort_order) VALUES
 -- Partes de arriba
 (1, 'TSHIRT',             'TOP',       20, 'UNISEX',     2, 1, 11),
 (1, 'LONGSLEEVE_TSHIRT',  'TOP',       20, 'UNISEX',     2, 2, 12),
 (1, 'POLO',               'TOP',       20, 'UNISEX',     3, 1, 13),
 (1, 'SHIRT',              'TOP',       20, 'UNISEX',     4, 2, 14),
 (1, 'BLOUSE',             'TOP',       20, 'WOMENSWEAR', 4, 1, 15),
 (1, 'TANK_TOP',           'TOP',       20, 'UNISEX',     1, 1, 16),
 (1, 'CROP_TOP',           'TOP',       20, 'WOMENSWEAR', 2, 1, 17),
 (1, 'SPORTS_TOP',         'TOP',       20, 'UNISEX',     1, 1, 18),
 -- Capas intermedias
 (2, 'SWEATER',            'MIDLAYER',  30, 'UNISEX',     3, 4, 21),
 (2, 'CARDIGAN',           'MIDLAYER',  30, 'UNISEX',     3, 3, 22),
 (2, 'SWEATSHIRT',         'MIDLAYER',  30, 'UNISEX',     1, 3, 23),
 (2, 'HOODIE',             'MIDLAYER',  30, 'UNISEX',     1, 3, 24),
 (2, 'VEST',               'MIDLAYER',  30, 'UNISEX',     4, 2, 25),
 (2, 'OVERSHIRT',          'MIDLAYER',  30, 'UNISEX',     2, 3, 26),
 -- Partes de abajo
 (3, 'JEANS',              'BOTTOM',    10, 'UNISEX',     2, 3, 31),
 (3, 'CHINOS',             'BOTTOM',    10, 'UNISEX',     3, 2, 32),
 (3, 'TAILORED_TROUSERS',  'BOTTOM',    10, 'UNISEX',     5, 2, 33),
 (3, 'JOGGERS',            'BOTTOM',    10, 'UNISEX',     1, 3, 34),
 (3, 'CARGO_PANTS',        'BOTTOM',    10, 'UNISEX',     1, 3, 35),
 (3, 'SHORTS',             'BOTTOM',    10, 'UNISEX',     1, 1, 36),
 (3, 'SKIRT_MINI',         'BOTTOM',    10, 'WOMENSWEAR', 2, 1, 37),
 (3, 'SKIRT_MIDI',         'BOTTOM',    10, 'WOMENSWEAR', 3, 2, 38),
 (3, 'LEGGINGS',           'BOTTOM',    10, 'UNISEX',     1, 2, 39),
 -- Piezas únicas
 (4, 'CASUAL_DRESS',       'ONE_PIECE', 20, 'WOMENSWEAR', 2, 1, 41),
 (4, 'COCKTAIL_DRESS',     'ONE_PIECE', 20, 'WOMENSWEAR', 4, 1, 42),
 (4, 'EVENING_GOWN',       'ONE_PIECE', 20, 'WOMENSWEAR', 5, 1, 43),
 (4, 'JUMPSUIT',           'ONE_PIECE', 20, 'UNISEX',     3, 2, 44),
 -- Prendas de abrigo
 (5, 'BLAZER',             'OUTERWEAR', 40, 'UNISEX',     4, 2, 51),
 (5, 'SUIT_JACKET',        'OUTERWEAR', 40, 'UNISEX',     5, 2, 52),
 (5, 'DENIM_JACKET',       'OUTERWEAR', 40, 'UNISEX',     2, 3, 53),
 (5, 'LEATHER_JACKET',     'OUTERWEAR', 40, 'UNISEX',     2, 3, 54),
 (5, 'BOMBER_JACKET',      'OUTERWEAR', 40, 'UNISEX',     2, 3, 55),
 (5, 'TRENCH_COAT',        'OUTERWEAR', 40, 'UNISEX',     4, 3, 56),
 (5, 'WOOL_COAT',          'OUTERWEAR', 40, 'UNISEX',     4, 5, 57),
 (5, 'PUFFER_JACKET',      'OUTERWEAR', 40, 'UNISEX',     1, 5, 58),
 (5, 'PARKA',              'OUTERWEAR', 40, 'UNISEX',     2, 5, 59),
 (5, 'RAINCOAT',           'OUTERWEAR', 40, 'UNISEX',     1, 3, 60),
 -- Calzado
 (6, 'SNEAKERS',           'FOOTWEAR',   5, 'UNISEX',     2, 3, 61),
 (6, 'RUNNING_SHOES',      'FOOTWEAR',   5, 'UNISEX',     1, 3, 62),
 (6, 'LOAFERS',            'FOOTWEAR',   5, 'UNISEX',     4, 3, 63),
 (6, 'OXFORD_SHOES',       'FOOTWEAR',   5, 'UNISEX',     5, 3, 64),
 (6, 'CHELSEA_BOOTS',      'FOOTWEAR',   5, 'UNISEX',     3, 4, 65),
 (6, 'ANKLE_BOOTS',        'FOOTWEAR',   5, 'UNISEX',     3, 4, 66),
 (6, 'TALL_BOOTS',         'FOOTWEAR',   5, 'UNISEX',     3, 5, 67),
 (6, 'HIGH_HEELS',         'FOOTWEAR',   5, 'WOMENSWEAR', 5, 2, 68),
 (6, 'BALLET_FLATS',       'FOOTWEAR',   5, 'WOMENSWEAR', 3, 2, 69),
 (6, 'SANDALS',            'FOOTWEAR',   5, 'UNISEX',     1, 1, 70),
 -- Bolsos
 (7, 'HANDBAG',            'BAG',       50, 'WOMENSWEAR', 4, 3, 71),
 (7, 'TOTE_BAG',           'BAG',       50, 'UNISEX',     2, 3, 72),
 (7, 'CROSSBODY_BAG',      'BAG',       50, 'UNISEX',     2, 3, 73),
 (7, 'BACKPACK',           'BAG',       50, 'UNISEX',     1, 3, 74),
 (7, 'CLUTCH',             'BAG',       50, 'WOMENSWEAR', 5, 3, 75),
 -- Cabeza
 (8, 'CAP',                'HEADWEAR',  60, 'UNISEX',     1, 2, 81),
 (8, 'BEANIE',             'HEADWEAR',  60, 'UNISEX',     1, 4, 82),
 (8, 'HAT',                'HEADWEAR',  60, 'UNISEX',     3, 3, 83),
 -- Complementos
 (9, 'BELT',               'ACCESSORY', 55, 'UNISEX',     3, 3, 91),
 (9, 'SCARF',              'ACCESSORY', 55, 'UNISEX',     3, 4, 92),
 (9, 'TIE',                'ACCESSORY', 55, 'UNISEX',     5, 3, 93),
 (9, 'SUNGLASSES',         'ACCESSORY', 55, 'UNISEX',     2, 3, 94),
 (9, 'WATCH',              'ACCESSORY', 55, 'UNISEX',     3, 3, 95),
 (9, 'JEWELRY',            'ACCESSORY', 55, 'UNISEX',     3, 3, 96);

-- ---------------------------------------------------------------------
-- Colores de referencia (el motor calcula HSL/CIELAB a partir del hex)
-- ---------------------------------------------------------------------
INSERT INTO colors (code, hex, family, is_neutral, sort_order) VALUES
 ('BLACK',       '#1C1C1C', 'NEUTRAL',  TRUE,   1),
 ('CHARCOAL',    '#3E3E42', 'NEUTRAL',  TRUE,   2),
 ('GREY',        '#8C8C8C', 'NEUTRAL',  TRUE,   3),
 ('LIGHT_GREY',  '#C8C8C8', 'NEUTRAL',  TRUE,   4),
 ('WHITE',       '#FFFFFF', 'NEUTRAL',  TRUE,   5),
 ('OFF_WHITE',   '#F3EFE6', 'NEUTRAL',  TRUE,   6),
 ('BEIGE',       '#D8C3A5', 'NEUTRAL',  TRUE,   7),
 ('CAMEL',       '#C19A6B', 'EARTH',    TRUE,   8),
 ('BROWN',       '#6B4423', 'EARTH',    TRUE,   9),
 ('KHAKI',       '#A89F6B', 'EARTH',    TRUE,  10),
 ('OLIVE',       '#6B6B3A', 'EARTH',    TRUE,  11),
 ('NAVY',        '#1F2A44', 'NEUTRAL',  TRUE,  12),
 ('DENIM_BLUE',  '#4A6A8A', 'NEUTRAL',  TRUE,  13),
 ('LIGHT_BLUE',  '#A9CBE8', 'COOL',     FALSE, 14),
 ('BLUE',        '#2F5DA8', 'COOL',     FALSE, 15),
 ('TURQUOISE',   '#2BB3B1', 'COOL',     FALSE, 16),
 ('MINT',        '#A8DCC1', 'COOL',     FALSE, 17),
 ('GREEN',       '#2E8B57', 'COOL',     FALSE, 18),
 ('BOTTLE_GREEN','#1E4D3A', 'COOL',     FALSE, 19),
 ('LAVENDER',    '#B8A6D9', 'COOL',     FALSE, 20),
 ('PURPLE',      '#5E3A8C', 'COOL',     FALSE, 21),
 ('FUCHSIA',     '#C2185B', 'COOL',     FALSE, 22),
 ('PINK',        '#F2A6B8', 'WARM',     FALSE, 23),
 ('RED',         '#C62828', 'WARM',     FALSE, 24),
 ('BURGUNDY',    '#7B1E30', 'WARM',     FALSE, 25),
 ('CORAL',       '#F27A63', 'WARM',     FALSE, 26),
 ('ORANGE',      '#EF7D1A', 'WARM',     FALSE, 27),
 ('MUSTARD',     '#D4A017', 'WARM',     FALSE, 28),
 ('YELLOW',      '#F5D547', 'WARM',     FALSE, 29),
 ('TERRACOTTA',  '#B5553A', 'EARTH',    FALSE, 30),
 ('GOLD',        '#C9A227', 'METALLIC', FALSE, 31),
 ('SILVER',      '#BFC1C2', 'METALLIC', TRUE,  32);

-- ---------------------------------------------------------------------
-- Estampados (boldness: 0 liso · 1 sutil · 2 medio · 3 llamativo)
-- ---------------------------------------------------------------------
INSERT INTO patterns (code, boldness) VALUES
 ('SOLID', 0), ('TEXTURED', 1), ('PINSTRIPE', 1), ('HERRINGBONE', 1),
 ('STRIPES', 2), ('CHECKS', 2), ('HOUNDSTOOTH', 2), ('POLKA_DOTS', 2),
 ('GEOMETRIC', 2), ('GRAPHIC_PRINT', 2), ('FLORAL', 3), ('ANIMAL_PRINT', 3),
 ('CAMOUFLAGE', 3), ('PAISLEY', 3), ('TIE_DYE', 3);

-- ---------------------------------------------------------------------
-- Materiales (warmth 1 muy fresco … 5 muy abrigado)
-- ---------------------------------------------------------------------
INSERT INTO materials (code, warmth) VALUES
 ('COTTON', 2), ('LINEN', 1), ('DENIM', 3), ('WOOL', 5), ('CASHMERE', 5),
 ('KNIT', 4), ('SILK', 2), ('SATIN', 2), ('POLYESTER', 2), ('VISCOSE', 2),
 ('LEATHER', 3), ('FAUX_LEATHER', 3), ('SUEDE', 3), ('CORDUROY', 4),
 ('FLEECE', 4), ('DOWN', 5), ('TECHNICAL', 2), ('CANVAS', 2);

-- ---------------------------------------------------------------------
-- Estilos
-- ---------------------------------------------------------------------
INSERT INTO styles (code, sort_order) VALUES
 ('CASUAL', 1), ('SMART_CASUAL', 2), ('BUSINESS', 3), ('FORMAL', 4),
 ('STREETWEAR', 5), ('ATHLEISURE', 6), ('MINIMALIST', 7), ('CLASSIC', 8),
 ('BOHEMIAN', 9), ('ROCK', 10), ('PREPPY', 11), ('ROMANTIC', 12), ('VINTAGE', 13);

-- ---------------------------------------------------------------------
-- Ocasiones (rango de formalidad admitido)
-- ---------------------------------------------------------------------
INSERT INTO occasions (code, min_formality, max_formality, icon, sort_order) VALUES
 ('CASUAL_DAY',       1, 3, 'sunny',            1),
 ('UNIVERSITY',       1, 3, 'school',           2),
 ('WORK_CASUAL',      2, 4, 'work',             3),
 ('WORK_OFFICE',      3, 5, 'business_center',  4),
 ('JOB_INTERVIEW',    4, 5, 'handshake',        5),
 ('DATE',             2, 4, 'favorite',         6),
 ('PARTY_NIGHT',      2, 5, 'nightlife',        7),
 ('FAMILY_GATHERING', 2, 4, 'family_restroom',  8),
 ('WEDDING_GUEST',    4, 5, 'celebration',      9),
 ('FORMAL_EVENT',     5, 5, 'theater_comedy',  10),
 ('TRAVEL',           1, 3, 'flight',          11),
 ('BEACH',            1, 2, 'beach_access',    12),
 ('SPORT',            1, 1, 'fitness_center',  13);

-- ---------------------------------------------------------------------
-- Fondo de armario de referencia (para "¿qué me falta?")
-- Se resuelven los IDs por código para no depender del orden de inserción.
-- ---------------------------------------------------------------------
INSERT INTO essential_items (code, category_id, color_id, pattern_id, style_id, target, formality, warmth, priority)
SELECT e.code, c.id, col.id, p.id, s.id, e.target, e.formality, e.warmth, e.priority
FROM (
  SELECT 'WHITE_TSHIRT'         AS code, 'TSHIRT'            AS cat, 'WHITE'      AS col, 'SOLID'   AS pat, 'MINIMALIST'   AS sty, 'UNISEX'     AS target, 2 AS formality, 1 AS warmth, 1 AS priority
  UNION ALL SELECT 'BLACK_TSHIRT',        'TSHIRT',            'BLACK',      'SOLID',   'MINIMALIST',   'UNISEX',     2, 1, 2
  UNION ALL SELECT 'BRETON_TOP',          'LONGSLEEVE_TSHIRT', 'WHITE',      'STRIPES', 'CLASSIC',      'UNISEX',     2, 2, 4
  UNION ALL SELECT 'WHITE_SHIRT',         'SHIRT',             'WHITE',      'SOLID',   'CLASSIC',      'UNISEX',     4, 2, 1
  UNION ALL SELECT 'LIGHT_BLUE_SHIRT',    'SHIRT',             'LIGHT_BLUE', 'SOLID',   'CLASSIC',      'UNISEX',     4, 2, 2
  UNION ALL SELECT 'NAVY_POLO',           'POLO',              'NAVY',       'SOLID',   'PREPPY',       'MENSWEAR',   3, 1, 3
  UNION ALL SELECT 'SILK_BLOUSE',         'BLOUSE',            'OFF_WHITE',  'SOLID',   'CLASSIC',      'WOMENSWEAR', 4, 1, 2
  UNION ALL SELECT 'GREY_SWEATER',        'SWEATER',           'GREY',       'SOLID',   'MINIMALIST',   'UNISEX',     3, 4, 2
  UNION ALL SELECT 'NAVY_SWEATER',        'SWEATER',           'NAVY',       'SOLID',   'CLASSIC',      'UNISEX',     3, 4, 3
  UNION ALL SELECT 'NEUTRAL_CARDIGAN',    'CARDIGAN',          'BEIGE',      'SOLID',   'CLASSIC',      'UNISEX',     3, 3, 4
  UNION ALL SELECT 'DARK_JEANS',          'JEANS',             'DENIM_BLUE', 'SOLID',   'CASUAL',       'UNISEX',     2, 3, 1
  UNION ALL SELECT 'BEIGE_CHINOS',        'CHINOS',            'BEIGE',      'SOLID',   'SMART_CASUAL', 'UNISEX',     3, 2, 2
  UNION ALL SELECT 'BLACK_TROUSERS',      'TAILORED_TROUSERS', 'BLACK',      'SOLID',   'BUSINESS',     'UNISEX',     5, 2, 2
  UNION ALL SELECT 'GREY_TROUSERS',       'TAILORED_TROUSERS', 'GREY',       'SOLID',   'BUSINESS',     'MENSWEAR',   5, 2, 3
  UNION ALL SELECT 'BLACK_MIDI_SKIRT',    'SKIRT_MIDI',        'BLACK',      'SOLID',   'CLASSIC',      'WOMENSWEAR', 3, 2, 3
  UNION ALL SELECT 'LITTLE_BLACK_DRESS',  'COCKTAIL_DRESS',    'BLACK',      'SOLID',   'CLASSIC',      'WOMENSWEAR', 4, 1, 2
  UNION ALL SELECT 'NAVY_BLAZER',         'BLAZER',            'NAVY',       'SOLID',   'SMART_CASUAL', 'UNISEX',     4, 2, 1
  UNION ALL SELECT 'DENIM_JACKET',        'DENIM_JACKET',      'DENIM_BLUE', 'SOLID',   'CASUAL',       'UNISEX',     2, 3, 3
  UNION ALL SELECT 'BLACK_LEATHER_JACKET','LEATHER_JACKET',    'BLACK',      'SOLID',   'ROCK',         'UNISEX',     2, 3, 4
  UNION ALL SELECT 'BEIGE_TRENCH',        'TRENCH_COAT',       'BEIGE',      'SOLID',   'CLASSIC',      'UNISEX',     4, 3, 2
  UNION ALL SELECT 'CAMEL_COAT',          'WOOL_COAT',         'CAMEL',      'SOLID',   'CLASSIC',      'UNISEX',     4, 5, 2
  UNION ALL SELECT 'WHITE_SNEAKERS',      'SNEAKERS',          'WHITE',      'SOLID',   'MINIMALIST',   'UNISEX',     2, 3, 1
  UNION ALL SELECT 'BROWN_CHELSEA_BOOTS', 'CHELSEA_BOOTS',     'BROWN',      'SOLID',   'SMART_CASUAL', 'UNISEX',     3, 4, 2
  UNION ALL SELECT 'BLACK_ANKLE_BOOTS',   'ANKLE_BOOTS',       'BLACK',      'SOLID',   'CLASSIC',      'WOMENSWEAR', 3, 4, 2
  UNION ALL SELECT 'BLACK_LOAFERS',       'LOAFERS',           'BLACK',      'SOLID',   'CLASSIC',      'UNISEX',     4, 3, 3
  UNION ALL SELECT 'BROWN_OXFORDS',       'OXFORD_SHOES',      'BROWN',      'SOLID',   'FORMAL',       'MENSWEAR',   5, 3, 3
  UNION ALL SELECT 'NUDE_HEELS',          'HIGH_HEELS',        'BEIGE',      'SOLID',   'FORMAL',       'WOMENSWEAR', 5, 2, 3
  UNION ALL SELECT 'BLACK_BALLET_FLATS',  'BALLET_FLATS',      'BLACK',      'SOLID',   'CLASSIC',      'WOMENSWEAR', 3, 2, 3
  UNION ALL SELECT 'NEUTRAL_HANDBAG',     'HANDBAG',           'CAMEL',      'SOLID',   'CLASSIC',      'WOMENSWEAR', 4, 3, 3
  UNION ALL SELECT 'BROWN_BELT',          'BELT',              'BROWN',      'SOLID',   'CLASSIC',      'UNISEX',     3, 3, 2
  UNION ALL SELECT 'BLACK_BELT',          'BELT',              'BLACK',      'SOLID',   'CLASSIC',      'UNISEX',     3, 3, 2
) AS e
JOIN categories c ON c.code = e.cat
LEFT JOIN colors   col ON col.code = e.col
LEFT JOIN patterns p   ON p.code   = e.pat
LEFT JOIN styles   s   ON s.code   = e.sty;

-- ---------------------------------------------------------------------
-- Planes y ventajas (precios IVA incluido; ajustables sin tocar código)
-- ---------------------------------------------------------------------
INSERT INTO plans (id, code, price_cents, currency, billing_interval) VALUES
 (1, 'FREE',            0,    'EUR', 'NONE'),
 (2, 'PREMIUM_MONTHLY', 499,  'EUR', 'MONTH'),
 (3, 'PREMIUM_YEARLY',  3999, 'EUR', 'YEAR');

INSERT INTO plan_entitlements (plan_id, entitlement_code, limit_value, is_enabled) VALUES
 (1, 'MAX_GARMENTS',            100,  TRUE),
 (1, 'MONTHLY_AI_ANALYSES',     30,   TRUE),
 (1, 'MONTHLY_SHOP_SCANS',      5,    TRUE),
 (1, 'MONTHLY_TRY_ONS',         0,    FALSE),
 (1, 'DAILY_OUTFIT_GENERATIONS',10,   TRUE),
 (1, 'ADVANCED_STATS',          NULL, FALSE),
 (1, 'CALENDAR_PLANNER',        NULL, TRUE),
 (2, 'MAX_GARMENTS',            NULL, TRUE),
 (2, 'MONTHLY_AI_ANALYSES',     300,  TRUE),
 (2, 'MONTHLY_SHOP_SCANS',      NULL, TRUE),
 (2, 'MONTHLY_TRY_ONS',         30,   TRUE),
 (2, 'DAILY_OUTFIT_GENERATIONS',NULL, TRUE),
 (2, 'ADVANCED_STATS',          NULL, TRUE),
 (2, 'CALENDAR_PLANNER',        NULL, TRUE),
 (3, 'MAX_GARMENTS',            NULL, TRUE),
 (3, 'MONTHLY_AI_ANALYSES',     300,  TRUE),
 (3, 'MONTHLY_SHOP_SCANS',      NULL, TRUE),
 (3, 'MONTHLY_TRY_ONS',         30,   TRUE),
 (3, 'DAILY_OUTFIT_GENERATIONS',NULL, TRUE),
 (3, 'ADVANCED_STATS',          NULL, TRUE),
 (3, 'CALENDAR_PLANNER',        NULL, TRUE);

-- ---------------------------------------------------------------------
-- Interruptores de funcionalidades (estado inicial del MVP)
-- ---------------------------------------------------------------------
INSERT INTO feature_flags (code, description, is_enabled, rollout_percent) VALUES
 ('AI_GARMENT_ANALYSIS', 'Análisis automático de prendas con IA',        TRUE,  100),
 ('BACKGROUND_REMOVAL',  'Recorte automático del fondo de las fotos',    FALSE, 100),
 ('SHOP_MODE',           'Modo tienda',                                  TRUE,  100),
 ('VIRTUAL_TRY_ON',      'Probador virtual con foto real (IA generativa)',FALSE, 0),
 ('WEATHER',             'Outfits según el tiempo',                      FALSE, 100),
 ('GOOGLE_LOGIN',        'Iniciar sesión con Google',                    FALSE, 0),
 ('SUBSCRIPTIONS',       'Planes de pago',                               FALSE, 0);

-- ---------------------------------------------------------------------
-- Textos legales vigentes (v1.0). Redactarlos antes de abrir a usuarios reales.
-- ---------------------------------------------------------------------
INSERT INTO legal_documents (doc_type, version, locale, url, is_current) VALUES
 ('TERMS',          '1.0', 'es-ES', '/legal/terminos',       TRUE),
 ('PRIVACY',        '1.0', 'es-ES', '/legal/privacidad',     TRUE),
 ('COOKIES',        '1.0', 'es-ES', '/legal/cookies',        TRUE),
 ('AI_NOTICE',      '1.0', 'es-ES', '/legal/aviso-ia',       TRUE),
 ('ACCEPTABLE_USE', '1.0', 'es-ES', '/legal/uso-aceptable',  TRUE);
