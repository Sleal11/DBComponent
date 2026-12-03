package com.dbcomponent.core;

import com.dbcomponent.queries.NamedQueryStore;
import com.dbcomponent.record.FieldDefinition;
import com.dbcomponent.record.FieldValidator;
import com.dbcomponent.record.QueryRecordService;
import com.dbcomponent.record.RecordDefinition;
import com.dbcomponent.record.RecordService;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Carga perfiles de configuración y crea contextos basados en consultas JSON.
 * No usa mapping de entidades: el contexto se define por queries + metadatos de campos en config.
 */
public final class ConfiguredDataContextProvider implements DataContextProvider {

    private final Map<String, DataContext> contexts = new LinkedHashMap<>();
    private final String activeName;

    public ConfiguredDataContextProvider(Properties props, String activeOverride) {
        Set<String> names = ConfigProfiles.names(props);
        Map<String, NamedQueryStore> stores = new LinkedHashMap<>();

        for (String name : names) {
            String url = ConfigProfiles.value(props, name, "url", "db.url");
            if (ConfigProfiles.isBlank(url)) {
                continue;
            }

            String dialect = ConfigProfiles.value(props, name, "dialect", "db.dialect");
            boolean createSchema = Boolean.parseBoolean(
                ConfigProfiles.value(props, name, "createSchema", "db.createSchema", "false"));

            ConfigConnectionProvider provider = new ConfigConnectionProvider(
                url,
                ConfigProfiles.value(props, name, "user", "db.user"),
                ConfigProfiles.value(props, name, "password", "db.password"),
                ConfigConnectionProvider.toInt(
                    ConfigProfiles.value(props, name, "loginTimeout", "db.loginTimeout", "10")),
                ConfigProfiles.value(props, name, "driver", "db.driver"),
                dialect);

            NamedQueryStore store = resolveStore(props, name, stores);
            RecordService service = buildService(props, name, provider, store);
            contexts.put(name, new QueryDataContext(name, provider, service));
        }

        this.activeName = ConfigProfiles.activeName(props, contexts, activeOverride);
    }

    public static ConfiguredDataContextProvider load() {
        return new ConfiguredDataContextProvider(ConfigLoader.load(), null);
    }

    public static ConfiguredDataContextProvider load(String activeOverride) {
        return new ConfiguredDataContextProvider(ConfigLoader.load(), activeOverride);
    }

    // Compatibilidad con llamadas anteriores.
    public static ConfiguredDataContextProvider load(Map<String, ?> ignored, String activeOverride) {
        return load(activeOverride);
    }

    public static ConfiguredDataContextProvider load(Map<String, ?> ignored) {
        return load();
    }

    @Override
    public List<String> names() {
        return new ArrayList<>(contexts.keySet());
    }

    @Override
    public String activeName() {
        return activeName;
    }

    @Override
    public DataContext get(String name) {
        DataContext context = contexts.get(name);
        if (context == null) {
            throw new IllegalArgumentException("Contexto desconocido: '" + name + "'. Disponibles: " + names());
        }
        return context;
    }

    @Override
    public void close() {
        DataAccessException failure = null;
        for (DataContext context : contexts.values()) {
            try {
                context.close();
            } catch (RuntimeException e) {
                if (failure == null) {
                    failure = new DataAccessException("Error al cerrar '" + context.name() + "'", e);
                }
            }
        }
        if (failure != null) throw failure;
    }

    private static NamedQueryStore resolveStore(Properties props, String profile, Map<String, NamedQueryStore> stores) {
        String resource = ConfigProfiles.value(props, profile, "queriesResource", "db.queriesResource", "Queries.json");
        String path = ConfigProfiles.value(props, profile, "queriesPath", "db.queriesPath");
        String key = !ConfigProfiles.isBlank(path) ? "path:" + path : "resource:" + resource;
        return stores.computeIfAbsent(key, k -> {
            if (!ConfigProfiles.isBlank(path)) {
                return NamedQueryStore.fromPath(Path.of(path));
            }
            return NamedQueryStore.fromResource(resource);
        });
    }

    private static RecordService buildService(Properties props, String profile,
                                              ConnectionProvider provider, NamedQueryStore store) {
        String fieldsSpec = ConfigProfiles.value(props, profile, "fields", "db.fields");
        if (ConfigProfiles.isBlank(fieldsSpec)) {
            // Perfil sin contexto CRUD; crear definición mínima para que el sistema no falle al listarlo.
            RecordDefinition empty = new RecordDefinition(profile, profile, List.of());
            return new QueryRecordService(provider, store, empty,
                first(props, profile, "query.selectAll", "selectAll"),
                first(props, profile, "query.insert", "insert"),
                first(props, profile, "query.update", "update"),
                first(props, profile, "query.delete", "delete"),
                first(props, profile, "query.count", "count"),
                List.of(), List.of(), List.of(), null, true);
        }

        List<FieldDefinition> fields = parseFields(fieldsSpec);
        String keyProperty = resolveKey(fields, ConfigProfiles.value(props, profile, "key", "db.key"));
        boolean keyAuto = Boolean.parseBoolean(ConfigProfiles.value(props, profile, "keyAuto", "db.keyAuto", "true"));
        FieldDefinition keyField = fields.stream().filter(f -> f.property().equals(keyProperty)).findFirst().orElse(null);
        if (keyField != null) keyAuto = keyField.isKey() && !keyField.editable();

        String entityName = ConfigProfiles.value(props, profile, "entityName", "db.entityName", capitalize(profile));
        String entityPlural = ConfigProfiles.value(props, profile, "entityPlural", "db.entityPlural", entityName + "s");

        RecordDefinition definition = new RecordDefinition(entityName, entityPlural, fields);

        String selectAll = q(props, profile, "selectAll");
        String insert = q(props, profile, "insert");
        String update = q(props, profile, "update");
        String delete = q(props, profile, "delete");
        String count = q(props, profile, "count");

        List<String> insertParams = csv(ConfigProfiles.value(props, profile, "query.insert.params", "db.query.insert.params"));
        List<String> updateParams = csv(ConfigProfiles.value(props, profile, "query.update.params", "db.query.update.params"));
        List<String> deleteParams = csv(ConfigProfiles.value(props, profile, "query.delete.params", "db.query.delete.params"));

        if (insertParams.isEmpty()) insertParams = defaultInsertParams(fields, keyProperty);
        if (updateParams.isEmpty()) updateParams = defaultUpdateParams(fields, keyProperty);
        if (deleteParams.isEmpty()) deleteParams = List.of(keyProperty);

        return new QueryRecordService(provider, store, definition,
            selectAll, insert, update, delete, count,
            insertParams, updateParams, deleteParams, keyProperty, keyAuto);
    }

