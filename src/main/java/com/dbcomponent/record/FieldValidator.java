package com.dbcomponent.record;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Reglas de validación reutilizables.
 *
 * <p>Están separadas de {@link FieldDefinition}, que sólo describe cómo se
 * muestra un campo. Las reglas concretas se declaran en el descriptor del
 * dominio; aquí viven las implementaciones genéricas.</p>
 */
public final class FieldValidator {

    private FieldValidator() {
    }

    /** Regla genérica de correo electrónico. */
    public static Predicate<String> email() {
        return value -> value.contains("@");
    }

    /** Regla genérica de número entero positivo (sin signo). */
    public static Predicate<String> integer() {
        return value -> value.chars().allMatch(Character::isDigit);
    }

    /** Regla genérica de número decimal, con signo opcional. */
    public static Predicate<String> number() {
        return value -> value.matches("-?\\d+(\\.\\d+)?");
    }

    /** Devuelve un mensaje de error o {@code null} si el valor es válido. */
    public static String validate(FieldDefinition field, String value) {
        if (field.required() && (value == null || value.isBlank())) {
            return "El campo '" + field.label() + "' es obligatorio.";
        }
        Predicate<String> rule = field.validator();
        if (rule != null && value != null && !rule.test(value)) {
            return field.validationMessage();
        }
        return null;
    }

    /** Valida todos los campos editables y devuelve los errores por propiedad. */
    public static Map<String, String> validateAll(RecordDefinition definition,
                                                  Map<String, Object> rawValues) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldDefinition field : definition.editableFields()) {
            Object value = rawValues.get(field.property());
            String text = value == null ? "" : value.toString().trim();
            String error = validate(field, text);
            if (error != null) {
                errors.put(field.property(), error);
            }
        }
        return errors;
    }
}
