package com.dbcomponent.core;

/** Violación de una restricción de unicidad, normalizada entre motores. */
public final class DuplicateKeyException extends DataAccessException {

    public DuplicateKeyException(String message, Throwable cause) {
        super(message, cause);
    }
}
