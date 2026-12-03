package com.dbcomponent.core;

import java.sql.SQLException;

/** Particularidades de PostgreSQL. */
public final class PostgresDialect extends GenericDialect {

    @Override
    public String name() {
        return "postgresql";
    }

    @Override
    public boolean supportsInsertReturning() {
        return true;
    }

    @Override
    public boolean isDuplicateKey(SQLException exception) {
        for (Throwable current = exception; current != null; current = current.getCause()) {
            if (current instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
                return true;
            }
        }
        return looksLikeDuplicate(exception);
    }
}
