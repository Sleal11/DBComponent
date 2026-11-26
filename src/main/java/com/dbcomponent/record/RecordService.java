package com.dbcomponent.record;

import java.util.List;
import java.util.Map;

/** Contrato que consume la interfaz gráfica: no conoce entidades ni SQL. */
public interface RecordService extends AutoCloseable {

    RecordDefinition definition();

    List<RecordRow> findAll();

    RecordRow insert(Map<String, Object> values);

    boolean update(Object id, Map<String, Object> values);

    boolean delete(Object id);

    long count();

    default boolean isConnected() {
        return true;
    }

    default String connectionInfo() {
        return "";
    }

    @Override
    default void close() {
        // Los servicios sin recursos externos no hacen nada.
    }
}
