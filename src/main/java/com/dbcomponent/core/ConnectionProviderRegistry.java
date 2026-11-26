package com.dbcomponent.core;

import java.sql.SQLException;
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
 * Registro de orígenes de datos. Permite tener varios gestores configurados
 * (por ejemplo Postgres y SQLite) y seleccionar cuál está activo.
 */
public final class ConnectionProviderRegistry implements AutoCloseable {

    private static final Pattern PROFILE = Pattern.compile("^db\\.profiles\\.([^.]+)\\.url$");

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
        Set<String> names = new TreeSet<>();
        for (String key : props.stringPropertyNames()) {
            Matcher matcher = PROFILE.matcher(key);
            if (matcher.matches()) {
                names.add(matcher.group(1));
            }
        }
        for (String name : names) {
            found.put(name, ConfigConnectionProvider.fromProfile(props, name));
        }

        // Compatibilidad: la configuración plana original se registra como "postgres".
        String legacyUrl = props.getProperty("db.url");
        if (legacyUrl != null && !legacyUrl.isBlank()
                && !found.containsKey("postgres") && !found.containsKey("default")) {
            found.put("postgres", ConfigConnectionProvider.fromLegacy(props));
        }

        String active = props.getProperty("db.active");
        if (active == null || !found.containsKey(active)) {
            active = found.containsKey("postgres")
                ? "postgres"
                : found.keySet().stream().findFirst().orElse(null);
        }
        return new ConnectionProviderRegistry(found, active, props);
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
        String value = properties.getProperty("db.profiles." + profile + ".dialect");
        return value != null ? value : properties.getProperty("db.dialect");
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
