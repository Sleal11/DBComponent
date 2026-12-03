package com.dbcomponent.core;

/** Particularidades de SQLite (xerial). */
public final class SqliteDialect extends GenericDialect {

    @Override
    public String name() {
        return "sqlite";
    }
}
