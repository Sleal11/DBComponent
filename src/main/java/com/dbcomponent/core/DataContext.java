package com.dbcomponent.core;

import com.dbcomponent.record.RecordService;

/**
 * Un "contexto" empareja un origen de datos con SU dominio: conexión, dialecto,
 * entidad y servicios. Cada base de datos puede tener un dominio distinto.
 */
public interface DataContext {

    String name();

    RecordService service();

    ConnectionProvider provider();

    /** Abre la conexión y, si está configurado, crea el esquema desde metadatos. */
    void open();

    void close();
}
