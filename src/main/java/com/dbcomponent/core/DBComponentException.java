package com.dbcomponent.core;

/**
 * Excepción base del componente de base de datos.
 * Encapsula errores de conexión, consulta, transacción, metadatos o carga de archivos.
 */
public class DBComponentException extends RuntimeException {

    public DBComponentException(String message) {
        super(message);
    }

    public DBComponentException(String message, Throwable cause) {
        super(message, cause);
    }

    public DBComponentException(Throwable cause) {
        super(cause == null ? null : cause.getMessage(), cause);
    }
}
