package com.dbcomponent.ui;

import com.dbcomponent.core.DataContext;
import com.dbcomponent.core.DataContextProvider;
import com.dbcomponent.record.FieldValidator;
import com.dbcomponent.record.RecordDefinition;
import com.dbcomponent.record.RecordRow;
import com.dbcomponent.record.RecordService;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MainWindowController implements AutoCloseable {

    private final DataContextProvider contexts;
    private DataContext context;
    private RecordService service;
    private String activeName;

    public MainWindowController(DataContextProvider contexts) {
        this.contexts = contexts;
        this.activeName = contexts.activeName();
        if (this.activeName == null) {
            throw new IllegalStateException("El catálogo de contextos está vacío");
        }
        this.context = contexts.get(this.activeName);
        this.service = context.service();
    }

    public List<String> contextNames() {
        return contexts.names();
    }

    public String activeName() {
        return activeName;
    }

    public RecordDefinition definition() {
        return service.definition();
    }

    public boolean isConnected() {
        return service.isConnected();
    }

    public String connectionInfo() {
        return service.connectionInfo();
    }

    public List<RecordRow> rows() {
        return service.findAll();
    }

    /** Abre el contexto activo y, si está configurado, crea el esquema. */
    public void openActive() {
        context.open();
    }

    public RecordRow insert(Map<String, Object> values) {
        return service.insert(values);
    }

    public boolean update(Object id, Map<String, Object> values) {
        return service.update(id, values);
    }

    public boolean delete(Object id) {
        return service.delete(id);
    }

    /** Normaliza y valida los valores crudos del formulario. */
    public Map<String, Object> validated(Map<String, Object> rawValues) {
        RecordDefinition definition = service.definition();
        Map<String, String> errors = FieldValidator.validateAll(definition, rawValues);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors.values().iterator().next());
        }
        Map<String, Object> values = new LinkedHashMap<>();
        for (var field : definition.editableFields()) {
            Object value = rawValues.get(field.property());
            values.put(field.property(), value == null ? "" : value.toString().trim());
        }
        return values;
    }

    /** Cambia de base de datos y de dominio a la vez. */
    public void switchContext(String name) {
        if (name == null || name.equals(activeName)) {
            return;
        }
        DataContext candidate = null;
        try {
            candidate = contexts.get(name);
            candidate.open();
            RecordService nextService = candidate.service();
            service.close();

            context = candidate;
            service = nextService;
            activeName = name;
        } catch (RuntimeException e) {
            if (candidate != null && candidate != context) {
                try {
                    candidate.close();
                } catch (RuntimeException ignored) {
                    // Se conserva el error original del cambio de contexto.
                }
            }
            throw e;
        }
    }

    @Override
    public void close() {
        contexts.close();
    }

    public static final class ValidationException extends RuntimeException {
        public ValidationException(String message) {
            super(message);
        }
    }
}
