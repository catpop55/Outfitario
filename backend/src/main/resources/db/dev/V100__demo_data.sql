-- =====================================================================
--  OUTFITARIO · V100 · Datos de demostración (SOLO entorno de desarrollo)
-- ---------------------------------------------------------------------
--  Se carga únicamente con el perfil `dev` (carpeta db/dev). NUNCA en
--  producción: contiene cuentas con contraseñas conocidas.
--
--  Cuentas de prueba (solo locales):
--    demo@outfitario.test   ·  OutfitarioDemo2026!   (ROLE_USER, armario de ejemplo)
--    admin@outfitario.test  ·  OutfitarioAdmin2026!  (ROLE_USER + ROLE_ADMIN)
--  Los hashes son BCrypt (coste 12), compatibles con BCryptPasswordEncoder.
-- =====================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- Usuarios
-- ---------------------------------------------------------------------
INSERT INTO users (public_id, email, password_hash, display_name, birth_date, fashion_preference, status, email_verified_at)
VALUES (UUID(), 'demo@outfitario.test', '$2b$12$ZaU8HFX.MWHiIRXJ5X9.euPfM2Nge219ErUPsrq8ztwZOs/ZNaNSO',
        'Usuario Demo', '2000-05-15', 'BOTH', 'ACTIVE', CURRENT_TIMESTAMP(6));
SET @demo := LAST_INSERT_ID();

INSERT INTO users (public_id, email, password_hash, display_name, birth_date, fashion_preference, status, email_verified_at)
VALUES (UUID(), 'admin@outfitario.test', '$2b$12$YP5uYENJp.2kgSzPRd.kzOCgFTZFAD3B.r.R83TH4bmJcvQ0vqm4e',
        'Administración', '1995-01-10', 'BOTH', 'ACTIVE', CURRENT_TIMESTAMP(6));
SET @admin := LAST_INSERT_ID();

INSERT INTO user_roles (user_id, role_id) VALUES (@demo, 1), (@admin, 1), (@admin, 2);
INSERT INTO user_settings (user_id) VALUES (@demo), (@admin);
INSERT INTO user_profiles (user_id, height_cm, preferred_fit, color_season, onboarding_completed_at)
VALUES (@demo, 178, 'REGULAR', 'WINTER', CURRENT_TIMESTAMP(6));

-- Consentimientos aceptados en el registro (términos + privacidad v1.0)
INSERT INTO user_consents (user_id, consent_type, granted, legal_document_id, source)
SELECT u.id, d.doc_type, TRUE, d.id, 'WEB'
FROM users u
JOIN legal_documents d ON d.doc_type IN ('TERMS','PRIVACY') AND d.is_current = TRUE
WHERE u.id IN (@demo, @admin);

INSERT INTO user_consents (user_id, consent_type, granted, source)
VALUES (@demo, 'AI_GARMENT_ANALYSIS', TRUE, 'WEB'), (@demo, 'PERSONALIZATION', TRUE, 'WEB');

-- ---------------------------------------------------------------------
-- Armario de ejemplo (19 prendas)
-- ---------------------------------------------------------------------
INSERT INTO garments (public_id, user_id, category_id, pattern_id, material_id, name, fit, formality, warmth, status, source, user_confirmed_at)
SELECT UUID(), @demo, c.id, p.id, m.id, g.name, g.fit, g.formality, g.warmth, 'ACTIVE', 'MANUAL', CURRENT_TIMESTAMP(6)
FROM (
            SELECT 'Camiseta blanca básica'      AS name, 'TSHIRT'            AS cat, 'SOLID'  AS pat, 'COTTON'    AS mat, 'REGULAR' AS fit, 2 AS formality, 1 AS warmth
  UNION ALL SELECT 'Camiseta negra',                       'TSHIRT',                   'SOLID',         'COTTON',          'REGULAR',        2,              1
  UNION ALL SELECT 'Camisa oxford azul claro',             'SHIRT',                    'SOLID',         'COTTON',          'SLIM',           4,              2
  UNION ALL SELECT 'Camisa de cuadros',                    'SHIRT',                    'CHECKS',        'COTTON',          'REGULAR',        3,              2
  UNION ALL SELECT 'Jersey gris de lana',                  'SWEATER',                  'SOLID',         'WOOL',            'REGULAR',        3,              4
  UNION ALL SELECT 'Sudadera verde botella',               'HOODIE',                   'SOLID',         'COTTON',          'RELAXED',        1,              3
  UNION ALL SELECT 'Vaqueros azul oscuro',                 'JEANS',                    'SOLID',         'DENIM',           'SLIM',           2,              3
  UNION ALL SELECT 'Chinos beige',                         'CHINOS',                   'SOLID',         'COTTON',          'SLIM',           3,              2
  UNION ALL SELECT 'Pantalón de traje negro',              'TAILORED_TROUSERS',        'SOLID',         'WOOL',            'SLIM',           5,              2
  UNION ALL SELECT 'Bermudas azul marino',                 'SHORTS',                   'SOLID',         'COTTON',          'REGULAR',        1,              1
  UNION ALL SELECT 'Americana azul marino',                'BLAZER',                   'SOLID',         'WOOL',            'SLIM',           4,              2
  UNION ALL SELECT 'Cazadora vaquera',                     'DENIM_JACKET',             'SOLID',         'DENIM',           'REGULAR',        2,              3
  UNION ALL SELECT 'Abrigo camel',                         'WOOL_COAT',                'SOLID',         'WOOL',            'REGULAR',        4,              5
  UNION ALL SELECT 'Zapatillas blancas de piel',           'SNEAKERS',                 'SOLID',         'LEATHER',         NULL,             2,              3
  UNION ALL SELECT 'Botines chelsea marrones',             'CHELSEA_BOOTS',            'SOLID',         'SUEDE',           NULL,             3,              4
  UNION ALL SELECT 'Zapatos oxford negros',                'OXFORD_SHOES',             'SOLID',         'LEATHER',         NULL,             5,              3
  UNION ALL SELECT 'Cinturón marrón',                      'BELT',                     'SOLID',         'LEATHER',         NULL,             3,              3
  UNION ALL SELECT 'Vestido midi de flores',               'CASUAL_DRESS',             'FLORAL',        'VISCOSE',         'REGULAR',        2,              1
  UNION ALL SELECT 'Mochila negra',                        'BACKPACK',                 'SOLID',         'CANVAS',          NULL,             1,              3
) AS g
JOIN categories c ON c.code = g.cat
LEFT JOIN patterns  p ON p.code = g.pat
LEFT JOIN materials m ON m.code = g.mat;

