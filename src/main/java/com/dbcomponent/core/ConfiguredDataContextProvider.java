package com.dbcomponent.core;

import com.dbcomponent.record.EntityDescriptor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lee los perfiles de configuración y empareja cada uno con su descriptor.
 *
 * <p>Ejemplo: Postgres puede usar 'students' y SQLite 'pets'; el framework no
 * sabe nada de ninguno de los dos.</p>
 */
public final class ConfiguredDataContextProvider implements DataContextProvider {

    private static final Pattern PROFILE = Pattern.compile("^db\\.profiles\\.([^.]+)\\..+$");

    private final Map<String, DataContext> contexts = new LinkedHashMap<>();
    private final String activeName;

    public ConfiguredDataContextProvider(Properties props,
                                         Map<String, EntityDescriptor> descriptors,
                                         String activeOverride) {
        Set<String> names = new TreeSet<>();
        for (String key : props.stringPropertyNames()) {
            Matcher matcher = PROFILE.matcher(key);
            if (matcher.matches()) {
                names.add(matcher.group(1));
            }
        }
        if (!isBlank(props.getProperty("db.url"))) {
            names.add("postgres");
        }

        for (String name : names) {
            String prefix = "db.profiles." + name + ".";
            String url = value(props, prefix, "url", "db.url");
            if (isBlank(url)) {
                continue;
            }
            String dialect = value(props, prefix, "dialect", "db.dialect");
            String entityKey = value(props, prefix, "entity", "db.entity");
            if (isBlank(entityKey)) {
                throw new IllegalStateException(
                    "El perfil '" + name + "' no declara 'db.profiles." + name + ".entity'");
            }
            boolean createSchema = Boolean.parseBoolean(
                value(props, prefix, "createSchema", "db.createSchema", "false"));

            ConfigConnectionProvider provider = new ConfigConnectionProvider(
                url,
                value(props, prefix, "user", "db.user"),
                value(props, prefix, "password", "db.password"),
                ConfigConnectionProvider.toInt(
                    value(props, prefix, "loginTimeout", "db.loginTimeout", "10")),
                value(props, prefix, "driver", "db.driver"),
                dialect);

            contexts.put(name, new DescriptorContext(
                name, provider, dialect, resolveDescriptor(entityKey, descriptors), createSchema));
        }

        String active = !isBlank(activeOverride) ? activeOverride : props.getProperty("db.active");
        if (isBlank(active) || !contexts.containsKey(active)) {
            active = contexts.containsKey("postgres")
                ? "postgres"
                : contexts.keySet().stream().findFirst().orElse(null);
        }
        this.activeName = active;
    }

    public static ConfiguredDataContextProvider load(Map<String, EntityDescriptor> descriptors) {
        return new ConfiguredDataContextProvider(ConfigLoader.load(), descriptors, null);
    }

    public static ConfiguredDataContextProvider load(Map<String, EntityDescriptor> descriptors,
                                                     String activeOverride) {
        return new ConfiguredDataContextProvider(ConfigLoader.load(), descriptors, activeOverride);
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
            throw new IllegalArgumentException(
                "Contexto desconocido: '" + name + "'. Disponibles: " + names());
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
        if (failure != null) {
            throw failure;
        }
    }

    private static EntityDescriptor resolveDescriptor(String key,
                                                      Map<String, EntityDescriptor> descriptors) {
        EntityDescriptor registered = descriptors.get(key);
        if (registered != null) {
            return registered;
        }
        try {
            Object instance = Class.forName(key).getDeclaredConstructor().newInstance();
            if (instance instanceof EntityDescriptor descriptor) {
                return descriptor;
            }
            throw new IllegalStateException(
                "La clase '" + key + "' no implementa EntityDescriptor");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("No se pudo cargar el descriptor '" + key + "'", e);
        }
    }

    private static String value(Properties props, String prefix, String key, String legacyKey) {
        return value(props, prefix, key, legacyKey, null);
    }

    private static String value(Properties props, String prefix, String key,
                                String legacyKey, String defaultValue) {
        String specific = props.getProperty(prefix + key);
        if (!isBlank(specific)) {
            return specific;
        }
        String legacy = props.getProperty(legacyKey);
        return !isBlank(legacy) ? legacy : defaultValue;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
