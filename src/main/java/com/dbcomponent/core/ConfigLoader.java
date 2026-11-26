package com.dbcomponent.core;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** Carga propiedades del classpath y permite sobrescribirlas por propiedades del sistema. */
public final class ConfigLoader {

    public static final String DEFAULT_RESOURCE = "config.properties";

    private ConfigLoader() {
    }

    public static Properties load() {
        return fromResource(System.getProperty("db.config.resource", DEFAULT_RESOURCE));
    }

    public static Properties fromResource(String resource) {
        Properties props = new Properties();
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        try (InputStream in = loader.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException(
                    "No se encontró el archivo de configuración '" + resource + "' en el classpath");
            }
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Error al leer '" + resource + "': " + e.getMessage(), e);
        }

        // -Ddb.url=... , -Ddb.active=sqlite , etc. tienen prioridad sobre el archivo.
        System.getProperties().stringPropertyNames().stream()
            .filter(key -> key.startsWith("db."))
            .forEach(key -> props.setProperty(key, System.getProperty(key)));
        return props;
    }
}
