package com.dbcomponent.record;

import com.dbcomponent.core.EntityMapping;

/**
 * Punto de extensión para enchufar cualquier dominio al framework.
 *
 * <p>No hay que tocar el componente ni la interfaz: basta con implementar este
 * interfaz y declarar la clase en {@code db.profiles.<perfil>.entity}.</p>
 */
public interface EntityDescriptor {

    EntityMapping<?> entityMapping();

    RecordDefinition recordDefinition();
}
