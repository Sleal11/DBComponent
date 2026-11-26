package com.dbcomponent.database;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;// - 
import java.sql.DriverManager; // - 
import java.sql.SQLException; // -
import java.util.Properties;

// HACERLO MAS DESACOPLADO 

public class DatabaseConnection {

    // Parámetros leídos desde config.properties
    private String url;
    private String user;
    private String password;
    private int    loginTimeout;

    // La conexión activa. Null si no hay conexión establecida.
    private Connection connection;

    public DatabaseConnection() {
        loadProperties();
    }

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

    public void closeConnection() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
            connection = null; // Limpiar la referencia
        }
    }

    public boolean isConnected() {
        try {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    public String getUrl() {
        return url;
    }
}
