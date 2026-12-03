package com.dbcomponent.component;

import com.dbcomponent.core.ConnectionConfig;
import com.dbcomponent.core.DBComponentException;
import com.dbcomponent.core.QueryResult;
import com.dbcomponent.datamodel.DataModel;
import com.dbcomponent.datamodel.DataModelLoader;
import com.dbcomponent.metadata.DatabaseMetadata;
import com.dbcomponent.metadata.MetadataService;
import com.dbcomponent.queries.NamedQueryStore;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ParameterMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Componente principal de acceso a bases de datos.
 * Expone conexión, consultas nombradas, consultas SQL controladas, transacciones,
 * carga de modelo YAML y consulta de metadatos.
 */
public class DBComponent implements AutoCloseable {

    private Connection connection;
    private ConnectionConfig config;
    private NamedQueryStore namedQueries = NamedQueryStore.empty();
    private boolean transactionActive = false;
    private boolean previousAutoCommit = true;

    public DBComponent() {
    }

    public DBComponent(ConnectionConfig config) {
        this.config = config;
    }

    // ── 4.1 Connect ─────────────────────────────────────────────────────────

    public synchronized void connect(ConnectionConfig config) {
        Objects.requireNonNull(config, "config");
        disconnectQuietly();
        try {
            if (config.getDriver() != null && !config.getDriver().isBlank()) {
                Class.forName(config.getDriver().trim());
            }
            DriverManager.setLoginTimeout(config.getLoginTimeoutSeconds());
            Connection conn;
            if (config.getUser() != null) {
                conn = DriverManager.getConnection(config.getUrl(), config.getUser(), config.getPassword());
            } else {
                conn = DriverManager.getConnection(config.getUrl());
            }
            conn.setAutoCommit(true);
            this.connection = conn;
            this.config = config;
            this.transactionActive = false;
            this.previousAutoCommit = true;
        } catch (ClassNotFoundException e) {
            throw new DBComponentException("No se encontró el driver JDBC: " + config.getDriver(), e);
        } catch (SQLException e) {
            throw new DBComponentException("No se pudo conectar a la base de datos: " + e.getMessage(), e);
        }
    }

    public synchronized void connect() {
        if (config == null) {
            throw new DBComponentException("No hay configuración de conexión. Usa connect(ConnectionConfig).");
        }
        connect(config);
    }

    // ── 4.2 Disconnect ──────────────────────────────────────────────────────

    public synchronized void disconnect() {
        if (connection == null) {
            return;
        }
        try {
            if (transactionActive) {
                try {
                    connection.rollback();
                } catch (SQLException ignored) {
                    // Se intenta cerrar igualmente.
                }
                try {
                    connection.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                }
                transactionActive = false;
            }
            connection.close();
        } catch (SQLException e) {
            throw new DBComponentException("No se pudo cerrar la conexión: " + e.getMessage(), e);
        } finally {
            connection = null;
        }
    }

