package com.dbcomponent.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Resultado genérico de una consulta SQL ejecutada por el componente.
 * Para SELECT contiene columnas y filas; para UPDATE/INSERT/DELETE contiene filas afectadas.
 */
public final class QueryResult {

    private final boolean update;
    private final List<String> columns;
    private final List<Map<String, Object>> rows;
    private final int affectedRows;
    private final Object generatedKey;

    private QueryResult(boolean update, List<String> columns, List<Map<String, Object>> rows,
                        int affectedRows, Object generatedKey) {
        this.update = update;
        this.columns = columns == null ? List.of() : List.copyOf(columns);
        this.rows = rows == null ? List.of() : copyRows(rows);
        this.affectedRows = affectedRows;
        this.generatedKey = generatedKey;
    }

    public static QueryResult forQuery(List<String> columns, List<Map<String, Object>> rows) {
        return new QueryResult(false, columns, rows, 0, null);
    }

    public static QueryResult forUpdate(int affectedRows) {
        return forUpdate(affectedRows, null);
    }

    public static QueryResult forUpdate(int affectedRows, Object generatedKey) {
        return new QueryResult(true, List.of(), List.of(), affectedRows, generatedKey);
    }

    private static List<Map<String, Object>> copyRows(List<Map<String, Object>> rows) {
        List<Map<String, Object>> copy = new ArrayList<>(rows.size());
        for (Map<String, Object> row : rows) {
            copy.add(Collections.unmodifiableMap(new LinkedHashMap<>(row)));
        }
        return List.copyOf(copy);
    }

    public boolean isUpdate() {
        return update;
    }

    public List<String> getColumns() {
        return columns;
    }

    public List<Map<String, Object>> getRows() {
        return rows;
    }

    public int getAffectedRows() {
        return affectedRows;
    }

    public Object getGeneratedKey() {
        return generatedKey;
    }
}
