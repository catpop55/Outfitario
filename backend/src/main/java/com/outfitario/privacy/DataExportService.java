package com.outfitario.privacy;

import com.outfitario.audit.AuditLog;
import com.outfitario.audit.AuditLogRepository;
import com.outfitario.common.NotFoundException;
import com.outfitario.integration.storage.StorageService;
import com.outfitario.user.User;
import com.outfitario.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Exportación de todos los datos personales (RF-08, derechos de acceso y portabilidad, arts. 15 y 20 RGPD).
 * Devuelve un ZIP con datos.json (formato estructurado y legible por máquina), las fotos y un LEEME.txt.
 * Se genera en el momento: el armario de una persona son pocos megas. Exportar nunca se limita (RN-11).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DataExportService {

    /** Columnas que nunca salen del servidor: no son datos «del usuario», sino secretos o seudónimos internos. */
    private static final Set<String> HIDDEN_COLUMNS = Set.of("password_hash", "token_hash", "ip_hash", "email_hash");

    /** Apartado del JSON → consulta (siempre filtrada por el id del usuario). */
    private static final Map<String, String> SECTIONS = sections();

    private final UserRepository users;
    private final AuditLogRepository auditLogs;
    private final GdprRequests gdprRequests;
    private final StorageService storage;
    private final JdbcTemplate jdbc;
    private final JsonMapper json;
    private final Clock clock;

    public record Export(String fileName, byte[] zip) {}

    @Transactional
    public Export export(String userPublicId) {
        User u = users.findByPublicId(userPublicId).orElseThrow(() -> new NotFoundException("user.notFound"));
        Instant now = Instant.now(clock);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("exportadoEl", now.toString());
        data.put("formato", "Outfitario · exportación de datos personales v1");
        SECTIONS.forEach((name, sql) -> data.put(name, rows(sql, u.getId())));

        List<String> imageKeys = jdbc.queryForList("""
                SELECT gi.storage_key FROM garment_images gi JOIN garments g ON g.id = gi.garment_id WHERE g.user_id = ?
                UNION ALL
                SELECT storage_key FROM user_photos WHERE user_id = ?""", String.class, u.getId(), u.getId());

        byte[] zip = zip(u, data, imageKeys);
        gdprRequests.completed(u, GdprRequests.Type.PORTABILITY, now);
        auditLogs.save(new AuditLog(u.getId(), "DATA_EXPORTED", Map.of("images", imageKeys.size()), now));
        return new Export("outfitario-mis-datos-" + now.toString().substring(0, 10) + ".zip", zip);
    }

    private List<Map<String, Object>> rows(String sql, Long userId) {
        int params = (int) sql.chars().filter(c -> c == '?').count();
        Object[] args = new Object[params];
        java.util.Arrays.fill(args, userId);
        List<Map<String, Object>> rows = jdbc.queryForList(sql, args);
        rows.forEach(row -> row.keySet().removeIf(col -> HIDDEN_COLUMNS.contains(col.toLowerCase())));
        return rows;
    }

    private byte[] zip(User u, Map<String, Object> data, List<String> imageKeys) {
        String prefix = "users/" + u.getPublicId() + "/";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out, StandardCharsets.UTF_8)) {
            put(zip, "LEEME.txt", readme(u).getBytes(StandardCharsets.UTF_8));
            put(zip, "datos.json", json.writerWithDefaultPrettyPrinter().writeValueAsBytes(data));
            for (String key : imageKeys) {
                if (!key.startsWith(prefix)) continue;   // defensa: nunca se mete un fichero de otro usuario
                try {
                    put(zip, "fotos/" + key.substring(prefix.length()), storage.get(key));
                } catch (UncheckedIOException e) {
                    log.warn("Exportación: no se encuentra el fichero {}", key);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }

    private static void put(ZipOutputStream zip, String name, byte[] content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content);
        zip.closeEntry();
    }

    private static String readme(User u) {
        return """
                Outfitario · tus datos personales
                =================================

                Hola, %s. Este fichero contiene todo lo que Outfitario guarda sobre ti.

                - datos.json: tu cuenta, ajustes, consentimientos, prendas (con colores, estilos y temporadas),
                  outfits, valoraciones, gustos aprendidos, escaneos de tienda, huecos del armario,
                  solicitudes de privacidad y el registro de seguridad de tu cuenta.
                  Es un formato estándar (JSON) que puedes abrir con cualquier editor o importar en otro servicio.
                - fotos/: las fotos de tus prendas, tal como están guardadas (sin datos de ubicación).

                No se incluye tu contraseña: solo guardamos un resumen cifrado e irreversible de ella.
                Si tienes cualquier duda sobre tus datos, escríbenos desde la aplicación.
                """.formatted(u.getDisplayName());
    }

    private static Map<String, String> sections() {
        Map<String, String> s = new LinkedHashMap<>();
        s.put("cuenta", "SELECT * FROM users WHERE id = ?");
        s.put("roles", "SELECT r.name FROM user_roles ur JOIN roles r ON r.id = ur.role_id WHERE ur.user_id = ?");
        s.put("ajustes", "SELECT * FROM user_settings WHERE user_id = ?");
        s.put("perfilDeEstilo", "SELECT * FROM user_profiles WHERE user_id = ?");
        s.put("consentimientos", "SELECT * FROM user_consents WHERE user_id = ? ORDER BY created_at");
        s.put("prendas", "SELECT * FROM garments WHERE user_id = ? ORDER BY created_at");
        s.put("prendasColores", """
                SELECT g.public_id AS garment, c.code AS color, gc.*
                FROM garment_colors gc JOIN garments g ON g.id = gc.garment_id JOIN colors c ON c.id = gc.color_id
                WHERE g.user_id = ?""");
        s.put("prendasEstilos", """
                SELECT g.public_id AS garment, st.code AS style
                FROM garment_styles gs JOIN garments g ON g.id = gs.garment_id JOIN styles st ON st.id = gs.style_id
                WHERE g.user_id = ?""");
        s.put("prendasTemporadas", """
                SELECT g.public_id AS garment, gs.season
                FROM garment_seasons gs JOIN garments g ON g.id = gs.garment_id WHERE g.user_id = ?""");
        s.put("prendasFotos", """
                SELECT g.public_id AS garment, gi.*
                FROM garment_images gi JOIN garments g ON g.id = gi.garment_id WHERE g.user_id = ?""");
        s.put("etiquetas", "SELECT * FROM tags WHERE user_id = ?");
        s.put("outfits", "SELECT * FROM outfits WHERE user_id = ? ORDER BY created_at");
        s.put("outfitsPrendas", """
                SELECT o.public_id AS outfit, g.public_id AS garment, oi.*
                FROM outfit_items oi JOIN outfits o ON o.id = oi.outfit_id JOIN garments g ON g.id = oi.garment_id
                WHERE o.user_id = ?""");
        s.put("valoraciones", "SELECT * FROM outfit_feedback WHERE user_id = ? ORDER BY created_at");
        s.put("gustosAprendidos", "SELECT * FROM user_preferences WHERE user_id = ?");
        s.put("escaneosDeTienda", "SELECT * FROM shop_scans WHERE user_id = ? ORDER BY created_at");
        s.put("huecosDelArmario", "SELECT * FROM wardrobe_gaps WHERE user_id = ?");
        s.put("calendario", "SELECT * FROM calendar_entries WHERE user_id = ?");
        s.put("avatar", "SELECT * FROM avatars WHERE user_id = ?");
        s.put("fotosCorporales", "SELECT * FROM user_photos WHERE user_id = ?");
        s.put("suscripciones", "SELECT * FROM subscriptions WHERE user_id = ?");
        s.put("solicitudesDePrivacidad", "SELECT * FROM gdpr_requests WHERE user_id = ? ORDER BY requested_at");
        s.put("registroDeSeguridad", "SELECT * FROM audit_logs WHERE user_id = ? ORDER BY created_at");
        return s;
    }
}
