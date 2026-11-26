package com.dbcomponent.core;

import java.sql.Connection;
import java.sql.SQLException;

/** Resuelve el dialecto configurado o lo detecta por DatabaseMetaData. */
public final class DialectResolver {

    private DialectResolver() {
    }

    public static Dialect resolve(ConnectionProvider provider, String configuredName) {
        if (configuredName != null && !configuredName.isBlank()) {
            return byName(configuredName);
        }
        try {
            Connection connection = provider.getConnection();
            return byName(connection.getMetaData().getDatabaseProductName());
        } catch (SQLException e) {
            return new GenericDialect();
        }
    }

    public static Dialect byName(String name) {
        String normalized = name == null ? "" : name.toLowerCase();
        if (normalized.contains("postgres")) {
            return new PostgresDialect();
        }
        if (normalized.contains("sqlite")) {
            return new SqliteDialect();
        }
        return new GenericDialect();
    }
}
