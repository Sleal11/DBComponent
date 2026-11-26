package com.dbcomponent.core;

import java.math.BigInteger;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;

/** Traducción de valores Java <-> JDBC centralizada y compartida por todos los motores. */
public final class JdbcValues {

    private JdbcValues() {
    }

    public static void set(PreparedStatement stmt, int index, ColumnMapping<?> column, Object value)
            throws SQLException {
        if (value == null) {
            stmt.setNull(index, column.jdbcType());
            return;
        }
        switch (column.jdbcType()) {
            case Types.INTEGER -> stmt.setInt(index, Keys.asInt(value));
            case Types.BIGINT -> stmt.setLong(index, Keys.asLong(value));
            case Types.VARCHAR, Types.CHAR, Types.LONGVARCHAR ->
                stmt.setString(index, Keys.asString(value));
            case Types.BOOLEAN, Types.BIT ->
                stmt.setBoolean(index, value instanceof Boolean b ? b : Boolean.parseBoolean(Keys.asString(value)));
            case Types.TIMESTAMP ->
                stmt.setTimestamp(index, value instanceof Timestamp t ? t : Timestamp.valueOf(Keys.asString(value)));
            case Types.DATE ->
                stmt.setDate(index, value instanceof Date d ? d : Date.valueOf(Keys.asString(value)));
            default -> stmt.setObject(index, value, column.jdbcType());
        }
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
