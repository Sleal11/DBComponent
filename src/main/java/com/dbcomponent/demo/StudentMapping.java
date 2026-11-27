package com.dbcomponent.demo;

import com.dbcomponent.core.ColumnMapping;
import com.dbcomponent.core.EntityMapping;
import com.dbcomponent.core.Keys;
import com.dbcomponent.model.Student;
import com.dbcomponent.record.EntityDescriptor;
import com.dbcomponent.record.FieldDefinition;
import com.dbcomponent.record.FieldValidator;
import com.dbcomponent.record.RecordDefinition;

import java.sql.Types;
import java.util.List;

/**
 * Descriptor del dominio de ejemplo "estudiantes".
 *
 * <p>Esto es código de la aplicación, no de la librería: se puede sustituir
 * por otro descriptor sin tocar el componente ni la interfaz.</p>
 */
public final class StudentMapping implements EntityDescriptor {

    public static final String TABLE = "students";

    private static final List<ColumnMapping<Student>> COLUMNS = List.of(
        ColumnMapping.column("id", Types.INTEGER, Student::getId, (s, v) -> s.setId(Keys.asInt(v)))
            .primaryKey().label("ID").build(),
        ColumnMapping.column("first_name", Types.VARCHAR, Student::getFirstName,
                (s, v) -> s.setFirstName(Keys.asString(v)))
            .size(100).notNull().label("Nombre").build(),
        ColumnMapping.column("last_name", Types.VARCHAR, Student::getLastName,
                (s, v) -> s.setLastName(Keys.asString(v)))
            .size(100).notNull().label("Apellido").build(),
        ColumnMapping.column("id_card", Types.VARCHAR, Student::getIdCard,
                (s, v) -> s.setIdCard(Keys.asString(v)))
            .size(20).notNull().unique().label("Cédula").build(),
        ColumnMapping.column("email", Types.VARCHAR, Student::getEmail,
                (s, v) -> s.setEmail(Keys.asString(v)))
            .size(150).notNull().unique().label("Correo").build(),
        ColumnMapping.column("career", Types.VARCHAR, Student::getCareer,
                (s, v) -> s.setCareer(Keys.asString(v)))
            .size(150).notNull().label("Carrera").build()
    );

    @Override
    public EntityMapping<Student> entityMapping() {
        return entity();
    }

    @Override
    public RecordDefinition recordDefinition() {
        return definition();
    }

    public static EntityMapping<Student> entity() {
        return EntityMapping.of(TABLE, Student::new, COLUMNS)
            .orderBy("last_name", true)
            .orderBy("first_name", true);
    }

    public static RecordDefinition definition() {
        return new RecordDefinition("Estudiante", "Estudiantes", List.of(
            FieldDefinition.key("id", "ID").build(),
            FieldDefinition.text("first_name", "Nombre *", 100).required().build(),
            FieldDefinition.text("last_name", "Apellido *", 100).required().build(),
            FieldDefinition.text("id_card", "Cédula *", 20).required().build(),
            FieldDefinition.text("email", "Correo *", 150).required()
                .validator(FieldValidator.email(),
                    "El correo electrónico no tiene un formato válido.")
                .build(),
            FieldDefinition.text("career", "Carrera *", 150).required().build()
        ));
    }
}
