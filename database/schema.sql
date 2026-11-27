-- =============================================================
--  DB Component — Script de base de datos PostgreSQL
--  Dominio de ejemplo: estudiantes
--
--  Este DDL es equivalente al que genera SqlGenerator desde
--  StudentMapping.entity(). Para generarlo automáticamente:
--      db.profiles.postgres.createSchema=true
-- =============================================================
--
--  1. Crear la base de datos (una sola vez):
--       psql -U postgres -c "CREATE DATABASE dbcomponent_db;"
--
--  2. Ejecutar este script:
--       psql -U postgres -d dbcomponent_db -f database/schema.sql
-- =============================================================

-- Utilidad de reinstalación (no forma parte del DDL generado):
DROP TABLE IF EXISTS students;

CREATE TABLE IF NOT EXISTS "students" (
    "id"         SERIAL       PRIMARY KEY,
    "first_name" VARCHAR(100) NOT NULL,
    "last_name"  VARCHAR(100) NOT NULL,
    "id_card"    VARCHAR(20)  NOT NULL UNIQUE,
    "email"      VARCHAR(150) NOT NULL UNIQUE,
    "career"     VARCHAR(150) NOT NULL
);