    private static String q(Properties props, String profile, String op) {
        String value = ConfigProfiles.value(props, profile, "query." + op, "db.query." + op);
        if (!ConfigProfiles.isBlank(value)) return value.trim();
        // Convención por defecto: <profile>.<op>
        return profile + "." + op;
    }

    private static String first(Properties props, String profile, String key, String legacy) {
        String value = ConfigProfiles.value(props, profile, key, "db." + key);
        if (ConfigProfiles.isBlank(value)) value = ConfigProfiles.value(props, profile, legacy, "db." + legacy);
        return ConfigProfiles.isBlank(value) ? null : value.trim();
    }

    private static List<FieldDefinition> parseFields(String spec) {
        List<FieldDefinition> fields = new ArrayList<>();
        for (String part : spec.split(";")) {
            String item = part.trim();
            if (item.isEmpty()) continue;
            String[] tokens = item.split(":");
            if (tokens.length < 2) continue;
            String property = tokens[0].trim();
            String type = tokens[1].trim().toLowerCase(Locale.ROOT);
            boolean key = false;
            boolean auto = false;
            boolean required = false;
            boolean editable = true;
            int maxLength = 255;
            String label = humanize(property);

            boolean email = false;
            for (int i = 2; i < tokens.length; i++) {
                String flag = tokens[i].trim();
                String lower = flag.toLowerCase(Locale.ROOT);
                if (lower.equals("key") || lower.equals("pk")) key = true;
                else if (lower.equals("auto") || lower.equals("autoincrement") || lower.equals("autogenerated")) auto = true;
                else if (lower.equals("required") || lower.equals("notnull")) required = true;
                else if (lower.equals("readonly")) editable = false;
                else if (lower.equals("email")) email = true;
                else if (lower.startsWith("max=")) maxLength = parseInt(flag.substring(4), 255);
                else if (lower.startsWith("label=")) label = flag.substring(6);
            }

            if (key) {
                FieldDefinition.Builder b = FieldDefinition.key(property, label);
                if (!auto) b.editable(true).required();
                fields.add(b.build());
            } else {
                FieldDefinition.Builder b = FieldDefinition.text(property, label, maxLength);
                if (required) b.required();
                b.editable(editable);
                if (isNumeric(type)) b.validator(FieldValidator.number(), "El campo '" + label + "' debe ser un número.");
                if (email) b.validator(FieldValidator.email(), "El correo electrónico no tiene un formato válido.");
                fields.add(b.build());
            }
        }
        return fields;
    }

    private static boolean isNumeric(String type) {
        return type.equals("integer") || type.equals("int") || type.equals("long")
            || type.equals("decimal") || type.equals("number") || type.equals("float")
            || type.equals("double") || type.equals("numeric");
    }

    private static String resolveKey(List<FieldDefinition> fields, String configuredKey) {
        if (!ConfigProfiles.isBlank(configuredKey)) return configuredKey.trim();
        return fields.stream().filter(FieldDefinition::isKey).map(FieldDefinition::property).findFirst().orElse("id");
    }

    private static List<String> defaultInsertParams(List<FieldDefinition> fields, String key) {
        List<String> params = new ArrayList<>();
        for (FieldDefinition f : fields) {
            if (f.isKey()) continue;
            params.add(f.property());
        }
        return params;
    }

    private static List<String> defaultUpdateParams(List<FieldDefinition> fields, String key) {
        List<String> params = new ArrayList<>();
        for (FieldDefinition f : fields) {
            if (f.isKey()) continue;
            params.add(f.property());
        }
        params.add(key);
        return params;
    }

    private static List<String> csv(String value) {
        if (ConfigProfiles.isBlank(value)) return new ArrayList<>();
        List<String> out = new ArrayList<>();
        for (String part : value.split(",")) {
            String p = part.trim();
            if (!p.isEmpty()) out.add(p);
        }
        return out;
    }

    private static int parseInt(String value, int defaultValue) {
        try { return Integer.parseInt(value.trim()); }
        catch (Exception e) { return defaultValue; }
    }

    private static String capitalize(String value) {
        if (value == null || value.isBlank()) return value;
        String v = value.trim();
        return Character.toUpperCase(v.charAt(0)) + v.substring(1);
    }

    private static String humanize(String raw) {
        String spaced = raw.replace('_', ' ').replace('-', ' ').trim();
        if (spaced.isEmpty()) return raw;
        String[] parts = spaced.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) sb.append(part.substring(1).toLowerCase(Locale.ROOT));
        }
        return sb.toString();
    }
}
