-- =============================================================
--  DB Component — Script de base de datos PostgreSQL
--  Proyecto: Gestión de Estudiantes (demostración)
-- =============================================================
--
--  INSTRUCCIONES PREVIAS (ejecutar una sola vez):
--
--  1. Abre una terminal y conéctate a PostgreSQL:
--       psql -U postgres
--
--  2. Crea la base de datos:
--       CREATE DATABASE dbcomponent_db;
--
--  3. Sal de psql:
--       \q
--
--  4. Ejecuta este script:
--       psql -U postgres -d dbcomponent_db -f database/schema.sql
--
-- =============================================================


-- Eliminar la tabla si ya existe (útil para pruebas y reinstalación)
DROP TABLE IF EXISTS students;


-- Crear la tabla de estudiantes
CREATE TABLE students (

    -- ID autogenerado. SERIAL = entero que se incrementa automáticamente.
    -- PRIMARY KEY garantiza que sea único y no nulo.
    id          SERIAL          PRIMARY KEY,

    -- Nombre del estudiante. No puede estar vacío.
    first_name  VARCHAR(100)    NOT NULL,

    -- Apellido del estudiante. No puede estar vacío.
    last_name   VARCHAR(100)    NOT NULL,

    -- Cédula o número de identificación. Único por estudiante.
    id_card     VARCHAR(20)     NOT NULL UNIQUE,

    -- Correo electrónico. Único por estudiante.
    email       VARCHAR(150)    NOT NULL UNIQUE,

    -- Carrera que cursa el estudiante.
    career      VARCHAR(150)    NOT NULL,

    -- Fecha y hora de registro (se asigna automáticamente al insertar).
    created_at  TIMESTAMP       DEFAULT CURRENT_TIMESTAMP

);


-- Índices para acelerar búsquedas frecuentes
CREATE INDEX idx_students_last_name ON students(last_name);
CREATE INDEX idx_students_career    ON students(career);


-- Verificar que la tabla fue creada correctamente
SELECT 'Tabla students creada correctamente.' AS mensaje;
