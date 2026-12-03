package com.dbcomponent.core;

import java.math.BigInteger;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

/** Utilidades de conversión JDBC. */
public final class JdbcValues {

    private JdbcValues() {
    }

    public static Object read(ResultSet rs, String column, int jdbcType) throws SQLException {
        Object value = rs.getObject(column);
        if (value == null) {
            return null;
        }
        return switch (jdbcType) {
            case Types.INTEGER -> Keys.asInt(value);
            case Types.BIGINT -> Keys.asLong(value);
            case Types.VARCHAR, Types.CHAR, Types.LONGVARCHAR -> Keys.asString(value);
            case Types.BOOLEAN, Types.BIT -> value instanceof Boolean b ? b
                : value instanceof Number n ? n.intValue() != 0
                : Boolean.parseBoolean(value.toString());
            default -> value;
        };
    }

    /** SQLite puede devolver BigInteger en getGeneratedKeys(); lo normalizamos. */
    public static Object readKey(ResultSet rs, int index) throws SQLException {
        Object value = rs.getObject(index);
        if (value instanceof BigInteger big) {
            return big.longValue();
        }
        return value;
    }
}
