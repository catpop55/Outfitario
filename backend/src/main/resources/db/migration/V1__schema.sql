-- =====================================================================
--  OUTFITARIO · V1 · Esquema completo de la base de datos
-- ---------------------------------------------------------------------
--  SGBD objetivo : MySQL 8.0 o superior (probado en MySQL 9.1, WampServer)
--  Motor         : InnoDB (transacciones + claves foráneas)
--  Juego de car. : utf8mb4 (admite tildes, ñ y emojis)
--  Uso           : migración Flyway (src/main/resources/db/migration) o
--                  importación manual en phpMyAdmin sobre la BD `outfitario`.
--
--  Convenciones:
--   · Tablas en inglés, snake_case y en plural. Comentarios en español.
--   · PK `id BIGINT AUTO_INCREMENT`. Las entidades expuestas en la API
--     tienen además `public_id` (UUID) para no revelar IDs secuenciales.
--   · Valores enumerados como VARCHAR + CHECK (ampliables con una
--     migración sin reconstruir la tabla).
--   · Fechas en UTC con DATETIME(6).
--   · Fase: [F1] = MVP (Navidad 2026) · [F2] = v1.5 · [F3] = v2.0+
-- =====================================================================

SET NAMES utf8mb4;

-- =====================================================================
--  MÓDULO 1 · USUARIOS, SEGURIDAD Y CUMPLIMIENTO
-- =====================================================================

