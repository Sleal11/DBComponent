package com.dbcomponent.core;

import java.util.Objects;

/**
 * Parámetros de conexión soportados por el componente.
 * Funciona para PostgreSQL y SQLite; los campos no aplicables pueden quedar nulos.
 */
public final class ConnectionConfig {

    private final String url;
    private final String user;
    private final String password;
    private final String driver;
    private final int loginTimeoutSeconds;

    public ConnectionConfig(String url, String user, String password, String driver, int loginTimeoutSeconds) {
        this.url = Objects.requireNonNull(url, "url").trim();
        this.user = user;
        this.password = password;
        this.driver = driver;
        this.loginTimeoutSeconds = loginTimeoutSeconds > 0 ? loginTimeoutSeconds : 10;
        if (this.url.isEmpty()) {
            throw new IllegalArgumentException("La URL de conexión es obligatoria");
        }
    }

    public static ConnectionConfig sqlite(String path) {
        return new ConnectionConfig("jdbc:sqlite:" + path, null, null, "org.sqlite.JDBC", 10);
    }

    public static ConnectionConfig postgres(String host, int port, String database, String user, String password) {
        String url = "jdbc:postgresql://" + host + ":" + port + "/" + database;
        return new ConnectionConfig(url, user, password, "org.postgresql.Driver", 10);
    }

    public String getUrl() {
        return url;
    }

    public String getUser() {
        return user;
    }

    public String getPassword() {
        return password;
    }

    public String getDriver() {
        return driver;
    }

    public int getLoginTimeoutSeconds() {
        return loginTimeoutSeconds;
    }
}
