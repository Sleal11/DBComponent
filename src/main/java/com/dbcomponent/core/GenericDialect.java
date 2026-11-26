package com.dbcomponent.core;

import java.sql.SQLException;
import java.sql.Types;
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

    public static String defaultSqlType(ColumnMapping<?> column) {
        return switch (column.jdbcType()) {
            case Types.INTEGER -> "INTEGER";
            case Types.BIGINT -> "BIGINT";
            case Types.SMALLINT -> "SMALLINT";
            case Types.VARCHAR, Types.CHAR, Types.LONGVARCHAR ->
                "VARCHAR(" + (column.size() == null ? 255 : column.size()) + ")";
            case Types.BOOLEAN, Types.BIT -> "BOOLEAN";
            case Types.TIMESTAMP -> "TIMESTAMP";
            case Types.DATE -> "DATE";
            case Types.DECIMAL, Types.NUMERIC -> column.size() == null ? "NUMERIC"
                : "NUMERIC(" + column.size() + (column.scale() == null ? "" : "," + column.scale()) + ")";
            case Types.DOUBLE, Types.FLOAT -> "DOUBLE PRECISION";
            default -> "VARCHAR(255)";
        };
    }

    public static String defaultCreateTable(EntityMapping<?> mapping, Dialect dialect) {
        StringBuilder sql = new StringBuilder("CREATE TABLE IF NOT EXISTS ")
            .append(dialect.quote(mapping.tableName())).append(" (\n");
        var columns = mapping.columns();
        for (int i = 0; i < columns.size(); i++) {
            ColumnMapping<?> column = columns.get(i);
            sql.append("  ").append(dialect.quote(column.name()))
               .append(" ").append(dialect.sqlType(column));
            if (column.primaryKey()) {
                sql.append(" PRIMARY KEY");
                sql.append(dialect.autoIncrementSuffix(column));
            } else {
                if (!column.nullable()) {
                    sql.append(" NOT NULL");
                }
                if (column.unique()) {
                    sql.append(" UNIQUE");
                }
            }
            if (i < columns.size() - 1) {
                sql.append(",");
            }
            sql.append("\n");
        }
        return sql.append(")").toString();
    }
}
