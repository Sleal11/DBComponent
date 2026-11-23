package com.dbcomponent.database;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * DatabaseConnection
 *
 * Responsabilidad única: abrir y cerrar conexiones JDBC con PostgreSQL.
 *
 * Lee los parámetros de conexión desde el archivo config.properties
 * ubicado en src/main/resources/. De esta manera, las credenciales
 * nunca están escritas directamente en el código fuente.
 *
 * Uso típico:
 *   DatabaseConnection db = new DatabaseConnection();
 *   Connection conn = db.getConnection();
 *   // ... usar conn ...
 *   db.closeConnection();
 */
public class DatabaseConnection {

    // Parámetros leídos desde config.properties
    private String url;
    private String user;
    private String password;
    private int    loginTimeout;

    // La conexión activa. Null si no hay conexión establecida.
    private Connection connection;

    /**
     * Constructor: carga la configuración desde config.properties.
     * Lanza IllegalStateException si el archivo no existe o está incompleto.
     */
    public DatabaseConnection() {
        loadProperties();
    }

    /**
     * Lee config.properties desde el classpath (resources/).
     * Almacena los valores en los campos de la clase.
     */
    private void loadProperties() {
        // Nombre del archivo de configuración en resources/
        final String CONFIG_FILE = "config.properties";

        // getResourceAsStream busca el archivo dentro del classpath compilado
        try (InputStream input = getClass().getClassLoader()
                .getResourceAsStream(CONFIG_FILE)) {

            if (input == null) {
                throw new IllegalStateException(
                    "No se encontró el archivo de configuración: " + CONFIG_FILE +
                    "\nAsegúrate de que existe en src/main/resources/"
                );
            }

            Properties props = new Properties();
            props.load(input);

            this.url          = props.getProperty("db.url");
            this.user         = props.getProperty("db.user");
            this.password     = props.getProperty("db.password", "");
            this.loginTimeout = Integer.parseInt(
                props.getProperty("db.loginTimeout", "10")
            );

            // Validar que los campos obligatorios estén presentes
            if (url == null || url.isBlank()) {
                throw new IllegalStateException(
                    "La propiedad 'db.url' no está definida en config.properties"
                );
            }
            if (user == null || user.isBlank()) {
                throw new IllegalStateException(
                    "La propiedad 'db.user' no está definida en config.properties"
                );
            }

        } catch (IOException e) {
            throw new IllegalStateException(
                "Error al leer config.properties: " + e.getMessage(), e
            );
        }
    }

    /**
     * Establece y retorna la conexión JDBC con PostgreSQL.
     *
     * Si ya existe una conexión abierta y válida, la retorna directamente
     * sin abrir una nueva (reutilización de conexión).
     *
     * @return Connection objeto de conexión activa
     * @throws SQLException si no se puede establecer la conexión
     */
    public Connection getConnection() throws SQLException {
        // Si la conexión ya está abierta, la reutilizamos
        if (connection != null && !connection.isClosed()) {
            return connection;
        }

        // Configurar el tiempo límite de espera de inicio de sesión
        DriverManager.setLoginTimeout(loginTimeout);

        // Abrir la conexión con los parámetros del archivo de configuración
        connection = DriverManager.getConnection(url, user, password);

        return connection;
    }

    /**
     * Cierra la conexión activa de forma segura.
     * Si no hay conexión abierta, el método no hace nada.
     *
     * @throws SQLException si ocurre un error al cerrar la conexión
     */
    public void closeConnection() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
            connection = null; // Limpiar la referencia
        }
    }

    /**
     * Verifica si existe una conexión abierta y válida.
     *
     * @return true si la conexión está activa, false en caso contrario
     */
    public boolean isConnected() {
        try {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    /**
     * Retorna la URL de conexión configurada (sin credenciales).
     * Útil para mostrar información de estado en la interfaz.
     */
    public String getUrl() {
        return url;
    }
}
