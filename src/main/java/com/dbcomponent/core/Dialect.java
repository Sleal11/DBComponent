package com.dbcomponent.core;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Aísla las diferencias entre gestores de base de datos.
 * El repositorio y el generador de SQL no contienen ramas específicas por motor.
 */
public interface Dialect {

    String name();

    default String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    /** Postgres usa INSERT ... RETURNING; SQLite usa generated keys. */
    default boolean supportsInsertReturning() {
        return false;
    }

    default String[] generatedKeyColumns(ColumnMapping<?> primaryKey) {
        return new String[]{primaryKey.name()};
    }

    default Object readKey(ResultSet rs) throws SQLException {
        return JdbcValues.readKey(rs, 1);
    }

    /** Consulta alternativa cuando el driver no devuelve generated keys. */
    default String lastInsertedKeySql(ColumnMapping<?> primaryKey) {
        return null;
    }

    default boolean isDuplicateKey(SQLException e) {
        return GenericDialect.looksLikeDuplicate(e);
    }

    default String sqlType(ColumnMapping<?> column) {
        return GenericDialect.defaultSqlType(column);
    }

    default String autoIncrementSuffix(ColumnMapping<?> column) {
        return "";
    }

    default String createTable(EntityMapping<?> mapping) {
        return GenericDialect.defaultCreateTable(mapping, this);
    }
}
