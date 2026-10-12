# Base de datos de Outfitario

| Fichero | Para qué sirve |
|---|---|
| `00_crear_bd_y_usuario.sql` | Crea la BD `outfitario` y el usuario `outfitario_app`. Se ejecuta **una vez** como root en phpMyAdmin (cambia antes la contraseña). |
| `consultas_ejemplo.sql` | Consultas útiles para la defensa del proyecto y para depurar (armario, perfil de estilo, qué falta, límites del plan...). |
| `../backend/src/main/resources/db/migration/V1__schema.sql` | Las 45 tablas, con claves, índices y restricciones. |
| `../backend/src/main/resources/db/migration/V2__seed_catalogs.sql` | Catálogos: categorías, colores, estampados, materiales, estilos, ocasiones, básicos, planes y flags. |
| `../backend/src/main/resources/db/dev/V100__demo_data.sql` | Datos de demostración (solo perfil `dev`). |

## Cómo se crean las tablas

Lo normal es **no** importarlas a mano: al arrancar el backend, **Flyway** ejecuta en orden las migraciones `V1`, `V2`... que aún no se hayan aplicado, y lo apunta en la tabla `flyway_schema_history`. Así la base de datos de todos los entornos (tu PC, el servidor, el de tu profesor) evoluciona igual.

Si quieres verlas en phpMyAdmin sin arrancar el backend, selecciona la BD `outfitario` → *Importar* → `V1__schema.sql` y después `V2__seed_catalogs.sql`. Si después arrancas el backend con esa BD ya llena, Flyway fallará: vacía la BD antes o configura `spring.flyway.baseline-on-migrate`.

## Importante en WampServer

WampServer trae **dos** gestores: **MariaDB en el puerto 3306** (el predeterminado) y **MySQL 9.1 en el 3308**. Outfitario usa MySQL: en phpMyAdmin elige el servidor *MySQL* al iniciar sesión y en el backend usa `DB_PORT=3308`.

Los scripts se han probado en MySQL 9.1.0. Las migraciones también funcionan en MariaDB 11.5. Solo el script `00` usa la colación `utf8mb4_0900_ai_ci`, que es exclusiva de MySQL.
