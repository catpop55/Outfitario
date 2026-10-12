-- =====================================================================
--  OUTFITARIO · 00 · Creación de la base de datos y del usuario de la aplicación
-- ---------------------------------------------------------------------
--  Ejecutar UNA sola vez, en phpMyAdmin, conectado como root al servidor
--  MySQL de WampServer (puerto 3308; el 3306 es MariaDB).
--
--  IMPORTANTE: cambia la contraseña antes de ejecutarlo y guárdala en el
--  fichero .env del backend (NUNCA en GitHub).
-- =====================================================================

CREATE DATABASE IF NOT EXISTS outfitario
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

-- Usuario propio para la aplicación (principio de mínimo privilegio:
-- la aplicación nunca debe conectarse como root).
CREATE USER IF NOT EXISTS 'outfitario_app'@'localhost'
  IDENTIFIED BY 'CAMBIA_ESTA_CONTRASENA_POR_UNA_LARGA_Y_ALEATORIA';

-- En desarrollo Flyway necesita permisos DDL para crear/modificar tablas.
-- En producción se recomienda separar: un usuario de migraciones (DDL)
-- y otro de ejecución con solo SELECT, INSERT, UPDATE, DELETE.
GRANT SELECT, INSERT, UPDATE, DELETE,
      CREATE, ALTER, DROP, INDEX, REFERENCES
  ON outfitario.* TO 'outfitario_app'@'localhost';

FLUSH PRIVILEGES;
