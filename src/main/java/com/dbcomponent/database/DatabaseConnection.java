package com.dbcomponent.database;

import com.dbcomponent.core.ConfigConnectionProvider;
import com.dbcomponent.core.ConfigLoader;
import com.dbcomponent.core.ConnectionProvider;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Clase de compatibilidad con la versión original.
 *
 * @deprecated usar {@link com.dbcomponent.core.ConnectionProvider} o
 * {@link com.dbcomponent.core.ConnectionProviderRegistry}.
 */
@Deprecated
public class DatabaseConnection implements ConnectionProvider {

    private final ConfigConnectionProvider delegate;

    public DatabaseConnection() {
        this(ConfigLoader.load());
    }

    public DatabaseConnection(Properties properties) {
        this.delegate = ConfigConnectionProvider.fromLegacy(properties);
    }

    @Override
    public Connection getConnection() throws SQLException {
        return delegate.getConnection();
    }

    public void closeConnection() throws SQLException {
        delegate.close();
    }

    @Override
    public boolean isConnected() {
        return delegate.isConnected();
    }

    public String getUrl() {
        return delegate.getUrl();
    }

    @Override
    public String getDescription() {
        return delegate.getDescription();
    }

    @Override
    public void close() throws SQLException {
        closeConnection();
    }
}
