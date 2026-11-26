package com.dbcomponent.component;

import com.dbcomponent.core.ConnectionProvider;
import com.dbcomponent.core.DataAccessException;
import com.dbcomponent.core.Dialect;
import com.dbcomponent.core.DialectResolver;
import com.dbcomponent.core.EntityMapping;
import com.dbcomponent.core.JdbcRepository;
import com.dbcomponent.core.Repository;
import com.dbcomponent.core.SqlGenerator;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Componente de acceso a datos totalmente genérico.
 *
 * <p>No importa modelos, tablas ni consultas concretas: todo se describe en
 * {@link EntityMapping} y las diferencias de motor se resuelven en {@link Dialect}.
 * El mismo objeto sirve para estudiantes, mascotas o cualquier otra entidad.</p>
 *
 * @param <T> tipo de la entidad
 * @param <K> tipo de la clave primaria (Object admite int, long, UUID, String...)
 */
public class DBComponent<T, K> {

    private final ConnectionProvider provider;
    private final EntityMapping<T> mapping;
    private final Dialect dialect;
    private final Repository<T, K> repository;
    private final SqlGenerator sql;

    public DBComponent(ConnectionProvider provider, EntityMapping<T> mapping) {
        this(provider, mapping, DialectResolver.resolve(provider, null));
    }

    public DBComponent(ConnectionProvider provider, EntityMapping<T> mapping, Dialect dialect) {
        this.provider = provider;
        this.mapping = mapping;
        this.dialect = dialect;
        this.repository = new JdbcRepository<>(provider, mapping, dialect);
        this.sql = new SqlGenerator(dialect);
    }

    // ── CRUD genérico ────────────────────────────────────────────────────────

    public T insert(T entity) {
        return repository.insert(entity);
    }

    public List<T> findAll() {
        return repository.findAll();
    }

    public Optional<T> findById(K id) {
        return repository.findById(id);
    }

    public boolean update(T entity) {
        return repository.update(entity);
    }

    public boolean delete(K id) {
        return repository.delete(id);
    }

    public long count() {
        return repository.count();
    }

    // ── Esquema ──────────────────────────────────────────────────────────────

    /** DDL generado desde los metadatos, adaptado al motor (SERIAL/AUTOINCREMENT...). */
    public String createTableSql() {
        return sql.createTable(mapping);
    }

    public void createTable() throws SQLException {
        try (var statement = provider.getConnection().createStatement()) {
            statement.execute(createTableSql());
        }
    }

    // ── Conexión y metadatos ─────────────────────────────────────────────────

    public void connect() throws SQLException {
        provider.getConnection();
    }

    public void disconnect() throws SQLException {
        provider.close();
    }

    public boolean isConnected() {
        return provider.isConnected();
    }

    public String getConnectionInfo() {
        return provider.getDescription();
    }

    public EntityMapping<T> mapping() {
        return mapping;
    }

    public Dialect dialect() {
        return dialect;
    }

    public ConnectionProvider provider() {
        return provider;
    }

    /** Acceso directo al repositorio cuando se prefiere la interfaz CRUD. */
    public Repository<T, K> repository() {
        return repository;
    }

    /** Traducción de errores JDBC para callers que prefieran SQLException. */
    public static SQLException toSQLException(DataAccessException exception) {
        if (exception.getCause() instanceof SQLException sql) {
            return sql;
        }
        return new SQLException(exception.getMessage(), exception);
    }
}
