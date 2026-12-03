package com.dbcomponent.core;

import java.sql.SQLException;
import java.util.Locale;

/** Implementación base con comportamiento SQL estándar. */
public class GenericDialect implements Dialect {

    @Override
    public String name() {
        return "generic";
    }

    /** Detecta violaciones de unicidad usando SQLState/errorCode, no texto de mensaje. */
    public static boolean looksLikeDuplicate(SQLException exception) {
        for (Throwable current = exception; current != null; current = current.getCause()) {
            if (!(current instanceof SQLException sql)) {
                continue;
            }
            String state = sql.getSQLState();
            if ("23505".equals(state) || "23000".equals(state)) {
                return true;
            }
            int code = sql.getErrorCode();
            if (code == 19 || code == 1062 || code == 2601 || code == 2627) {
                return true;
            }
            String message = sql.getMessage();
            if (message != null) {
                String lower = message.toLowerCase(Locale.ROOT);
                if (lower.contains("unique constraint") || lower.contains("duplicate key")
                        || lower.contains("constraint unique")) {
                    return true;
                }
            }
        }
        return false;
    }
}
