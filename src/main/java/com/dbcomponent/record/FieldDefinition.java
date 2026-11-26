package com.dbcomponent.record;

import java.util.function.Predicate;

/** Describe un campo del formulario/tabla sin decir nada sobre la base de datos. */
public final class FieldDefinition {

    private final String property;
    private final String label;
    private final Class<?> type;
    private final boolean required;
    private final boolean editable;
    private final boolean key;
    private final int maxLength;
    private final Predicate<String> validator;
    private final String validationMessage;

    private FieldDefinition(Builder builder) {
        this.property = builder.property;
        this.label = builder.label;
        this.type = builder.type;
        this.required = builder.required;
        this.editable = builder.editable;
        this.key = builder.key;
        this.maxLength = builder.maxLength;
        this.validator = builder.validator;
        this.validationMessage = builder.validationMessage;
    }

    public static Builder text(String property, String label, int maxLength) {
        return new Builder(property, label, String.class, maxLength);
    }

    public static Builder key(String property, String label) {
        Builder builder = new Builder(property, label, Object.class, 0);
        builder.key = true;
        builder.editable = false;
        return builder;
    }

    public String property() {
        return property;
    }

    public String label() {
        return label;
    }

    public Class<?> type() {
        return type;
    }

    public boolean required() {
        return required;
    }

    public boolean editable() {
        return editable;
    }

    public boolean isKey() {
        return key;
    }

    public int maxLength() {
        return maxLength;
    }

    /** Devuelve un mensaje de error o {@code null} si el valor es válido. */
    public String validate(String value) {
        if (required && (value == null || value.isBlank())) {
            return "El campo '" + label + "' es obligatorio.";
        }
        if (validator != null && value != null && !validator.test(value)) {
            return validationMessage;
        }
        return null;
    }

    public static final class Builder {

        private final String property;
        private final String label;
        private final Class<?> type;
        private final int maxLength;
        private boolean required;
        private boolean editable = true;
        private boolean key;
        private Predicate<String> validator;
        private String validationMessage = "Valor no válido.";

        private Builder(String property, String label, Class<?> type, int maxLength) {
            this.property = property;
            this.label = label;
            this.type = type;
            this.maxLength = maxLength;
        }

        public Builder required() {
            this.required = true;
            return this;
        }

        public Builder editable(boolean editable) {
            this.editable = editable;
            return this;
        }

        public Builder validator(Predicate<String> validator, String message) {
            this.validator = validator;
            this.validationMessage = message;
            return this;
        }

        public FieldDefinition build() {
            return new FieldDefinition(this);
        }
    }
}
