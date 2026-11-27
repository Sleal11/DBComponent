package com.dbcomponent.core;

import com.dbcomponent.record.EntityDescriptor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Lee los perfiles de configuración y empareja cada uno con su descriptor.
 *
 * <p>Ejemplo: Postgres puede usar 'students' y SQLite 'pets'; el framework no
 * sabe nada de ninguno de los dos.</p>
 */
public final class ConfiguredDataContextProvider implements DataContextProvider {

    private final Map<String, DataContext> contexts = new LinkedHashMap<>();
    private final String activeName;

    public ConfiguredDataContextProvider(Properties props,
                                         Map<String, EntityDescriptor> descriptors,
                                         String activeOverride) {
        Set<String> names = ConfigProfiles.names(props);
        for (String name : names) {
            String url = ConfigProfiles.value(props, name, "url", "db.url");
            if (ConfigProfiles.isBlank(url)) {
                continue;
            }
            String dialect = ConfigProfiles.value(props, name, "dialect", "db.dialect");
            String entityKey = ConfigProfiles.value(props, name, "entity", "db.entity");
            String table = ConfigProfiles.value(props, name, "table", "db.table");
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

            EntityDescriptor descriptor = resolveDescriptor(
                name, provider, entityKey, table, props, descriptors);
            contexts.put(name, new DescriptorContext(name, provider, dialect, descriptor, createSchema));
        }

        this.activeName = ConfigProfiles.activeName(props, contexts, activeOverride);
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

    private static EntityDescriptor resolveDescriptor(String profileName,
                                                      ConfigConnectionProvider provider,
                                                      String entityKey,
                                                      String table,
                                                      Properties props,
                                                      Map<String, EntityDescriptor> descriptors) {
        boolean metadataMarker = isMetadataMarker(entityKey);
        if (!ConfigProfiles.isBlank(table) || metadataMarker) {
            String actualTable = ConfigProfiles.isBlank(table)
                ? (metadataMarker ? profileName : null)
                : table.trim();
            if (ConfigProfiles.isBlank(actualTable)) {
                throw new IllegalStateException(
                    "El perfil '" + profileName + "' usa introspección pero no declara 'table'");
            }
            return new MapEntityDescriptor(
                provider,
                actualTable,
                ConfigProfiles.value(props, profileName, "schema", "db.schema"),
                ConfigProfiles.value(props, profileName, "entityName", "db.entityName"),
                ConfigProfiles.value(props, profileName, "entityPlural", "db.entityPlural"));
        }

        if (ConfigProfiles.isBlank(entityKey)) {
            throw new IllegalStateException(
                "El perfil '" + profileName + "' no declara 'db.profiles." + profileName + ".entity'");
        }

        EntityDescriptor registered = descriptors.get(entityKey);
        if (registered != null) {
            return registered;
        }
        try {
            Object instance = Class.forName(entityKey).getDeclaredConstructor().newInstance();
            if (instance instanceof EntityDescriptor descriptor) {
                return descriptor;
            }
            throw new IllegalStateException(
                "La clase '" + entityKey + "' no implementa EntityDescriptor");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("No se pudo cargar el descriptor '" + entityKey + "'", e);
        }
    }

    private static boolean isMetadataMarker(String key) {
        if (ConfigProfiles.isBlank(key)) {
            return false;
        }
        String normalized = key.trim().toLowerCase(Locale.ROOT);
        return normalized.equals("metadata")
            || normalized.equals("introspect")
            || normalized.equals("jdbc")
            || normalized.equals("map")
            || normalized.equals(MapEntityDescriptor.class.getName().toLowerCase(Locale.ROOT));
    }
}
