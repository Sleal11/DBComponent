-- =============================================================
--  DB Component — Script equivalente para SQLite
--  Crear la base con:
--    sqlite3 dbcomponent_demo.db < database/sqlite/schema.sql
-- =============================================================

DROP TABLE IF EXISTS students;

CREATE TABLE students (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    first_name  VARCHAR(100) NOT NULL,
    last_name   VARCHAR(100) NOT NULL,
    id_card     VARCHAR(20)  NOT NULL UNIQUE,
    email       VARCHAR(150) NOT NULL UNIQUE,
    career      VARCHAR(150) NOT NULL
);

CREATE INDEX idx_students_last_name ON students(last_name);
CREATE INDEX idx_students_career    ON students(career);

SELECT 'Tabla students creada correctamente (SQLite).' AS mensaje;
