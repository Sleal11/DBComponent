package com.dbcomponent.record;

import com.dbcomponent.core.ConnectionProvider;
import com.dbcomponent.core.Dialect;
import com.dbcomponent.core.EntityMapping;

/**
 * Punto de extensión para enchufar cualquier dominio al framework.
 *
 * <p>No hay que tocar el componente ni la interfaz: basta con implementar este
 * interfaz y declarar la clase en {@code db.profiles.<perfil>.entity}. Los
 * descriptores derivados de una base existente pueden sobrescribir
 * {@link #prepare(ConnectionProvider, Dialect)} y construir sus metadatos de
 * forma perezosa cuando el contexto se abre.</p>
 */
public interface EntityDescriptor {

    EntityMapping<?> entityMapping();

    RecordDefinition recordDefinition();

    /** Prepara el descriptor antes de leer metadatos. Por defecto no hace nada. */
    default void prepare(ConnectionProvider provider, Dialect dialect) {
        // Los descriptores estáticos ya traen sus metadatos completos.
    }
}