-- Colores (principal + secundarios)
INSERT INTO garment_colors (garment_id, color_id, percentage, is_primary)
SELECT g.id, col.id, x.pct, x.prim
FROM garments g
JOIN (
            SELECT 'Camiseta blanca básica'    AS name, 'WHITE'        AS col, 100 AS pct, TRUE  AS prim
  UNION ALL SELECT 'Camiseta negra',                    'BLACK',               100,        TRUE
  UNION ALL SELECT 'Camisa oxford azul claro',          'LIGHT_BLUE',          100,        TRUE
  UNION ALL SELECT 'Camisa de cuadros',                 'BURGUNDY',             60,        TRUE
  UNION ALL SELECT 'Camisa de cuadros',                 'NAVY',                 40,        FALSE
  UNION ALL SELECT 'Jersey gris de lana',               'GREY',                100,        TRUE
  UNION ALL SELECT 'Sudadera verde botella',            'BOTTLE_GREEN',        100,        TRUE
  UNION ALL SELECT 'Vaqueros azul oscuro',              'DENIM_BLUE',          100,        TRUE
  UNION ALL SELECT 'Chinos beige',                      'BEIGE',               100,        TRUE
  UNION ALL SELECT 'Pantalón de traje negro',           'BLACK',               100,        TRUE
  UNION ALL SELECT 'Bermudas azul marino',              'NAVY',                100,        TRUE
  UNION ALL SELECT 'Americana azul marino',             'NAVY',                100,        TRUE
  UNION ALL SELECT 'Cazadora vaquera',                  'DENIM_BLUE',          100,        TRUE
  UNION ALL SELECT 'Abrigo camel',                      'CAMEL',               100,        TRUE
  UNION ALL SELECT 'Zapatillas blancas de piel',        'WHITE',               100,        TRUE
  UNION ALL SELECT 'Botines chelsea marrones',          'BROWN',               100,        TRUE
  UNION ALL SELECT 'Zapatos oxford negros',             'BLACK',               100,        TRUE
  UNION ALL SELECT 'Cinturón marrón',                   'BROWN',               100,        TRUE
  UNION ALL SELECT 'Vestido midi de flores',            'PINK',                 55,        TRUE
  UNION ALL SELECT 'Vestido midi de flores',            'GREEN',                30,        FALSE
  UNION ALL SELECT 'Vestido midi de flores',            'OFF_WHITE',            15,        FALSE
  UNION ALL SELECT 'Mochila negra',                     'BLACK',               100,        TRUE
) AS x ON x.name = g.name AND g.user_id = @demo
JOIN colors col ON col.code = x.col;

