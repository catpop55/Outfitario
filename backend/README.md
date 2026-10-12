# Outfitario · backend (Spring Boot 4.1 · Java 25)

```bash
copy .env.example .env        # Windows (en Linux/macOS: cp) y rellena los valores
mvnw.cmd spring-boot:run      # arranca en http://localhost:8080 con el perfil dev
mvnw.cmd test                 # tests (el de contexto necesita la BD arrancada)
mvnw.cmd package              # genera target/outfitario-backend-*.jar
```

- Swagger UI (solo dev): <http://localhost:8080/swagger-ui/index.html>
- Salud: <http://localhost:8080/actuator/health>
- Migraciones Flyway: `src/main/resources/db/migration` (todas) y `db/dev` (datos demo, solo perfil dev)
- Configuración: `src/main/resources/application.yml` · secretos en `.env` (no se sube a Git)

Paquetes por funcionalidad: `auth`, `user`, `catalog`, `wardrobe`, `audit`, `integration/ai`, `config`, `common`.
