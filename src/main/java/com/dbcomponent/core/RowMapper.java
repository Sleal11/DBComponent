package com.dbcomponent.core;

import java.sql.ResultSet;
import java.sql.SQLException;

/** Convierte la fila actual de un ResultSet en una entidad. */
@FunctionalInterface
public interface RowMapper<T> {
    T map(ResultSet rs, int rowNumber) throws SQLException;
}
