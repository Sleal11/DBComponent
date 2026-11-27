package com.dbcomponent.core;

import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utilidades compartidas para leer perfiles de configuración.
 *
 * <p>Evita que la ruta nueva ({@link ConfiguredDataContextProvider}) y la
 * adaptadora ({@link ConnectionProviderRegistry}) dupliquen el descubrimiento
 * de perfiles y las reglas de herencia de la configuración plana.</p>
 */
public final class ConfigProfiles {

    /** Nombre que recibe la configuración plana heredada (db.url, db.user...). */
    public static final String LEGACY_PROFILE = "postgres";

    private static final Pattern PROFILE = Pattern.compile("^db\\.profiles\\.([^.]+)\\..+$");

    private ConfigProfiles() {
    }

    public static Set<String> names(Properties props) {
        Set<String> names = new TreeSet<>();
        for (String key : props.stringPropertyNames()) {
            Matcher matcher = PROFILE.matcher(key);
            if (matcher.matches()) {
                names.add(matcher.group(1));
            }
        }
        if (!isBlank(props.getProperty("db.url"))) {
            names.add(LEGACY_PROFILE);
        }
        return names;
    }

    public static boolean hasUrl(Properties props, String name) {
        return !isBlank(value(props, name, "url", "db.url"));
    }

    public static String value(Properties props, String name, String key, String legacyKey) {
        return value(props, name, key, legacyKey, null);
    }

    public static String value(Properties props, String name, String key,
                               String legacyKey, String defaultValue) {
        String specific = props.getProperty("db.profiles." + name + "." + key);
        if (!isBlank(specific)) {
            return specific;
        }
        String legacy = props.getProperty(legacyKey);
        return !isBlank(legacy) ? legacy : defaultValue;
    }

    /**
     * Elige el perfil activo: argumento explícito, propiedad db.active, perfil
     * legacy 'postgres' o el primero disponible, en ese orden.
     */
    public static String activeName(Properties props, Map<String, ?> catalog, String activeOverride) {
        if (!isBlank(activeOverride) && catalog.containsKey(activeOverride)) {
            return activeOverride;
        }
        String configured = props.getProperty("db.active");
        if (!isBlank(configured) && catalog.containsKey(configured)) {
            return configured;
        }
        if (catalog.containsKey(LEGACY_PROFILE)) {
            return LEGACY_PROFILE;
        }
        return catalog.keySet().stream().findFirst().orElse(null);
    }

    public static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