-- [F1] Cuentas de usuario
CREATE TABLE users (
  id                    BIGINT       NOT NULL AUTO_INCREMENT,
  public_id             CHAR(36)     NOT NULL COMMENT 'UUID expuesto en la API',
  email                 VARCHAR(254) NOT NULL,
  password_hash         VARCHAR(255) NULL     COMMENT 'BCrypt/Argon2. NULL si solo usa login social',
  display_name          VARCHAR(60)  NOT NULL,
  birth_date            DATE         NOT NULL COMMENT 'Solo para comprobar mayoría de edad (+18)',
  fashion_preference    VARCHAR(20)  NOT NULL DEFAULT 'BOTH' COMMENT 'Tipo de moda que quiere ver, no el género',
  locale                VARCHAR(10)  NOT NULL DEFAULT 'es-ES',
  timezone              VARCHAR(50)  NOT NULL DEFAULT 'Europe/Madrid',
  country_code          CHAR(2)      NOT NULL DEFAULT 'ES',
  status                VARCHAR(30)  NOT NULL DEFAULT 'PENDING_VERIFICATION',
  email_verified_at     DATETIME(6)  NULL,
  last_login_at         DATETIME(6)  NULL,
  failed_login_attempts INT          NOT NULL DEFAULT 0,
  locked_until          DATETIME(6)  NULL     COMMENT 'Bloqueo temporal por intentos fallidos',
  created_at            DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at            DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  deleted_at            DATETIME(6)  NULL     COMMENT 'Solicitud de baja (periodo de gracia antes del borrado físico)',
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_public_id (public_id),
  UNIQUE KEY uk_users_email (email),
  KEY idx_users_status (status),
  CONSTRAINT chk_users_fashion_preference CHECK (fashion_preference IN ('MENSWEAR','WOMENSWEAR','BOTH')),
  CONSTRAINT chk_users_status CHECK (status IN ('PENDING_VERIFICATION','ACTIVE','SUSPENDED','PENDING_DELETION')),
  CONSTRAINT chk_users_failed_attempts CHECK (failed_login_attempts >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Cuentas de usuario';

-- [F1] Roles de autorización
CREATE TABLE roles (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  name        VARCHAR(30) NOT NULL COMMENT 'ROLE_USER, ROLE_ADMIN',
  description VARCHAR(150) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_roles_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Roles de Spring Security';

-- [F1] Relación N:M usuarios-roles
CREATE TABLE user_roles (
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  PRIMARY KEY (user_id, role_id),
  KEY idx_user_roles_role (role_id),
  CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Roles asignados a cada usuario';

-- [F2] Identidades externas (login con Google / Apple)
CREATE TABLE user_identities (
  id               BIGINT       NOT NULL AUTO_INCREMENT,
  user_id          BIGINT       NOT NULL,
  provider         VARCHAR(20)  NOT NULL,
  provider_subject VARCHAR(255) NOT NULL COMMENT 'Identificador del usuario en el proveedor (claim sub)',
  created_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_identities_provider_subject (provider, provider_subject),
  KEY idx_user_identities_user (user_id),
  CONSTRAINT fk_user_identities_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT chk_user_identities_provider CHECK (provider IN ('GOOGLE','APPLE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Cuentas vinculadas de proveedores OAuth2/OIDC';

-- [F1] Refresh tokens (rotación + detección de reutilización)
CREATE TABLE refresh_tokens (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  user_id        BIGINT       NOT NULL,
  token_hash     CHAR(64)     NOT NULL COMMENT 'SHA-256 del token; el token en claro nunca se guarda',
  family_id      CHAR(36)     NOT NULL COMMENT 'Cadena de rotación: si se reutiliza uno revocado se revoca toda la familia',
  expires_at     DATETIME(6)  NOT NULL,
  revoked_at     DATETIME(6)  NULL,
  replaced_by_id BIGINT       NULL,
  user_agent     VARCHAR(255) NULL,
  created_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_refresh_tokens_hash (token_hash),
  KEY idx_refresh_tokens_user (user_id),
  KEY idx_refresh_tokens_family (family_id),
  KEY idx_refresh_tokens_expires (expires_at),
  CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_refresh_tokens_replaced_by FOREIGN KEY (replaced_by_id) REFERENCES refresh_tokens (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Sesiones de larga duración';

-- [F1] Tokens de un solo uso (verificar email, restablecer contraseña...)
CREATE TABLE verification_tokens (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  user_id    BIGINT      NOT NULL,
  token_hash CHAR(64)    NOT NULL,
  purpose    VARCHAR(30) NOT NULL,
  expires_at DATETIME(6) NOT NULL,
  used_at    DATETIME(6) NULL,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_verification_tokens_hash (token_hash),
  KEY idx_verification_tokens_user_purpose (user_id, purpose),
  CONSTRAINT fk_verification_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT chk_verification_tokens_purpose CHECK (purpose IN ('EMAIL_VERIFICATION','PASSWORD_RESET','EMAIL_CHANGE','ACCOUNT_DELETION'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Tokens temporales enviados por email';

-- [F1] Versiones de los textos legales
CREATE TABLE legal_documents (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  doc_type     VARCHAR(30)  NOT NULL,
  version      VARCHAR(20)  NOT NULL,
  locale       VARCHAR(10)  NOT NULL DEFAULT 'es-ES',
  url          VARCHAR(500) NOT NULL,
  content_hash CHAR(64)     NULL COMMENT 'SHA-256 del texto publicado (prueba de qué se aceptó)',
  published_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  is_current   BOOLEAN      NOT NULL DEFAULT FALSE,
  PRIMARY KEY (id),
  UNIQUE KEY uk_legal_documents_type_version_locale (doc_type, version, locale),
  CONSTRAINT chk_legal_documents_type CHECK (doc_type IN ('TERMS','PRIVACY','COOKIES','AI_NOTICE','ACCEPTABLE_USE','SUBSCRIPTION_TERMS'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Aviso legal, privacidad, cookies, términos...';

-- [F1] Registro de consentimientos (solo inserciones: sirve de prueba ante la AEPD)
CREATE TABLE user_consents (
  id                BIGINT       NOT NULL AUTO_INCREMENT,
  user_id           BIGINT       NOT NULL,
  consent_type      VARCHAR(40)  NOT NULL,
  granted           BOOLEAN      NOT NULL COMMENT 'TRUE = otorga · FALSE = retira',
  legal_document_id BIGINT       NULL,
  source            VARCHAR(20)  NOT NULL DEFAULT 'WEB',
  user_agent        VARCHAR(255) NULL,
  created_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_user_consents_user_type (user_id, consent_type, created_at),
  KEY idx_user_consents_document (legal_document_id),
  CONSTRAINT fk_user_consents_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_user_consents_document FOREIGN KEY (legal_document_id) REFERENCES legal_documents (id) ON DELETE RESTRICT,
  CONSTRAINT chk_user_consents_type CHECK (consent_type IN ('TERMS','PRIVACY','BODY_PHOTO_PROCESSING','AI_GARMENT_ANALYSIS','VIRTUAL_TRY_ON','PERSONALIZATION','MARKETING_EMAIL','ANALYTICS')),
  CONSTRAINT chk_user_consents_source CHECK (source IN ('WEB','PWA','ANDROID','IOS'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Historial de consentimientos RGPD';

-- [F1] Preferencias de la aplicación (1:1 con users)
CREATE TABLE user_settings (
  user_id              BIGINT       NOT NULL,
  theme                VARCHAR(10)  NOT NULL DEFAULT 'SYSTEM',
  notifications_email  BOOLEAN      NOT NULL DEFAULT TRUE,
  notifications_push   BOOLEAN      NOT NULL DEFAULT FALSE,
  weather_enabled      BOOLEAN      NOT NULL DEFAULT FALSE,
  weather_city         VARCHAR(100) NULL,
  weather_lat          DECIMAL(5,2) NULL COMMENT 'Redondeada a 2 decimales (~1 km) por privacidad',
  weather_lon          DECIMAL(6,2) NULL,
  colorblind_mode      BOOLEAN      NOT NULL DEFAULT FALSE COMMENT 'Muestra el nombre de cada color',
  updated_at           DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (user_id),
  CONSTRAINT fk_user_settings_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT chk_user_settings_theme CHECK (theme IN ('SYSTEM','LIGHT','DARK'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Ajustes de la app por usuario';

-- [F1] Auditoría de acciones sensibles (sin datos personales en claro)
CREATE TABLE audit_logs (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  user_id     BIGINT      NULL,
  actor_type  VARCHAR(10) NOT NULL DEFAULT 'USER',
  action      VARCHAR(60) NOT NULL COMMENT 'LOGIN_OK, LOGIN_FAILED, PASSWORD_CHANGED, DATA_EXPORTED...',
  entity_type VARCHAR(40) NULL,
  entity_id   BIGINT      NULL,
  metadata    JSON        NULL,
  ip_hash     CHAR(64)    NULL COMMENT 'Hash con sal de la IP (seudonimizada)',
  created_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_audit_logs_user_date (user_id, created_at),
  KEY idx_audit_logs_action_date (action, created_at),
  CONSTRAINT fk_audit_logs_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL,
  CONSTRAINT chk_audit_logs_actor CHECK (actor_type IN ('USER','ADMIN','SYSTEM'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Registro de seguridad';

-- [F1] Solicitudes de derechos RGPD (acceso, portabilidad, supresión...)
CREATE TABLE gdpr_requests (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  user_id         BIGINT       NULL     COMMENT 'NULL tras completar una supresión',
  email_hash      CHAR(64)     NOT NULL COMMENT 'Para poder acreditar que se atendió la solicitud',
  request_type    VARCHAR(20)  NOT NULL,
  status          VARCHAR(20)  NOT NULL DEFAULT 'RECEIVED',
  export_file_key VARCHAR(255) NULL,
  requested_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  due_at          DATETIME(6)  NOT NULL COMMENT 'Plazo legal: 1 mes',
  completed_at    DATETIME(6)  NULL,
  notes           VARCHAR(500) NULL,
  PRIMARY KEY (id),
  KEY idx_gdpr_requests_user (user_id),
  KEY idx_gdpr_requests_status_due (status, due_at),
  CONSTRAINT fk_gdpr_requests_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL,
  CONSTRAINT chk_gdpr_requests_type CHECK (request_type IN ('ACCESS','PORTABILITY','RECTIFICATION','ERASURE','RESTRICTION','OBJECTION')),
  CONSTRAINT chk_gdpr_requests_status CHECK (status IN ('RECEIVED','IN_PROGRESS','COMPLETED','REJECTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Ejercicio de derechos de protección de datos';

-- [F2] Notificaciones dentro de la app
CREATE TABLE notifications (
  id         BIGINT       NOT NULL AUTO_INCREMENT,
  user_id    BIGINT       NOT NULL,
  type       VARCHAR(40)  NOT NULL COMMENT 'OUTFIT_OF_THE_DAY, TRYON_READY, GAP_DETECTED...',
  title_key  VARCHAR(100) NOT NULL COMMENT 'Clave i18n del título',
  payload    JSON         NULL,
  read_at    DATETIME(6)  NULL,
  created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_notifications_user_read (user_id, read_at),
  CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Avisos para el usuario';

-- =====================================================================
--  MÓDULO 2 · PERFIL DE ESTILO Y AVATAR
-- =====================================================================

-- [F1] Perfil de estilo (1:1 con users). Todo autodeclarado y opcional.
CREATE TABLE user_profiles (
  user_id                 BIGINT       NOT NULL,
  height_cm               SMALLINT     NULL,
  body_shape              VARCHAR(30)  NULL COMMENT 'Autodeclarado; nunca se infiere de las fotos',
  skin_undertone          VARCHAR(10)  NULL COMMENT 'Subtono para colorimetría (cálido/frío/neutro), autodeclarado',
  color_season            VARCHAR(10)  NULL COMMENT 'Estación de color: SPRING, SUMMER, AUTUMN, WINTER',
  preferred_fit           VARCHAR(20)  NULL,
  top_size                VARCHAR(10)  NULL,
  bottom_size             VARCHAR(10)  NULL,
  shoe_size_eu            DECIMAL(3,1) NULL,
  budget_level            VARCHAR(10)  NULL,
  onboarding_completed_at DATETIME(6)  NULL,
  updated_at              DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (user_id),
  CONSTRAINT fk_user_profiles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT chk_user_profiles_height CHECK (height_cm IS NULL OR height_cm BETWEEN 100 AND 250),
  CONSTRAINT chk_user_profiles_body_shape CHECK (body_shape IS NULL OR body_shape IN ('RECTANGLE','TRIANGLE','INVERTED_TRIANGLE','HOURGLASS','OVAL','PREFER_NOT_TO_SAY')),
  CONSTRAINT chk_user_profiles_undertone CHECK (skin_undertone IS NULL OR skin_undertone IN ('WARM','COOL','NEUTRAL')),
  CONSTRAINT chk_user_profiles_season CHECK (color_season IS NULL OR color_season IN ('SPRING','SUMMER','AUTUMN','WINTER')),
  CONSTRAINT chk_user_profiles_fit CHECK (preferred_fit IS NULL OR preferred_fit IN ('SLIM','REGULAR','RELAXED','OVERSIZED')),
  CONSTRAINT chk_user_profiles_budget CHECK (budget_level IS NULL OR budget_level IN ('LOW','MEDIUM','HIGH'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Perfil de estilo del usuario';

-- [F1] Fotos del usuario (cuerpo entero) para avatar y probador virtual
CREATE TABLE user_photos (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  public_id   CHAR(36)     NOT NULL,
  user_id     BIGINT       NOT NULL,
  photo_type  VARCHAR(20)  NOT NULL,
  storage_key VARCHAR(255) NOT NULL COMMENT 'Ruta en el almacenamiento privado (nunca pública)',
  mime_type   VARCHAR(30)  NOT NULL,
  width_px    INT          NOT NULL,
  height_px   INT          NOT NULL,
  size_bytes  INT          NOT NULL,
  sha256      CHAR(64)     NOT NULL,
  created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_photos_public_id (public_id),
  KEY idx_user_photos_user (user_id),
  CONSTRAINT fk_user_photos_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT chk_user_photos_type CHECK (photo_type IN ('FULL_BODY_FRONT','FULL_BODY_SIDE','HALF_BODY')),
  CONSTRAINT chk_user_photos_mime CHECK (mime_type IN ('image/jpeg','image/png','image/webp'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Fotos personales (dato delicado: almacenamiento privado)';

-- [F1] Avatar del usuario
CREATE TABLE avatars (
  id             BIGINT      NOT NULL AUTO_INCREMENT,
  user_id        BIGINT      NOT NULL,
  avatar_type    VARCHAR(20) NOT NULL DEFAULT 'ILLUSTRATED_2D',
  base_photo_id  BIGINT      NULL COMMENT 'Foto base si el avatar es fotográfico',
  body_template  VARCHAR(30) NOT NULL DEFAULT 'NEUTRAL_REGULAR',
  skin_tone_hex  CHAR(7)     NULL COMMENT 'Tono de la ilustración elegido por el usuario',
  hair_style     VARCHAR(30) NULL,
  hair_color_hex CHAR(7)     NULL,
  config         JSON        NULL COMMENT 'Parámetros extra de dibujo (ampliable sin migraciones)',
  is_active      BOOLEAN     NOT NULL DEFAULT TRUE,
  created_at     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_avatars_user_active (user_id, is_active),
  KEY idx_avatars_photo (base_photo_id),
  CONSTRAINT fk_avatars_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_avatars_photo FOREIGN KEY (base_photo_id) REFERENCES user_photos (id) ON DELETE SET NULL,
  CONSTRAINT chk_avatars_type CHECK (avatar_type IN ('ILLUSTRATED_2D','PHOTO_BASED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Avatar 2D o fotográfico';

-- =====================================================================
--  MÓDULO 3 · CATÁLOGOS (datos maestros; las etiquetas se traducen con i18n)
-- =====================================================================

-- [F1] Categorías jerárquicas de prendas
CREATE TABLE categories (
  id                BIGINT      NOT NULL AUTO_INCREMENT,
  parent_id         BIGINT      NULL,
  code              VARCHAR(40) NOT NULL COMMENT 'Clave estable; el nombre visible sale de i18n (catalog.category.CODE)',
  slot              VARCHAR(20) NOT NULL COMMENT 'Hueco que ocupa en un outfit',
  layer_level       TINYINT     NOT NULL DEFAULT 0 COMMENT 'Orden de dibujo en el avatar',
  target            VARCHAR(12) NOT NULL DEFAULT 'UNISEX',
  default_formality TINYINT     NOT NULL DEFAULT 3,
  default_warmth    TINYINT     NOT NULL DEFAULT 3,
  sort_order        SMALLINT    NOT NULL DEFAULT 0,
  is_active         BOOLEAN     NOT NULL DEFAULT TRUE,
  PRIMARY KEY (id),
  UNIQUE KEY uk_categories_code (code),
  KEY idx_categories_parent (parent_id),
  KEY idx_categories_slot (slot),
  CONSTRAINT fk_categories_parent FOREIGN KEY (parent_id) REFERENCES categories (id) ON DELETE RESTRICT,
  CONSTRAINT chk_categories_slot CHECK (slot IN ('TOP','MIDLAYER','BOTTOM','ONE_PIECE','OUTERWEAR','FOOTWEAR','BAG','HEADWEAR','ACCESSORY')),
  CONSTRAINT chk_categories_target CHECK (target IN ('MENSWEAR','WOMENSWEAR','UNISEX')),
  CONSTRAINT chk_categories_formality CHECK (default_formality BETWEEN 1 AND 5),
  CONSTRAINT chk_categories_warmth CHECK (default_warmth BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Tipos de prenda (camiseta, vaquero, zapatilla...)';

-- [F1] Paleta de colores de referencia
CREATE TABLE colors (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  code       VARCHAR(30) NOT NULL,
  hex        CHAR(7)     NOT NULL,
  family     VARCHAR(10) NOT NULL COMMENT 'NEUTRAL, WARM, COOL, EARTH, METALLIC',
  is_neutral BOOLEAN     NOT NULL DEFAULT FALSE COMMENT 'Combina con casi todo',
  sort_order SMALLINT    NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_colors_code (code),
  CONSTRAINT chk_colors_hex CHECK (hex REGEXP '^#[0-9A-Fa-f]{6}$'),
  CONSTRAINT chk_colors_family CHECK (family IN ('NEUTRAL','WARM','COOL','EARTH','METALLIC'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Colores con nombre (el tono exacto detectado se guarda en garment_colors)';

-- [F1] Estampados
CREATE TABLE patterns (
  id       BIGINT      NOT NULL AUTO_INCREMENT,
  code     VARCHAR(30) NOT NULL,
  boldness TINYINT     NOT NULL DEFAULT 0 COMMENT '0 liso · 1 sutil · 2 medio · 3 llamativo',
  PRIMARY KEY (id),
  UNIQUE KEY uk_patterns_code (code),
  CONSTRAINT chk_patterns_boldness CHECK (boldness BETWEEN 0 AND 3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Liso, rayas, cuadros, flores...';

-- [F1] Materiales / tejidos
CREATE TABLE materials (
  id     BIGINT      NOT NULL AUTO_INCREMENT,
  code   VARCHAR(30) NOT NULL,
  warmth TINYINT     NOT NULL DEFAULT 3 COMMENT '1 muy fresco · 5 muy abrigado',
  PRIMARY KEY (id),
  UNIQUE KEY uk_materials_code (code),
  CONSTRAINT chk_materials_warmth CHECK (warmth BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Algodón, lino, lana, cuero...';

-- [F1] Estilos
CREATE TABLE styles (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  code       VARCHAR(30) NOT NULL,
  sort_order SMALLINT    NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_styles_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Casual, formal, streetwear, minimalista...';

-- [F1] Ocasiones de uso con su rango de formalidad
CREATE TABLE occasions (
  id            BIGINT      NOT NULL AUTO_INCREMENT,
  code          VARCHAR(30) NOT NULL,
  min_formality TINYINT     NOT NULL,
  max_formality TINYINT     NOT NULL,
  icon          VARCHAR(40) NULL COMMENT 'Nombre del icono (Material Symbols)',
  sort_order    SMALLINT    NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_occasions_code (code),
  CONSTRAINT chk_occasions_formality CHECK (min_formality BETWEEN 1 AND 5 AND max_formality BETWEEN 1 AND 5 AND min_formality <= max_formality)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Trabajo, cita, boda, deporte...';

-- [F1] Marcas (texto libre normalizado)
CREATE TABLE brands (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  name       VARCHAR(80) NOT NULL,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_brands_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Marcas introducidas por los usuarios';

-- [F1] Prendas básicas de referencia para detectar huecos en el armario
CREATE TABLE essential_items (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  code        VARCHAR(40) NOT NULL,
  category_id BIGINT      NOT NULL,
  color_id    BIGINT      NULL,
  pattern_id  BIGINT      NULL,
  style_id    BIGINT      NULL,
  target      VARCHAR(12) NOT NULL DEFAULT 'UNISEX',
  formality   TINYINT     NOT NULL DEFAULT 3,
  warmth      TINYINT     NOT NULL DEFAULT 3,
  priority    TINYINT     NOT NULL DEFAULT 3 COMMENT '1 imprescindible · 5 opcional',
  is_active   BOOLEAN     NOT NULL DEFAULT TRUE,
  PRIMARY KEY (id),
  UNIQUE KEY uk_essential_items_code (code),
  KEY idx_essential_items_category (category_id),
  KEY idx_essential_items_color (color_id),
  KEY idx_essential_items_pattern (pattern_id),
  KEY idx_essential_items_style (style_id),
  CONSTRAINT fk_essential_items_category FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE RESTRICT,
  CONSTRAINT fk_essential_items_color FOREIGN KEY (color_id) REFERENCES colors (id) ON DELETE RESTRICT,
  CONSTRAINT fk_essential_items_pattern FOREIGN KEY (pattern_id) REFERENCES patterns (id) ON DELETE RESTRICT,
  CONSTRAINT fk_essential_items_style FOREIGN KEY (style_id) REFERENCES styles (id) ON DELETE RESTRICT,
  CONSTRAINT chk_essential_items_target CHECK (target IN ('MENSWEAR','WOMENSWEAR','UNISEX')),
  CONSTRAINT chk_essential_items_formality CHECK (formality BETWEEN 1 AND 5),
  CONSTRAINT chk_essential_items_warmth CHECK (warmth BETWEEN 1 AND 5),
  CONSTRAINT chk_essential_items_priority CHECK (priority BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Fondo de armario de referencia';

-- =====================================================================
--  MÓDULO 4 · ARMARIO
-- =====================================================================

-- [F1] Prendas del usuario
CREATE TABLE garments (
  id                BIGINT        NOT NULL AUTO_INCREMENT,
  public_id         CHAR(36)      NOT NULL,
  user_id           BIGINT        NOT NULL,
  category_id       BIGINT        NOT NULL,
  brand_id          BIGINT        NULL,
  pattern_id        BIGINT        NULL,
  material_id       BIGINT        NULL,
  name              VARCHAR(80)   NULL,
  notes             VARCHAR(500)  NULL,
  fit               VARCHAR(20)   NULL,
  formality         TINYINT       NOT NULL DEFAULT 3 COMMENT '1 deportivo · 3 smart casual · 5 etiqueta',
  warmth            TINYINT       NOT NULL DEFAULT 3 COMMENT '1 muy fresco · 5 muy abrigado',
  size_label        VARCHAR(20)   NULL,
  purchase_price    DECIMAL(10,2) NULL,
  currency          CHAR(3)       NOT NULL DEFAULT 'EUR',
  purchased_on      DATE          NULL,
  status            VARCHAR(20)   NOT NULL DEFAULT 'DRAFT',
  archive_reason    VARCHAR(20)   NULL,
  is_favorite       BOOLEAN       NOT NULL DEFAULT FALSE,
  times_worn        INT           NOT NULL DEFAULT 0,
  last_worn_on      DATE          NULL,
  source            VARCHAR(20)   NOT NULL DEFAULT 'PHOTO',
  ai_confidence     DECIMAL(4,3)  NULL COMMENT 'Confianza global del análisis IA (0-1)',
  ai_analyzed_at    DATETIME(6)   NULL,
  user_confirmed_at DATETIME(6)   NULL COMMENT 'El usuario revisó los datos sugeridos',
  created_at        DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at        DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_garments_public_id (public_id),
  KEY idx_garments_user_status (user_id, status),
  KEY idx_garments_user_category (user_id, category_id),
  KEY idx_garments_category (category_id),
  KEY idx_garments_brand (brand_id),
  KEY idx_garments_pattern (pattern_id),
  KEY idx_garments_material (material_id),
  CONSTRAINT fk_garments_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_garments_category FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE RESTRICT,
  CONSTRAINT fk_garments_brand FOREIGN KEY (brand_id) REFERENCES brands (id) ON DELETE SET NULL,
  CONSTRAINT fk_garments_pattern FOREIGN KEY (pattern_id) REFERENCES patterns (id) ON DELETE SET NULL,
  CONSTRAINT fk_garments_material FOREIGN KEY (material_id) REFERENCES materials (id) ON DELETE SET NULL,
  CONSTRAINT chk_garments_fit CHECK (fit IS NULL OR fit IN ('SLIM','REGULAR','RELAXED','OVERSIZED')),
  CONSTRAINT chk_garments_formality CHECK (formality BETWEEN 1 AND 5),
  CONSTRAINT chk_garments_warmth CHECK (warmth BETWEEN 1 AND 5),
  CONSTRAINT chk_garments_price CHECK (purchase_price IS NULL OR purchase_price >= 0),
  CONSTRAINT chk_garments_status CHECK (status IN ('DRAFT','ACTIVE','IN_LAUNDRY','ARCHIVED','CANDIDATE')),
  CONSTRAINT chk_garments_archive_reason CHECK (archive_reason IS NULL OR archive_reason IN ('SOLD','DONATED','DISCARDED','LOST')),
  CONSTRAINT chk_garments_times_worn CHECK (times_worn >= 0),
  CONSTRAINT chk_garments_source CHECK (source IN ('PHOTO','MANUAL','SHOP_SCAN')),
  CONSTRAINT chk_garments_ai_confidence CHECK (ai_confidence IS NULL OR ai_confidence BETWEEN 0 AND 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Armario digital';

-- [F1] Imágenes de cada prenda (original, recortada sin fondo, miniatura)
CREATE TABLE garment_images (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  garment_id  BIGINT       NOT NULL,
  image_type  VARCHAR(20)  NOT NULL,
  storage_key VARCHAR(255) NOT NULL,
  mime_type   VARCHAR(30)  NOT NULL,
  width_px    INT          NOT NULL,
  height_px   INT          NOT NULL,
  size_bytes  INT          NOT NULL,
  created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_garment_images_garment_type (garment_id, image_type),
  CONSTRAINT fk_garment_images_garment FOREIGN KEY (garment_id) REFERENCES garments (id) ON DELETE CASCADE,
  CONSTRAINT chk_garment_images_type CHECK (image_type IN ('ORIGINAL','CUTOUT','THUMBNAIL')),
  CONSTRAINT chk_garment_images_mime CHECK (mime_type IN ('image/jpeg','image/png','image/webp'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Ficheros de imagen de las prendas';

-- [F1] Colores de cada prenda (N:M con porcentaje)
CREATE TABLE garment_colors (
  garment_id   BIGINT  NOT NULL,
  color_id     BIGINT  NOT NULL,
  percentage   TINYINT NOT NULL DEFAULT 100 COMMENT '% de superficie de la prenda',
  detected_hex CHAR(7) NULL COMMENT 'Tono exacto medido en la foto',
  is_primary   BOOLEAN NOT NULL DEFAULT FALSE,
  PRIMARY KEY (garment_id, color_id),
  KEY idx_garment_colors_color (color_id),
  CONSTRAINT fk_garment_colors_garment FOREIGN KEY (garment_id) REFERENCES garments (id) ON DELETE CASCADE,
  CONSTRAINT fk_garment_colors_color FOREIGN KEY (color_id) REFERENCES colors (id) ON DELETE RESTRICT,
  CONSTRAINT chk_garment_colors_percentage CHECK (percentage BETWEEN 1 AND 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Composición de color de la prenda';

-- [F1] Estilos de cada prenda (N:M)
CREATE TABLE garment_styles (
  garment_id BIGINT NOT NULL,
  style_id   BIGINT NOT NULL,
  PRIMARY KEY (garment_id, style_id),
  KEY idx_garment_styles_style (style_id),
  CONSTRAINT fk_garment_styles_garment FOREIGN KEY (garment_id) REFERENCES garments (id) ON DELETE CASCADE,
  CONSTRAINT fk_garment_styles_style FOREIGN KEY (style_id) REFERENCES styles (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Estilos a los que pertenece la prenda';

-- [F1] Temporadas de cada prenda
CREATE TABLE garment_seasons (
  garment_id BIGINT      NOT NULL,
  season     VARCHAR(10) NOT NULL,
  PRIMARY KEY (garment_id, season),
  CONSTRAINT fk_garment_seasons_garment FOREIGN KEY (garment_id) REFERENCES garments (id) ON DELETE CASCADE,
  CONSTRAINT chk_garment_seasons_season CHECK (season IN ('SPRING','SUMMER','AUTUMN','WINTER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Primavera, verano, otoño, invierno';

-- [F2] Etiquetas libres del usuario
CREATE TABLE tags (
  id      BIGINT      NOT NULL AUTO_INCREMENT,
  user_id BIGINT      NOT NULL,
  name    VARCHAR(40) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_tags_user_name (user_id, name),
  CONSTRAINT fk_tags_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Etiquetas personales (#viaje, #regalo...)';

-- [F2] Relación N:M prendas-etiquetas
CREATE TABLE garment_tags (
  garment_id BIGINT NOT NULL,
  tag_id     BIGINT NOT NULL,
  PRIMARY KEY (garment_id, tag_id),
  KEY idx_garment_tags_tag (tag_id),
  CONSTRAINT fk_garment_tags_garment FOREIGN KEY (garment_id) REFERENCES garments (id) ON DELETE CASCADE,
  CONSTRAINT fk_garment_tags_tag FOREIGN KEY (tag_id) REFERENCES tags (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Etiquetas asignadas a prendas';

-- =====================================================================
--  MÓDULO 5 · MODO TIENDA
-- =====================================================================

-- [F1] Escaneos de prendas en tienda (se borran solos a los 30 días)
CREATE TABLE shop_scans (
  id                     BIGINT        NOT NULL AUTO_INCREMENT,
  public_id              CHAR(36)      NOT NULL,
  user_id                BIGINT        NOT NULL,
  candidate_garment_id   BIGINT        NULL COMMENT 'Prenda en estado CANDIDATE creada a partir de la foto',
  store_name             VARCHAR(100)  NULL,
  price                  DECIMAL(10,2) NULL,
  currency               CHAR(3)       NOT NULL DEFAULT 'EUR',
  compatibility_score    DECIMAL(5,2)  NULL COMMENT '0-100',
  new_outfits_count      INT           NOT NULL DEFAULT 0 COMMENT 'Outfits nuevos que permitiría crear',
  similar_garments_count INT           NOT NULL DEFAULT 0 COMMENT 'Prendas parecidas que ya tiene',
  verdict                VARCHAR(20)   NULL,
  analysis               JSON          NULL COMMENT 'Detalle del cálculo y explicaciones',
  decision               VARCHAR(20)   NOT NULL DEFAULT 'UNDECIDED',
  created_at             DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  expires_at             DATETIME(6)   NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_shop_scans_public_id (public_id),
  KEY idx_shop_scans_user_date (user_id, created_at),
  KEY idx_shop_scans_candidate (candidate_garment_id),
  KEY idx_shop_scans_expires (expires_at),
  CONSTRAINT fk_shop_scans_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_shop_scans_candidate FOREIGN KEY (candidate_garment_id) REFERENCES garments (id) ON DELETE SET NULL,
  CONSTRAINT chk_shop_scans_price CHECK (price IS NULL OR price >= 0),
  CONSTRAINT chk_shop_scans_verdict CHECK (verdict IS NULL OR verdict IN ('RECOMMENDED','CONSIDER','NOT_RECOMMENDED')),
  CONSTRAINT chk_shop_scans_decision CHECK (decision IN ('UNDECIDED','BOUGHT','DISCARDED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Análisis de prendas vistas en tienda';

-- =====================================================================
--  MÓDULO 6 · OUTFITS, PROBADOR Y APRENDIZAJE
-- =====================================================================

-- [F1] Outfits (sugeridos por el motor o creados a mano)
CREATE TABLE outfits (
  id                BIGINT       NOT NULL AUTO_INCREMENT,
  public_id         CHAR(36)     NOT NULL,
  user_id           BIGINT       NOT NULL,
  name              VARCHAR(80)  NULL,
  source            VARCHAR(20)  NOT NULL DEFAULT 'GENERATED',
  status            VARCHAR(20)  NOT NULL DEFAULT 'SUGGESTED',
  occasion_id       BIGINT       NULL,
  season            VARCHAR(10)  NULL,
  target_temp_c     DECIMAL(4,1) NULL,
  score             DECIMAL(5,2) NULL COMMENT 'Puntuación 0-100 del motor',
  score_breakdown   JSON         NULL COMMENT 'Puntuación por criterio (color, estilo, clima...)',
  explanation       JSON         NULL COMMENT 'Claves i18n con los motivos de la recomendación',
  algorithm_version VARCHAR(20)  NULL,
  combination_hash  CHAR(64)     NOT NULL COMMENT 'SHA-256 de los IDs de prenda ordenados (detecta repetidos)',
  shop_scan_id      BIGINT       NULL,
  is_favorite       BOOLEAN      NOT NULL DEFAULT FALSE,
  created_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_outfits_public_id (public_id),
  KEY idx_outfits_user_status_date (user_id, status, created_at),
  KEY idx_outfits_user_combination (user_id, combination_hash),
  KEY idx_outfits_occasion (occasion_id),
  KEY idx_outfits_shop_scan (shop_scan_id),
  CONSTRAINT fk_outfits_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_outfits_occasion FOREIGN KEY (occasion_id) REFERENCES occasions (id) ON DELETE SET NULL,
  CONSTRAINT fk_outfits_shop_scan FOREIGN KEY (shop_scan_id) REFERENCES shop_scans (id) ON DELETE CASCADE,
  CONSTRAINT chk_outfits_source CHECK (source IN ('GENERATED','MANUAL','SHOP_SCAN')),
  CONSTRAINT chk_outfits_status CHECK (status IN ('SUGGESTED','SAVED','DISCARDED')),
  CONSTRAINT chk_outfits_season CHECK (season IS NULL OR season IN ('SPRING','SUMMER','AUTUMN','WINTER')),
  CONSTRAINT chk_outfits_score CHECK (score IS NULL OR score BETWEEN 0 AND 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Conjuntos de prendas';

-- [F1] Prendas que forman cada outfit
CREATE TABLE outfit_items (
  outfit_id   BIGINT      NOT NULL,
  garment_id  BIGINT      NOT NULL,
  slot        VARCHAR(20) NOT NULL,
  layer_order TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (outfit_id, garment_id),
  KEY idx_outfit_items_garment (garment_id),
  CONSTRAINT fk_outfit_items_outfit FOREIGN KEY (outfit_id) REFERENCES outfits (id) ON DELETE CASCADE,
  CONSTRAINT fk_outfit_items_garment FOREIGN KEY (garment_id) REFERENCES garments (id) ON DELETE CASCADE,
  CONSTRAINT chk_outfit_items_slot CHECK (slot IN ('TOP','MIDLAYER','BOTTOM','ONE_PIECE','OUTERWEAR','FOOTWEAR','BAG','HEADWEAR','ACCESSORY'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Composición de cada outfit';

-- [F1] Opiniones del usuario sobre los outfits (fuente del aprendizaje)
CREATE TABLE outfit_feedback (
  id            BIGINT      NOT NULL AUTO_INCREMENT,
  user_id       BIGINT      NOT NULL,
  outfit_id     BIGINT      NULL COMMENT 'NULL si el outfit se borró (el aprendizaje se conserva)',
  feedback_type VARCHAR(20) NOT NULL,
  reason        VARCHAR(30) NULL,
  rating        TINYINT     NULL,
  features      JSON        NOT NULL COMMENT 'Copia de las características del outfit en ese momento',
  created_at    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_outfit_feedback_user_date (user_id, created_at),
  KEY idx_outfit_feedback_outfit (outfit_id),
  CONSTRAINT fk_outfit_feedback_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_outfit_feedback_outfit FOREIGN KEY (outfit_id) REFERENCES outfits (id) ON DELETE SET NULL,
  CONSTRAINT chk_outfit_feedback_type CHECK (feedback_type IN ('LIKE','DISLIKE','SAVE','WEAR','SKIP','DISCARD')),
  CONSTRAINT chk_outfit_feedback_reason CHECK (reason IS NULL OR reason IN ('COLORS','STYLE','FORMALITY','WEATHER','COMFORT','NOT_MY_STYLE','REPEATED','OTHER')),
  CONSTRAINT chk_outfit_feedback_rating CHECK (rating IS NULL OR rating BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Me gusta / no me gusta / me lo he puesto';

-- [F1] Pesos aprendidos y declarados de las preferencias del usuario
CREATE TABLE user_preferences (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  user_id      BIGINT       NOT NULL,
  feature_type VARCHAR(20)  NOT NULL,
  feature_key  VARCHAR(100) NOT NULL COMMENT 'Ej.: NAVY, NAVY|WHITE, CASUAL, 152|318',
  weight       DECIMAL(7,4) NOT NULL DEFAULT 0 COMMENT 'Entre -3 y +3. Positivo = le gusta',
  source       VARCHAR(10)  NOT NULL DEFAULT 'LEARNED',
  interactions INT          NOT NULL DEFAULT 0,
  updated_at   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_preferences_feature (user_id, feature_type, feature_key),
  CONSTRAINT fk_user_preferences_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT chk_user_preferences_type CHECK (feature_type IN ('COLOR','COLOR_PAIR','STYLE','CATEGORY','PATTERN','MATERIAL','FORMALITY','GARMENT','GARMENT_PAIR','BRAND','OCCASION')),
  CONSTRAINT chk_user_preferences_weight CHECK (weight BETWEEN -3 AND 3),
  CONSTRAINT chk_user_preferences_source CHECK (source IN ('EXPLICIT','LEARNED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Modelo de gustos del usuario';

-- [F2] Calendario: outfits planificados y llevados
CREATE TABLE calendar_entries (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  user_id        BIGINT       NOT NULL,
  outfit_id      BIGINT       NULL,
  entry_date     DATE         NOT NULL,
  entry_type     VARCHAR(10)  NOT NULL,
  occasion_id    BIGINT       NULL,
  event_name     VARCHAR(100) NULL,
  weather_temp_c DECIMAL(4,1) NULL,
  notes          VARCHAR(500) NULL,
  created_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_calendar_entries_user_date (user_id, entry_date),
  KEY idx_calendar_entries_outfit (outfit_id),
  KEY idx_calendar_entries_occasion (occasion_id),
  CONSTRAINT fk_calendar_entries_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_calendar_entries_outfit FOREIGN KEY (outfit_id) REFERENCES outfits (id) ON DELETE SET NULL,
  CONSTRAINT fk_calendar_entries_occasion FOREIGN KEY (occasion_id) REFERENCES occasions (id) ON DELETE SET NULL,
  CONSTRAINT chk_calendar_entries_type CHECK (entry_type IN ('PLANNED','WORN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agenda de looks';

-- [F2] Imágenes del probador virtual generadas por IA
CREATE TABLE tryon_renders (
  id                 BIGINT       NOT NULL AUTO_INCREMENT,
  public_id          CHAR(36)     NOT NULL,
  user_id            BIGINT       NOT NULL,
  outfit_id          BIGINT       NULL,
  user_photo_id      BIGINT       NOT NULL,
  provider           VARCHAR(30)  NOT NULL,
  provider_job_id    VARCHAR(100) NULL,
  status             VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
  result_storage_key VARCHAR(255) NULL,
  error_code         VARCHAR(60)  NULL,
  cost_usd           DECIMAL(8,4) NULL,
  ai_generated       BOOLEAN      NOT NULL DEFAULT TRUE COMMENT 'Siempre TRUE: obliga a etiquetar la imagen (Reglamento de IA)',
  created_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  completed_at       DATETIME(6)  NULL,
  expires_at         DATETIME(6)  NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_tryon_renders_public_id (public_id),
  KEY idx_tryon_renders_user_date (user_id, created_at),
  KEY idx_tryon_renders_outfit (outfit_id),
  KEY idx_tryon_renders_photo (user_photo_id),
  KEY idx_tryon_renders_status (status),
  CONSTRAINT fk_tryon_renders_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_tryon_renders_outfit FOREIGN KEY (outfit_id) REFERENCES outfits (id) ON DELETE SET NULL,
  CONSTRAINT fk_tryon_renders_photo FOREIGN KEY (user_photo_id) REFERENCES user_photos (id) ON DELETE CASCADE,
  CONSTRAINT chk_tryon_renders_status CHECK (status IN ('PENDING','PROCESSING','COMPLETED','FAILED','EXPIRED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Resultados del probador virtual';

-- [F1] Huecos detectados en el armario
CREATE TABLE wardrobe_gaps (
  id                  BIGINT       NOT NULL AUTO_INCREMENT,
  user_id             BIGINT       NOT NULL,
  gap_type            VARCHAR(20)  NOT NULL,
  essential_item_id   BIGINT       NULL,
  occasion_id         BIGINT       NULL,
  unlock_count        INT          NOT NULL DEFAULT 0 COMMENT 'Outfits nuevos que desbloquearía',
  priority_score      DECIMAL(6,2) NOT NULL DEFAULT 0,
  status              VARCHAR(20)  NOT NULL DEFAULT 'OPEN',
  resolved_garment_id BIGINT       NULL,
  computed_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_wardrobe_gaps_user_status (user_id, status),
  KEY idx_wardrobe_gaps_essential (essential_item_id),
  KEY idx_wardrobe_gaps_occasion (occasion_id),
  KEY idx_wardrobe_gaps_garment (resolved_garment_id),
  CONSTRAINT fk_wardrobe_gaps_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_wardrobe_gaps_essential FOREIGN KEY (essential_item_id) REFERENCES essential_items (id) ON DELETE CASCADE,
  CONSTRAINT fk_wardrobe_gaps_occasion FOREIGN KEY (occasion_id) REFERENCES occasions (id) ON DELETE CASCADE,
  CONSTRAINT fk_wardrobe_gaps_garment FOREIGN KEY (resolved_garment_id) REFERENCES garments (id) ON DELETE SET NULL,
  CONSTRAINT chk_wardrobe_gaps_type CHECK (gap_type IN ('ESSENTIAL_ITEM','OCCASION_UNCOVERED')),
  CONSTRAINT chk_wardrobe_gaps_status CHECK (status IN ('OPEN','DISMISSED','RESOLVED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Qué le falta al armario';

-- =====================================================================
--  MÓDULO 7 · NEGOCIO Y PLATAFORMA
-- =====================================================================

-- [F2] Planes de suscripción
CREATE TABLE plans (
  id               BIGINT      NOT NULL AUTO_INCREMENT,
  code             VARCHAR(30) NOT NULL,
  price_cents      INT         NOT NULL DEFAULT 0 COMMENT 'IVA incluido',
  currency         CHAR(3)     NOT NULL DEFAULT 'EUR',
  billing_interval VARCHAR(10) NOT NULL DEFAULT 'NONE',
  is_active        BOOLEAN     NOT NULL DEFAULT TRUE,
  created_at       DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_plans_code (code),
  CONSTRAINT chk_plans_price CHECK (price_cents >= 0),
  CONSTRAINT chk_plans_interval CHECK (billing_interval IN ('NONE','MONTH','YEAR'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Gratis, Premium mensual, Premium anual';

-- [F2] Límites y funciones incluidas en cada plan (añadir una fila = nueva ventaja)
CREATE TABLE plan_entitlements (
  plan_id          BIGINT      NOT NULL,
  entitlement_code VARCHAR(40) NOT NULL,
  limit_value      INT         NULL COMMENT 'NULL = ilimitado',
  is_enabled       BOOLEAN     NOT NULL DEFAULT TRUE,
  PRIMARY KEY (plan_id, entitlement_code),
  CONSTRAINT fk_plan_entitlements_plan FOREIGN KEY (plan_id) REFERENCES plans (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MAX_GARMENTS, MONTHLY_TRY_ONS...';

-- [F2] Suscripciones de los usuarios
CREATE TABLE subscriptions (
  id                       BIGINT       NOT NULL AUTO_INCREMENT,
  user_id                  BIGINT       NOT NULL,
  plan_id                  BIGINT       NOT NULL,
  status                   VARCHAR(20)  NOT NULL,
  provider                 VARCHAR(20)  NOT NULL DEFAULT 'INTERNAL',
  provider_customer_id     VARCHAR(100) NULL,
  provider_subscription_id VARCHAR(100) NULL,
  current_period_start     DATETIME(6)  NULL,
  current_period_end       DATETIME(6)  NULL,
  cancel_at_period_end     BOOLEAN      NOT NULL DEFAULT FALSE,
  canceled_at              DATETIME(6)  NULL,
  created_at               DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at               DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_subscriptions_provider_id (provider, provider_subscription_id),
  KEY idx_subscriptions_user_status (user_id, status),
  KEY idx_subscriptions_plan (plan_id),
  CONSTRAINT fk_subscriptions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_subscriptions_plan FOREIGN KEY (plan_id) REFERENCES plans (id) ON DELETE RESTRICT,
  CONSTRAINT chk_subscriptions_status CHECK (status IN ('TRIALING','ACTIVE','PAST_DUE','CANCELED','EXPIRED')),
  CONSTRAINT chk_subscriptions_provider CHECK (provider IN ('INTERNAL','STRIPE','APP_STORE','GOOGLE_PLAY'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Estado de la suscripción';

-- [F3] Pagos (NUNCA se guardan datos de tarjeta: los gestiona la pasarela)
CREATE TABLE payments (
  id                  BIGINT       NOT NULL AUTO_INCREMENT,
  subscription_id     BIGINT       NOT NULL,
  amount_cents        INT          NOT NULL,
  currency            CHAR(3)      NOT NULL DEFAULT 'EUR',
  status              VARCHAR(20)  NOT NULL,
  provider_payment_id VARCHAR(100) NOT NULL,
  invoice_url         VARCHAR(500) NULL,
  paid_at             DATETIME(6)  NULL,
  created_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_payments_provider_payment (provider_payment_id),
  KEY idx_payments_subscription (subscription_id),
  CONSTRAINT fk_payments_subscription FOREIGN KEY (subscription_id) REFERENCES subscriptions (id) ON DELETE CASCADE,
  CONSTRAINT chk_payments_amount CHECK (amount_cents >= 0),
  CONSTRAINT chk_payments_status CHECK (status IN ('PENDING','SUCCEEDED','FAILED','REFUNDED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Historial de cobros';

-- [F1] Contadores de uso mensual (para límites y control de costes)
CREATE TABLE usage_counters (
  user_id     BIGINT      NOT NULL,
  metric_code VARCHAR(40) NOT NULL COMMENT 'AI_ANALYSIS, TRY_ON, SHOP_SCAN...',
  period      CHAR(7)     NOT NULL COMMENT 'YYYY-MM',
  used        INT         NOT NULL DEFAULT 0,
  PRIMARY KEY (user_id, metric_code, period),
  CONSTRAINT fk_usage_counters_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT chk_usage_counters_used CHECK (used >= 0),
  CONSTRAINT chk_usage_counters_period CHECK (period REGEXP '^[0-9]{4}-(0[1-9]|1[0-2])$')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Consumo mensual por usuario';

-- [F1] Interruptores de funcionalidades (activar/desactivar sin desplegar)
CREATE TABLE feature_flags (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  code            VARCHAR(50)  NOT NULL,
  description     VARCHAR(200) NULL,
  is_enabled      BOOLEAN      NOT NULL DEFAULT FALSE,
  rollout_percent TINYINT      NOT NULL DEFAULT 100 COMMENT '% de usuarios que la ven',
  updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_feature_flags_code (code),
  CONSTRAINT chk_feature_flags_rollout CHECK (rollout_percent BETWEEN 0 AND 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Feature toggles';

-- [F1] Registro de llamadas a servicios de IA (solo metadatos, nunca imágenes ni textos)
CREATE TABLE ai_requests (
  id            BIGINT        NOT NULL AUTO_INCREMENT,
  user_id       BIGINT        NULL,
  request_type  VARCHAR(30)   NOT NULL,
  provider      VARCHAR(30)   NOT NULL,
  model         VARCHAR(60)   NULL,
  status        VARCHAR(20)   NOT NULL,
  input_tokens  INT           NULL,
  output_tokens INT           NULL,
  cost_usd      DECIMAL(10,6) NULL,
  latency_ms    INT           NULL,
  error_code    VARCHAR(60)   NULL,
  created_at    DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_ai_requests_user_date (user_id, created_at),
  KEY idx_ai_requests_type_date (request_type, created_at),
  CONSTRAINT fk_ai_requests_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL,
  CONSTRAINT chk_ai_requests_type CHECK (request_type IN ('GARMENT_ANALYSIS','SHOP_ANALYSIS','BACKGROUND_REMOVAL','TRY_ON','STYLE_CHAT')),
  CONSTRAINT chk_ai_requests_status CHECK (status IN ('SUCCESS','ERROR','REFUSED','TIMEOUT','RATE_LIMITED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Costes y errores de IA';
