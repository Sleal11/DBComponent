package com.dbcomponent.core;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.Properties;

/**
 * Proveedor JDBC basado en propiedades.
 *
 * <p>Funciona con cualquier driver JDBC: la URL decide qué gestor se usa.
 * Usuario y contraseña son opcionales (SQLite, por ejemplo, no los necesita).</p>
 */
public class ConfigConnectionProvider implements ConnectionProvider {

    /**
     * Los JAR fusionados pueden perder META-INF/services/java.sql.Driver.
     * Si DriverManager no encuentra un driver, se intentan registrar los que
     * estén presentes en el classpath. El usuario siempre puede añadir otro
     * con 'db.profiles.<perfil>.driver'.
     */
    private static final List<String> KNOWN_DRIVERS = List.of(
        "org.postgresql.Driver",
        "org.sqlite.JDBC",
        "com.mysql.cj.jdbc.Driver",
        "org.h2.Driver",
        "oracle.jdbc.OracleDriver",
        "com.microsoft.sqlserver.jdbc.SQLServerDriver"
    );

    private final String url;
    private final String user;
    private final String password;
    private final int loginTimeout;
    private final String driver;
    private final String dialectName;

    private Connection connection;

    public ConfigConnectionProvider(String url, String user, String password, int loginTimeout,
                                    String driver, String dialectName) {
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("La URL JDBC es obligatoria");
        }
        this.url = url;
        this.user = isBlank(user) ? null : user;
        this.password = password == null ? "" : password;
        this.loginTimeout = loginTimeout > 0 ? loginTimeout : 10;
        this.driver = driver;
        this.dialectName = dialectName;
    }

    /** Constructor directo para pruebas o integración programática. */
    public static ConfigConnectionProvider fromUrl(String url, String user, String password, int loginTimeout) {
        return new ConfigConnectionProvider(url, user, password, loginTimeout, null, null);
    }

    /**
     * Lee un perfil con prefijo {@code db.profiles.<nombre>.}.
     * Los valores ausentes caen a las claves planas heredadas {@code db.*}.
     */
    public static ConfigConnectionProvider fromProfile(Properties props, String profile) {
        String prefix = "db.profiles." + profile + ".";
        return new ConfigConnectionProvider(
            firstNonBlank(props.getProperty(prefix + "url"), props.getProperty("db.url")),
            firstNonBlank(props.getProperty(prefix + "user"), props.getProperty("db.user")),
            firstNonBlank(props.getProperty(prefix + "password"), props.getProperty("db.password")),
            toInt(firstNonBlank(props.getProperty(prefix + "loginTimeout"),
                props.getProperty("db.loginTimeout"), "10")),
            firstNonBlank(props.getProperty(prefix + "driver"), props.getProperty("db.driver")),
            firstNonBlank(props.getProperty(prefix + "dialect"), props.getProperty("db.dialect")));
    }

    /** Configuración plana original ({@code db.url}, {@code db.user}, ...). */
    public static ConfigConnectionProvider fromLegacy(Properties props) {
        return new ConfigConnectionProvider(
            props.getProperty("db.url"),
            props.getProperty("db.user"),
            props.getProperty("db.password", ""),
            toInt(props.getProperty("db.loginTimeout", "10")),
            props.getProperty("db.driver"),
            props.getProperty("db.dialect"));
    }

    @Override
    public Connection getConnection() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            return connection;
        }
        if (!isBlank(driver)) {
            try {
                Class.forName(driver.trim());
            } catch (ClassNotFoundException e) {
                throw new SQLException("No se encontró el driver JDBC: " + driver, e);
            }
        }
        DriverManager.setLoginTimeout(loginTimeout);
        ensureDriverIsRegistered();
        connection = isBlank(user)
            ? DriverManager.getConnection(url)
            : DriverManager.getConnection(url, user, password);
        return connection;
    }

    @Override
    public void close() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
        }
        connection = null;
    }

    public String getUrl() {
        return url;
    }

    public String getDialectName() {
        return dialectName;
    }

    @Override
    public String getDescription() {
        return url;
    }

    @Override
    public String toString() {
        return getDescription();
    }

    private void ensureDriverIsRegistered() throws SQLException {
        try {
            DriverManager.getDriver(url);
            return;
        } catch (SQLException ignored) {
            // No hay driver registrado: se buscan los disponibles en el classpath.
        }
        for (String className : KNOWN_DRIVERS) {
            try {
                Class.forName(className);
            } catch (ClassNotFoundException ignored) {
                // Ese motor no está en el classpath; se prueba el siguiente.
            }
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (!isBlank(value)) {
                return value;
            }
        }
        return null;
    }

    static int toInt(String value) {
        try {
            return Integer.parseInt(value == null ? "10" : value.trim());
        } catch (NumberFormatException e) {
            return 10;
        }
    }
}