-- Estilos
INSERT INTO garment_styles (garment_id, style_id)
SELECT g.id, s.id
FROM garments g
JOIN (
            SELECT 'Camiseta blanca básica' AS name, 'CASUAL' AS sty
  UNION ALL SELECT 'Camiseta blanca básica',         'MINIMALIST'
  UNION ALL SELECT 'Camiseta negra',                 'CASUAL'
  UNION ALL SELECT 'Camiseta negra',                 'ROCK'
  UNION ALL SELECT 'Camisa oxford azul claro',       'SMART_CASUAL'
  UNION ALL SELECT 'Camisa oxford azul claro',       'CLASSIC'
  UNION ALL SELECT 'Camisa de cuadros',              'CASUAL'
  UNION ALL SELECT 'Jersey gris de lana',            'MINIMALIST'
  UNION ALL SELECT 'Jersey gris de lana',            'CLASSIC'
  UNION ALL SELECT 'Sudadera verde botella',         'STREETWEAR'
  UNION ALL SELECT 'Sudadera verde botella',         'CASUAL'
  UNION ALL SELECT 'Vaqueros azul oscuro',           'CASUAL'
  UNION ALL SELECT 'Chinos beige',                   'SMART_CASUAL'
  UNION ALL SELECT 'Pantalón de traje negro',        'BUSINESS'
  UNION ALL SELECT 'Pantalón de traje negro',        'FORMAL'
  UNION ALL SELECT 'Bermudas azul marino',           'CASUAL'
  UNION ALL SELECT 'Americana azul marino',          'SMART_CASUAL'
  UNION ALL SELECT 'Americana azul marino',          'BUSINESS'
  UNION ALL SELECT 'Cazadora vaquera',               'CASUAL'
  UNION ALL SELECT 'Cazadora vaquera',               'STREETWEAR'
  UNION ALL SELECT 'Abrigo camel',                   'CLASSIC'
  UNION ALL SELECT 'Zapatillas blancas de piel',     'MINIMALIST'
  UNION ALL SELECT 'Zapatillas blancas de piel',     'CASUAL'
  UNION ALL SELECT 'Botines chelsea marrones',       'SMART_CASUAL'
  UNION ALL SELECT 'Zapatos oxford negros',          'FORMAL'
  UNION ALL SELECT 'Cinturón marrón',                'CLASSIC'
  UNION ALL SELECT 'Vestido midi de flores',         'ROMANTIC'
  UNION ALL SELECT 'Vestido midi de flores',         'BOHEMIAN'
  UNION ALL SELECT 'Mochila negra',                  'CASUAL'
) AS x ON x.name = g.name AND g.user_id = @demo
JOIN styles s ON s.code = x.sty;

-- Temporadas: todas las prendas valen todo el año salvo las indicadas
INSERT INTO garment_seasons (garment_id, season)
SELECT g.id, se.season
FROM garments g
CROSS JOIN (SELECT 'SPRING' AS season UNION ALL SELECT 'SUMMER' UNION ALL SELECT 'AUTUMN' UNION ALL SELECT 'WINTER') AS se
WHERE g.user_id = @demo
  AND NOT (g.name IN ('Jersey gris de lana','Abrigo camel','Botines chelsea marrones','Camisa de cuadros','Sudadera verde botella') AND se.season = 'SUMMER')
  AND NOT (g.name = 'Abrigo camel' AND se.season IN ('SPRING'))
  AND NOT (g.name IN ('Bermudas azul marino','Vestido midi de flores') AND se.season IN ('AUTUMN','WINTER'))
  AND NOT (g.name = 'Americana azul marino' AND se.season = 'SUMMER');

-- ---------------------------------------------------------------------
-- Un outfit guardado de ejemplo
-- ---------------------------------------------------------------------
INSERT INTO outfits (public_id, user_id, name, source, status, occasion_id, score, algorithm_version, combination_hash, is_favorite)
SELECT UUID(), @demo, 'Oficina smart casual', 'MANUAL', 'SAVED', o.id, 86.50, 'manual',
       SHA2((SELECT GROUP_CONCAT(g.id ORDER BY g.id SEPARATOR ',')
               FROM garments g
              WHERE g.user_id = @demo
                AND g.name IN ('Camisa oxford azul claro','Chinos beige','Americana azul marino','Botines chelsea marrones','Cinturón marrón')), 256),
       TRUE
FROM occasions o WHERE o.code = 'WORK_CASUAL';
SET @outfit := LAST_INSERT_ID();

INSERT INTO outfit_items (outfit_id, garment_id, slot, layer_order)
SELECT @outfit, g.id, c.slot, c.layer_level
FROM garments g JOIN categories c ON c.id = g.category_id
WHERE g.user_id = @demo
  AND g.name IN ('Camisa oxford azul claro','Chinos beige','Americana azul marino','Botines chelsea marrones','Cinturón marrón');

-- Preferencias declaradas en el onboarding (arranque en frío)
INSERT INTO user_preferences (user_id, feature_type, feature_key, weight, source, interactions) VALUES
 (@demo, 'STYLE', 'SMART_CASUAL', 1.5000, 'EXPLICIT', 1),
 (@demo, 'STYLE', 'MINIMALIST',   1.0000, 'EXPLICIT', 1),
 (@demo, 'COLOR', 'NAVY',         1.0000, 'EXPLICIT', 1),
 (@demo, 'COLOR', 'FUCHSIA',     -1.5000, 'EXPLICIT', 1);
