package com.dbcomponent.core;

/** Excepción unchecked que traduce errores JDBC sin filtrar la API específica del motor. */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(java.sql.SQLException cause) {
        super(cause.getMessage(), cause);
    }
}
