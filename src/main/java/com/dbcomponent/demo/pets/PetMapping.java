package com.dbcomponent.demo.pets;

import com.dbcomponent.core.ColumnMapping;
import com.dbcomponent.core.EntityMapping;
import com.dbcomponent.core.Keys;
import com.dbcomponent.record.EntityDescriptor;
import com.dbcomponent.record.FieldDefinition;
import com.dbcomponent.record.FieldValidator;
import com.dbcomponent.record.RecordDefinition;

import java.sql.Types;
import java.util.List;

/**
 * Segundo dominio, preparado para una base SQLite distinta.
 * No hay script SQL: el esquema se genera desde estos metadatos.
 */
public final class PetMapping implements EntityDescriptor {

    public static final String TABLE = "pets";

    private static final List<ColumnMapping<Pet>> COLUMNS = List.of(
        ColumnMapping.column("id", Types.INTEGER, Pet::getId, (p, v) -> p.setId(Keys.asInt(v)))
            .primaryKey().label("ID").build(),
        ColumnMapping.column("name", Types.VARCHAR, Pet::getName, (p, v) -> p.setName(Keys.asString(v)))
            .size(80).notNull().label("Nombre").build(),
        ColumnMapping.column("species", Types.VARCHAR, Pet::getSpecies,
                (p, v) -> p.setSpecies(Keys.asString(v)))
            .size(50).notNull().label("Especie").build(),
        ColumnMapping.column("age", Types.INTEGER, Pet::getAge, (p, v) -> p.setAge(Keys.asInt(v)))
            .notNull().label("Edad").build(),
        ColumnMapping.column("owner", Types.VARCHAR, Pet::getOwner, (p, v) -> p.setOwner(Keys.asString(v)))
            .size(100).label("Dueño").build()
    );

    @Override
    public EntityMapping<Pet> entityMapping() {
        return entity();
    }

    @Override
    public RecordDefinition recordDefinition() {
        return definition();
    }

    public static EntityMapping<Pet> entity() {
        return EntityMapping.of(TABLE, Pet::new, COLUMNS).orderBy("name", true);
    }

    public static RecordDefinition definition() {
        return new RecordDefinition("Mascota", "Mascotas", List.of(
            FieldDefinition.key("id", "ID").build(),
            FieldDefinition.text("name", "Nombre *", 80).required().build(),
            FieldDefinition.text("species", "Especie *", 50).required().build(),
            FieldDefinition.text("age", "Edad *", 3).required()
                .validator(FieldValidator.integer(),
                    "La edad debe ser un número entero.")
                .build(),
            FieldDefinition.text("owner", "Dueño", 100).build()
        ));
    }
}
