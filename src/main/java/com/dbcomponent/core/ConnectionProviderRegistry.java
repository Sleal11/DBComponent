package com.dbcomponent.core;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Registro adaptador de orígenes de datos (ruta legacy).
 *
 * <p>La lógica de perfiles está en {@link ConfigProfiles}, compartida con la
 * arquitectura actual; aquí sólo se construyen proveedores de conexión.</p>
 */
public final class ConnectionProviderRegistry implements AutoCloseable {

    private final Map<String, ConnectionProvider> providers = new LinkedHashMap<>();
    private final String activeName;
    private final Properties properties;

    public ConnectionProviderRegistry(Map<String, ConnectionProvider> providers,
                                      String activeName, Properties properties) {
        this.providers.putAll(providers);
        this.activeName = activeName;
        this.properties = properties;
    }

    public static ConnectionProviderRegistry fromProperties(Properties props) {
        Map<String, ConnectionProvider> found = new LinkedHashMap<>();
        Set<String> names = ConfigProfiles.names(props);
        for (String name : names) {
            if (ConfigProfiles.hasUrl(props, name)) {
                found.put(name, ConfigConnectionProvider.fromProfile(props, name));
            }
        }
        return new ConnectionProviderRegistry(
            found, ConfigProfiles.activeName(props, found, null), props);
    }

    public ConnectionProvider get(String name) {
        ConnectionProvider provider = providers.get(name);
        if (provider == null) {
            throw new IllegalArgumentException(
                "Perfil de base de datos desconocido: '" + name + "'. Disponibles: " + names());
        }
        return provider;
    }

    public ConnectionProvider active() {
        if (activeName == null) {
            throw new IllegalStateException("No hay ningún origen de datos configurado");
        }
        return get(activeName);
    }

    public List<String> names() {
        return new ArrayList<>(providers.keySet());
    }

    public String activeName() {
        return activeName;
    }

    public Properties properties() {
        return properties;
    }

    /** Dialecto configurado explícitamente para un perfil, si lo hay. */
    public String dialectFor(String profile) {
        return ConfigProfiles.value(properties, profile, "dialect", "db.dialect");
    }

    @Override
    public void close() {
        closeAll();
    }

    public void closeAll() {
        SQLException first = null;
        for (ConnectionProvider provider : providers.values()) {
            try {
                provider.close();
            } catch (SQLException e) {
                if (first == null) {
                    first = e;
                }
            }
        }
        if (first != null) {
            throw new DataAccessException("Error al cerrar alguna conexión", first);
        }
    }
}
