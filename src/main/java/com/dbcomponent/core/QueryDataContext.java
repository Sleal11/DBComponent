package com.dbcomponent.core;

import com.dbcomponent.record.RecordService;

/**
 * Contexto de datos respaldado por consultas nombradas desde JSON.
 * No usa mapping de entidades.
 */
public final class QueryDataContext implements DataContext {

    private final String name;
    private final ConnectionProvider provider;
    private final RecordService service;

    public QueryDataContext(String name, ConnectionProvider provider, RecordService service) {
        this.name = name;
        this.provider = provider;
        this.service = service;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public RecordService service() {
        return service;
    }

    @Override
    public ConnectionProvider provider() {
        return provider;
    }

    @Override
    public void open() {
        try {
            provider.getConnection();
        } catch (Exception e) {
            throw new DataAccessException("No se pudo abrir el contexto '" + name + "': " + e.getMessage(), e);
        }
    }

    @Override
    public void close() {
        service.close();
    }
}
