package com.dbcomponent.core;

import com.dbcomponent.demo.StudentMapping;
import org.junit.jupiter.api.Test;

import java.sql.Types;

import static org.junit.jupiter.api.Assertions.*;

/** Comprueba que el SQL se construye desde metadatos y se adapta al motor. */
class SqlGeneratorTest {

    @Test
    void postgresUsaReturningYSqliteNo() {
        EntityMapping<?> mapping = StudentMapping.entity();

        String postgres = new SqlGenerator(new PostgresDialect()).insert(mapping);
        String sqlite = new SqlGenerator(new SqliteDialect()).insert(mapping);

        assertTrue(postgres.contains("RETURNING \"id\""));
        assertTrue(postgres.contains("INSERT INTO \"students\""));
        assertFalse(sqlite.contains("RETURNING"));
    }

    @Test
    void sqlDeLecturaRespetaElOrdenDeclarado() {
        String sql = new SqlGenerator(new SqliteDialect()).selectAll(StudentMapping.entity());
        assertTrue(sql.endsWith("ORDER BY \"last_name\" ASC, \"first_name\" ASC"));
    }

    @Test
    void tiposSeAdaptanAlMotor() {
        var columna = ColumnMapping.column("created_at", Types.TIMESTAMP, s -> null, (s, v) -> { }).build();
        assertEquals("TEXT", new SqliteDialect().sqlType(columna));
        assertEquals("TIMESTAMP", new PostgresDialect().sqlType(columna));
    }

    @Test
    void deteccionDeDialectoPorNombre() {
        assertInstanceOf(PostgresDialect.class, DialectResolver.byName("PostgreSQL 16.2"));
        assertInstanceOf(SqliteDialect.class, DialectResolver.byName("SQLite"));
        assertInstanceOf(GenericDialect.class, DialectResolver.byName("MySQL"));
    }
}
