package com.dbcomponent.record;

import com.dbcomponent.core.ConnectionProvider;
import com.dbcomponent.core.DataAccessException;
import com.dbcomponent.core.EntityMapping;
import com.dbcomponent.core.Repository;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Adaptador entre el repositorio genérico y el contrato consumido por la UI. */
public final class EntityRecordService<T, K> implements RecordService {

    private final Repository<T, K> repository;
    private final EntityMapping<T> mapping;
    private final RecordDefinition definition;
    private final ConnectionProvider provider;

    public EntityRecordService(Repository<T, K> repository, EntityMapping<T> mapping,
                               RecordDefinition definition, ConnectionProvider provider) {
        this.repository = repository;
        this.mapping = mapping;
        this.definition = definition;
        this.provider = provider;
    }

    @Override
    public RecordDefinition definition() {
        return definition;
    }

    @Override
    public List<RecordRow> findAll() {
        return repository.findAll().stream().map(this::toRow).toList();
    }

    @Override
    public RecordRow insert(Map<String, Object> values) {
        return toRow(repository.insert(toEntity(values, null)));
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean update(Object id, Map<String, Object> values) {
        return repository.update(toEntity(values, (K) id));
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean delete(Object id) {
        return repository.delete((K) id);
    }

    @Override
    public long count() {
        return repository.count();
    }

    @Override
    public boolean isConnected() {
        return provider.isConnected();
    }

    @Override
    public String connectionInfo() {
        return provider.getDescription();
    }

    @Override
    public void close() {
        try {
            provider.close();
        } catch (SQLException e) {
            throw new DataAccessException("No se pudo cerrar la conexión", e);
        }
    }

    private T toEntity(Map<String, Object> values, K id) {
        T entity = mapping.newInstance();
        for (FieldDefinition field : definition.fields()) {
            if (!field.isKey()) {
                mapping.column(field.property()).set(entity, values.get(field.property()));
            }
        }
        if (id != null) {
            mapping.primaryKey().set(entity, id);
        }
        return entity;
    }

    private RecordRow toRow(T entity) {
        Map<String, Object> values = new HashMap<>();
        for (FieldDefinition field : definition.fields()) {
            values.put(field.property(), mapping.column(field.property()).get(entity));
        }
        var pk = mapping.primaryKey();
        return new RecordRow(pk == null ? null : pk.get(entity), values);
    }
}
