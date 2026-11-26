package com.dbcomponent.core;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Abstracción de la conexión JDBC.
 *
 * <p>La capa de datos depende de esta interfaz y no de {@code DriverManager},
 * de un archivo de configuración concreto ni de un gestor de base de datos.
 * El proveedor es dueño del ciclo de vida de la conexión: los repositorios
 * la usan pero no la cierran.</p>
 */
public interface ConnectionProvider extends AutoCloseable {

    /** Obtiene (o reutiliza) una conexión JDBC activa. */
    Connection getConnection() throws SQLException;

    /** Comprueba si existe una conexión abierta. */
    default boolean isConnected() {
        try {
            Connection connection = getConnection();
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    /** Descripción legible del origen de datos (normalmente la URL JDBC). */
    String getDescription();

    /** Cierra los recursos del proveedor. */
    @Override
    default void close() throws SQLException {
        // Los proveedores que mantengan una conexión abierta deben sobrescribirla.
    }
}
