<p align="center"><img src="docs/diagramas/logo-outfitario.png" width="420" alt="Outfitario"></p>

# Outfitario · tu armario inteligente y estilista personal con IA

Outfitario digitaliza tu armario a partir de fotos, te propone outfits completos (parte de arriba, de abajo, calzado y complementos) según la ocasión, el tiempo y tus gustos, aprende de lo que eliges y descartas, te dice qué prendas te faltan para sacarle más partido a lo que ya tienes y, en la tienda, te ayuda a decidir si una prenda combina con tu armario antes de comprarla.

| | |
|---|---|
| **Autor** | Catalin Mihai Pop Petrovan |
| **Ciclo** | 2.º Desarrollo de Aplicaciones Web · IES Luis Simarro |
| **Módulos** | Desarrollo Web en Entorno Servidor · Proyecto Intermodular |
| **Tutor** | Marc Semper Lloret |
| **Curso** | 2026-2027 |

## Tecnologías

| Capa | Tecnología |
|---|---|
| Backend | Java 25 LTS · Spring Boot 4.1 · Spring Security (JWT) · Spring Data JPA · Hibernate 7 · Flyway |
| Base de datos | MySQL 9.1 (WampServer, desarrollo) · MySQL 8.4 LTS (producción) · phpMyAdmin |
| Frontend | Angular 22 · PWA · Signals · Transloco (i18n) · Vitest |
| IA (opcional) | API de Claude para analizar prendas · probador virtual (fase 2) |

## Estructura del repositorio

| Carpeta | Contenido |
|---|---|
| [`backend/`](backend/) | API REST con Spring Boot. Las migraciones de la BD están en `src/main/resources/db/` |
| [`frontend/`](frontend/) | Aplicación Angular (PWA instalable en el móvil) |
| [`database/`](database/) | Script de creación de la BD y del usuario, y consultas de ejemplo |
| [`docs/`](docs/) | Documentación completa del proyecto (Word) y diagramas |
| [`.github/`](.github/) | Integración continua (GitHub Actions) y Dependabot |

## Puesta en marcha (desarrollo)

**Requisitos:** JDK 25, Node.js 24 LTS, WampServer (MySQL 9.1), Git y VS Code.

1. **Base de datos.** Arranca WampServer y abre phpMyAdmin con el servidor **MySQL (puerto 3308)**. ¡Ojo! El puerto 3306 es MariaDB. Abre `database/00_crear_bd_y_usuario.sql`, cambia la contraseña y ejecútalo. Las tablas las crea Flyway al arrancar el backend.
2. **Backend.**
   ```bash
   cd backend
   copy .env.example .env      # y rellena DB_PASSWORD y JWT_SECRET
   mvnw.cmd spring-boot:run    # en Linux/macOS: ./mvnw spring-boot:run
   ```
   API en <http://localhost:8080> · Swagger UI en <http://localhost:8080/swagger-ui/index.html>
3. **Frontend.**
   ```bash
   cd frontend
   npm install
   npm start
   ```
   App en <http://localhost:4200> (las llamadas a `/api` se redirigen al backend).

Las cuentas de prueba del entorno de desarrollo están documentadas en `backend/src/main/resources/db/dev/V100__demo_data.sql`.

## Estado

Esqueleto inicial **verificado de extremo a extremo** (Spring Boot 4.1.1 + MySQL 9.1 + Angular 22.2):

- [x] Esquema de 45 tablas con Flyway y datos de catálogo
- [x] Login con JWT, renovación con refresh token rotatorio en cookie HttpOnly y bloqueo por intentos
- [x] Catálogo público, listado, consulta y edición de prendas con control de propietario
- [x] Análisis de prendas intercambiable (modo gratuito o API de Claude)
- [x] PWA, i18n, interceptor de autenticación y pantalla de armario
- [ ] Resto de funcionalidades según la planificación de la documentación

## Licencia

© 2026 Catalin Mihai Pop Petrovan. Todos los derechos reservados. Repositorio privado: el código no puede copiarse ni reutilizarse sin permiso del autor.
