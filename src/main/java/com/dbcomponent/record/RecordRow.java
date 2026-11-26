package com.dbcomponent.record;

import java.util.HashMap;
import java.util.Map;

/** Fila genérica devuelta por la capa de servicios a la interfaz. */
public final class RecordRow {

    private final Object id;
    private final Map<String, Object> values;

    public RecordRow(Object id, Map<String, Object> values) {
        this.id = id;
        this.values = new HashMap<>(values);
    }

    public Object id() {
        return id;
    }

    public Object get(String property) {
        return values.get(property);
    }

    public String display(String property) {
        Object value = values.get(property);
        return value == null ? "" : value.toString();
    }

    public Map<String, Object> values() {
        return values;
    }
}
