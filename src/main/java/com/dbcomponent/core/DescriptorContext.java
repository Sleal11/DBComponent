package com.dbcomponent.core;

import com.dbcomponent.record.EntityDescriptor;
import com.dbcomponent.record.EntityRecordService;
import com.dbcomponent.record.RecordDefinition;
import com.dbcomponent.record.RecordRow;
import com.dbcomponent.record.RecordService;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Contexto construido a partir de un descriptor de entidad cualquiera.
 *
 * <p>El descriptor puede prepararse de forma perezosa: los descriptores
 * derivados de metadatos leen la tabla existente cuando el contexto se abre.
 * Los descriptores estáticos siguen funcionando exactamente igual.</p>
 */
public final class DescriptorContext implements DataContext {

    private final String name;
    private final ConnectionProvider provider;
    private final String dialectName;
    private final EntityDescriptor descriptor;
    private final boolean createSchema;
    private final RecordService service;

    private Dialect dialect;
    private EntityMapping<?> mapping;
    private RecordService delegate;

    public DescriptorContext(String name, ConnectionProvider provider, String dialectName,
                             EntityDescriptor descriptor, boolean createSchema) {
        this.name = name;
        this.provider = provider;
        this.dialectName = dialectName;
        this.descriptor = descriptor;
        this.createSchema = createSchema;
        this.service = new LazyRecordService();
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
        initialize();
        return mapping;
    }

    public Dialect dialect() {
        return currentDialect();
    }

    @Override
    public void open() {
        try {
            Connection connection = provider.getConnection();
            initialize();
            if (createSchema) {
                String ddl = new SqlGenerator(currentDialect()).createTable(mapping);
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
        synchronized (this) {
            if (delegate != null) {
                delegate.close();
                delegate = null;
            } else {
                closeProvider();
            }
        }
    }

    private synchronized Dialect currentDialect() {
        if (dialect == null) {
            dialect = DialectResolver.resolve(provider, dialectName);
        }
        return dialect;
    }

    private synchronized void initialize() {
        if (delegate != null) {
            return;
        }
        descriptor.prepare(provider, currentDialect());
        EntityMapping<?> resolvedMapping = descriptor.entityMapping();
        RecordDefinition resolvedDefinition = descriptor.recordDefinition();
        this.mapping = resolvedMapping;
        this.delegate = buildService(provider, resolvedMapping, resolvedDefinition, currentDialect());
    }

    private void closeProvider() {
        try {
            provider.close();
        } catch (SQLException e) {
            throw new DataAccessException("No se pudo cerrar el contexto '" + name + "'", e);
        }
    }

    /** Proxy que resuelve el servicio real la primera vez que se usa. */
    private final class LazyRecordService implements RecordService {

        private RecordService delegate() {
            initialize();
            return delegate;
        }

        @Override
        public RecordDefinition definition() {
            return delegate().definition();
        }

        @Override
        public List<RecordRow> findAll() {
            return delegate().findAll();
        }

        @Override
        public RecordRow insert(Map<String, Object> values) {
            return delegate().insert(values);
        }

        @Override
        public boolean update(Object id, Map<String, Object> values) {
            return delegate().update(id, values);
        }

        @Override
        public boolean delete(Object id) {
            return delegate().delete(id);
        }

        @Override
        public long count() {
            return delegate().count();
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
            DescriptorContext.this.close();
        }
    }
}
