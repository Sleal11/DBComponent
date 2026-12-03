package com.dbcomponent.core;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Aísla diferencias entre gestores de base de datos.
 */
public interface Dialect {

    String name();

    default String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    default boolean supportsInsertReturning() {
        return false;
    }

    default Object readKey(ResultSet rs) throws SQLException {
        return JdbcValues.readKey(rs, 1);
    }

    default boolean isDuplicateKey(SQLException e) {
        return GenericDialect.looksLikeDuplicate(e);
    }
}
