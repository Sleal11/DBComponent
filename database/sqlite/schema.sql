-- =============================================================
--  DB Component — Script equivalente para SQLite
--  Dominio de ejemplo: estudiantes
--
--  Este DDL es equivalente al que genera SqlGenerator desde
--  StudentMapping.entity() con el dialecto SQLite.
-- =============================================================
--
--  Crear la base con:
--    sqlite3 dbcomponent_demo.db < database/sqlite/schema.sql
-- =============================================================

-- Utilidad de reinstalación (no forma parte del DDL generado):
DROP TABLE IF EXISTS students;

CREATE TABLE IF NOT EXISTS "students" (
    "id"         INTEGER      PRIMARY KEY AUTOINCREMENT,
    "first_name" VARCHAR(100) NOT NULL,
    "last_name"  VARCHAR(100) NOT NULL,
    "id_card"    VARCHAR(20)  NOT NULL UNIQUE,
    "email"      VARCHAR(150) NOT NULL UNIQUE,
    "career"     VARCHAR(150) NOT NULL
);