    public synchronized boolean isConnected() {
        try {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    public ConnectionConfig getConfig() {
        return config;
    }

    // ── 4.3 Query (Private) ─────────────────────────────────────────────────

    private synchronized QueryResult executeInternal(String sql, List<Object> params) {
        requireConnection();
        if (sql == null || sql.isBlank()) {
            throw new DBComponentException("La consulta SQL es obligatoria");
        }
        String trimmed = sql.trim();
        boolean query = isQuery(trimmed);
        try (PreparedStatement stmt = connection.prepareStatement(trimmed, Statement.RETURN_GENERATED_KEYS)) {
            bindParams(stmt, params);
            if (query) {
                try (ResultSet rs = stmt.executeQuery()) {
                    return QueryResult.forQuery(columns(rs), rows(rs));
                }
            }
            int affected = stmt.executeUpdate();
            Object key = readGeneratedKey(stmt);
            return QueryResult.forUpdate(affected, key);
        } catch (SQLException e) {
            throw new DBComponentException("Error al ejecutar la consulta SQL: " + e.getMessage(), e);
        }
    }

    // API pública controlada para la sección de Consultas de la GUI.
    public QueryResult executeQuery(String sql, Object... params) {
        return executeInternal(sql, params == null ? List.of() : List.of(params));
    }

    // ── 4.4 Named Query ─────────────────────────────────────────────────────

    public synchronized void loadNamedQueries(String resourceName) {
        this.namedQueries = NamedQueryStore.fromResource(resourceName);
    }

    public synchronized void loadNamedQueries(Path path) {
        this.namedQueries = NamedQueryStore.fromPath(path);
    }

    public synchronized NamedQueryStore getNamedQueries() {
        return namedQueries;
    }

    public QueryResult executeNamedQuery(String name, Object... params) {
        String sql = namedQueries.get(name);
        return executeInternal(sql, params == null ? List.of() : List.of(params));
    }

    // ── 4.5 Transactions ────────────────────────────────────────────────────

    public synchronized void beginTransaction() {
        requireConnection();
        if (transactionActive) {
            throw new DBComponentException("Ya existe una transacción activa");
        }
        try {
            previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            transactionActive = true;
        } catch (SQLException e) {
            throw new DBComponentException("No se pudo iniciar la transacción: " + e.getMessage(), e);
        }
    }

    public synchronized void commit() {
        requireConnection();
        requireTransaction();
        try {
            connection.commit();
        } catch (SQLException e) {
            throw new DBComponentException("No se pudo hacer COMMIT: " + e.getMessage(), e);
        } finally {
            endTransaction();
        }
    }

    public synchronized void rollback() {
        requireConnection();
        requireTransaction();
        try {
            connection.rollback();
        } catch (SQLException e) {
            throw new DBComponentException("No se pudo hacer ROLLBACK: " + e.getMessage(), e);
        } finally {
            endTransaction();
        }
    }

    public synchronized boolean isTransactionActive() {
        return transactionActive;
    }

    private void endTransaction() {
        try {
            connection.setAutoCommit(previousAutoCommit);
        } catch (SQLException ignored) {
            // El estado de la transacción ya se resolvió con commit/rollback.
        } finally {
            transactionActive = false;
        }
    }

    // ── 4.6 Load Data Model ─────────────────────────────────────────────────

    public DataModel loadDataModel(String resourceName) {
        return DataModelLoader.fromResource(resourceName);
    }

    public DataModel loadDataModel(Path path) {
        return DataModelLoader.fromPath(path);
    }

    // ── 4.7 List Metadata ───────────────────────────────────────────────────

    public synchronized DatabaseMetadata listMetadata() {
        requireConnection();
        try {
            return MetadataService.read(connection);
        } catch (DBComponentException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new DBComponentException("No se pudieron obtener metadatos: " + e.getMessage(), e);
        }
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private void requireConnection() {
        if (!isConnected()) {
            throw new DBComponentException("No hay una conexión activa. Llama a connect() primero.");
        }
    }

    private void requireTransaction() {
        if (!transactionActive) {
            throw new DBComponentException("No hay una transacción activa. Llama a beginTransaction() primero.");
        }
    }

    private void disconnectQuietly() {
        if (connection == null) {
            return;
        }
        try {
            if (transactionActive) {
                try { connection.rollback(); } catch (SQLException ignored) { }
                try { connection.setAutoCommit(previousAutoCommit); } catch (SQLException ignored) { }
                transactionActive = false;
            }
            connection.close();
        } catch (SQLException ignored) {
        } finally {
            connection = null;
        }
    }

    private static boolean isQuery(String sql) {
        String s = sql.toUpperCase().trim();
        return s.startsWith("SELECT") || s.startsWith("WITH") || s.startsWith("SHOW")
            || s.startsWith("PRAGMA") || s.startsWith("EXPLAIN");
    }

    private static void bindParams(PreparedStatement stmt, List<Object> params) throws SQLException {
        if (params == null) return;
        for (int i = 0; i < params.size(); i++) {
            stmt.setObject(i + 1, params.get(i));
        }
    }

    private static List<String> columns(ResultSet rs) throws SQLException {
        ResultSetMetaData meta = rs.getMetaData();
        int count = meta.getColumnCount();
        List<String> cols = new ArrayList<>(count);
        for (int i = 1; i <= count; i++) {
            String label = meta.getColumnLabel(i);
            cols.add(label == null ? meta.getColumnName(i) : label);
        }
        return cols;
    }

    private static List<Map<String, Object>> rows(ResultSet rs) throws SQLException {
        List<String> cols = columns(rs);
        List<Map<String, Object>> rows = new ArrayList<>();
        while (rs.next()) {
            Map<String, Object> row = new LinkedHashMap<>();
            for (int i = 0; i < cols.size(); i++) {
                row.put(cols.get(i), rs.getObject(i + 1));
            }
            rows.add(row);
        }
        return rows;
    }

    private static Object readGeneratedKey(PreparedStatement stmt) {
        try (ResultSet keys = stmt.getGeneratedKeys()) {
            if (keys != null && keys.next()) {
                return keys.getObject(1);
            }
        } catch (SQLException ignored) {
            // No todos los drivers/consultas devuelven generated keys.
        }
        return null;
    }

    @Override
    public synchronized void close() {
        disconnect();
    }
}
