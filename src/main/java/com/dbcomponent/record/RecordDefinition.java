package com.dbcomponent.record;

import java.util.ArrayList;
import java.util.List;

/** Descripción de la entidad que la interfaz debe mostrar, sin acoplamiento a Swing. */
public final class RecordDefinition {

    private final String entityName;
    private final String pluralName;
    private final List<FieldDefinition> fields;

    public RecordDefinition(String entityName, String pluralName, List<FieldDefinition> fields) {
        this.entityName = entityName;
        this.pluralName = pluralName;
        this.fields = List.copyOf(fields);
    }

    public String entityName() {
        return entityName;
    }

    public String pluralName() {
        return pluralName;
    }

    public List<FieldDefinition> fields() {
        return fields;
    }

    public List<FieldDefinition> editableFields() {
        return fields.stream().filter(FieldDefinition::editable).toList();
    }

    public List<FieldDefinition> tableFields() {
        List<FieldDefinition> result = new ArrayList<>();
        fields.stream().filter(FieldDefinition::isKey).forEach(result::add);
        fields.stream().filter(f -> !f.isKey() && f.editable()).forEach(result::add);
        return result;
    }

    public FieldDefinition keyField() {
        return fields.stream().filter(FieldDefinition::isKey).findFirst().orElse(null);
    }
}
