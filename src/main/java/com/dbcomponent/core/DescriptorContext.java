package com.dbcomponent.core;

import com.dbcomponent.record.EntityDescriptor;
import com.dbcomponent.record.EntityRecordService;
import com.dbcomponent.record.RecordDefinition;
import com.dbcomponent.record.RecordService;

import java.sql.Connection;
import java.sql.SQLException;

/** Contexto construido a partir de un descriptor de entidad cualquiera. */
public final class DescriptorContext implements DataContext {

    private final String name;
    private final ConnectionProvider provider;
    private final Dialect dialect;
    private final EntityMapping<?> mapping;
    private final RecordDefinition definition;
    private final RecordService service;
    private final boolean createSchema;

    public DescriptorContext(String name, ConnectionProvider provider, String dialectName,
                             EntityDescriptor descriptor, boolean createSchema) {
        this.name = name;
        this.provider = provider;
        this.dialect = DialectResolver.resolve(provider, dialectName);
        this.mapping = descriptor.entityMapping();
        this.definition = descriptor.recordDefinition();
        this.service = buildService(provider, this.mapping, this.definition, this.dialect);
        this.createSchema = createSchema;
    }

    /** Captura el comodín de EntityMapping<?> sin conocer el tipo concreto. */
    private static <T> RecordService buildService(ConnectionProvider provider,
                                                   EntityMapping<T> mapping,
                                                   RecordDefinition definition,
                                                   Dialect dialect) {
        Repository<T, Object> repository = new JdbcRepository<>(provider, mapping, dialect);
        return new EntityRecordService<>(repository, mapping, definition, provider);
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

    public EntityMapping<?> mapping() {
        return mapping;
    }

    public Dialect dialect() {
        return dialect;
    }

    @Override
    public void open() {
        try {
            Connection connection = provider.getConnection();
            if (createSchema) {
                String ddl = new SqlGenerator(dialect).createTable(mapping);
                try (var statement = connection.createStatement()) {
                    statement.execute(ddl);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("No se pudo abrir el contexto '" + name + "': " + e.getMessage(), e);
        }
    }

    @Override
    public void close() {
        service.close();
    }
}
