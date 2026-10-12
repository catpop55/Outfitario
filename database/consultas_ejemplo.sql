-- =====================================================================
--  OUTFITARIO · Consultas de ejemplo (útiles para la defensa y para depurar)
--  Ejecutar sobre la BD `outfitario` con los datos de demo cargados.
-- =====================================================================

SET @user := (SELECT id FROM users WHERE email = 'demo@outfitario.test');

-- 1. Armario activo con categoría, hueco y color principal
SELECT g.id, g.name, c.code AS categoria, c.slot AS hueco, col.code AS color_principal,
       g.formality AS formalidad, g.warmth AS abrigo
FROM garments g
JOIN categories c          ON c.id = g.category_id
LEFT JOIN garment_colors gc ON gc.garment_id = g.id AND gc.is_primary = TRUE
LEFT JOIN colors col        ON col.id = gc.color_id
WHERE g.user_id = @user AND g.status = 'ACTIVE'
ORDER BY c.sort_order, g.name;

-- 2. Prendas aptas para una ocasión y temporada (primer filtro del motor de outfits)
SET @occasion := (SELECT id FROM occasions WHERE code = 'WORK_CASUAL');
SELECT c.slot, g.name, g.formality
FROM garments g
JOIN categories c ON c.id = g.category_id
JOIN occasions o  ON o.id = @occasion
WHERE g.user_id = @user
  AND g.status = 'ACTIVE'
  AND g.formality BETWEEN o.min_formality AND o.max_formality
  AND EXISTS (SELECT 1 FROM garment_seasons s WHERE s.garment_id = g.id AND s.season = 'AUTUMN')
ORDER BY c.slot, g.formality DESC;

-- 3. Número de prendas aptas por hueco (si falta un hueco obligatorio no hay outfit posible)
SELECT c.slot, COUNT(*) AS prendas
FROM garments g JOIN categories c ON c.id = g.category_id
WHERE g.user_id = @user AND g.status = 'ACTIVE'
GROUP BY c.slot
ORDER BY prendas DESC;

-- 4. Perfil de estilo del armario (% de prendas por estilo)
SELECT s.code AS estilo,
       COUNT(*) AS prendas,
       ROUND(100 * COUNT(*) / (SELECT COUNT(*) FROM garments WHERE user_id = @user AND status = 'ACTIVE'), 1) AS porcentaje
FROM garment_styles gs
JOIN garments g ON g.id = gs.garment_id
JOIN styles s   ON s.id = gs.style_id
WHERE g.user_id = @user AND g.status = 'ACTIVE'
GROUP BY s.code
ORDER BY prendas DESC;

-- 5. Prendas infrautilizadas: no forman parte de ningún outfit guardado
SELECT g.name, g.times_worn
FROM garments g
WHERE g.user_id = @user AND g.status = 'ACTIVE'
  AND NOT EXISTS (
      SELECT 1 FROM outfit_items oi JOIN outfits o ON o.id = oi.outfit_id
      WHERE oi.garment_id = g.id AND o.status = 'SAVED')
ORDER BY g.times_worn, g.name;

-- 6. Coste por uso (solo prendas con precio)
SELECT g.name, g.purchase_price, g.times_worn,
       ROUND(g.purchase_price / GREATEST(g.times_worn, 1), 2) AS coste_por_uso
FROM garments g
WHERE g.user_id = @user AND g.purchase_price IS NOT NULL
ORDER BY coste_por_uso DESC;

-- 7. Fondo de armario: básicos que el usuario todavía no tiene (misma categoría y color)
SELECT e.code AS basico, c.code AS categoria, col.code AS color, e.priority AS prioridad
FROM essential_items e
JOIN categories c   ON c.id = e.category_id
LEFT JOIN colors col ON col.id = e.color_id
WHERE e.is_active = TRUE
  AND e.target IN ('UNISEX', (SELECT CASE fashion_preference WHEN 'BOTH' THEN 'UNISEX' ELSE fashion_preference END FROM users WHERE id = @user))
  AND NOT EXISTS (
      SELECT 1 FROM garments g
      JOIN garment_colors gc ON gc.garment_id = g.id AND gc.is_primary = TRUE
      WHERE g.user_id = @user AND g.status = 'ACTIVE'
        AND g.category_id = e.category_id
        AND (e.color_id IS NULL OR gc.color_id = e.color_id))
ORDER BY e.priority, e.code;

-- 8. Estado actual de cada consentimiento (último registro por tipo)
SELECT consent_type, granted, created_at
FROM (
  SELECT uc.*, ROW_NUMBER() OVER (PARTITION BY consent_type ORDER BY created_at DESC, id DESC) AS rn
  FROM user_consents uc WHERE uc.user_id = @user
) t
WHERE rn = 1;

-- 9. Límite del plan del usuario para una ventaja (sin suscripción = plan FREE)
SELECT p.code AS plan, pe.entitlement_code, pe.limit_value, pe.is_enabled
FROM plans p
JOIN plan_entitlements pe ON pe.plan_id = p.id
WHERE p.id = COALESCE(
        (SELECT s.plan_id FROM subscriptions s
          WHERE s.user_id = @user AND s.status IN ('ACTIVE','TRIALING')
          ORDER BY s.created_at DESC LIMIT 1),
        (SELECT id FROM plans WHERE code = 'FREE'))
  AND pe.entitlement_code = 'MONTHLY_AI_ANALYSES';

-- 10. Incrementar el contador de uso del mes de forma atómica (UPSERT)
INSERT INTO usage_counters (user_id, metric_code, period, used)
VALUES (@user, 'AI_ANALYSIS', DATE_FORMAT(UTC_DATE(), '%Y-%m'), 1)
ON DUPLICATE KEY UPDATE used = used + 1;

-- 11. Coste de IA del mes por tipo de petición (panel de administración)
SELECT request_type, COUNT(*) AS peticiones, ROUND(SUM(cost_usd), 4) AS coste_usd,
       ROUND(AVG(latency_ms)) AS latencia_media_ms
FROM ai_requests
WHERE created_at >= DATE_FORMAT(UTC_DATE(), '%Y-%m-01')
GROUP BY request_type;
