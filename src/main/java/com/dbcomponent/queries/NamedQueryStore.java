package com.dbcomponent.queries;

import com.dbcomponent.core.DBComponentException;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.lang.reflect.Type;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Carga y expone consultas SQL nombradas desde un archivo JSON.
 * Formato esperado: { "nombreConsulta": "SELECT ..." }
 */
public final class NamedQueryStore {

    private static final Type MAP_TYPE = new TypeToken<Map<String, String>>() { }.getType();
    private final Map<String, String> queries;
    private final String source;

    private NamedQueryStore(Map<String, String> queries, String source) {
        this.queries = Collections.unmodifiableMap(new LinkedHashMap<>(queries));
        this.source = source;
    }

    public static NamedQueryStore empty() {
        return new NamedQueryStore(Map.of(), "<empty>");
    }

    public static NamedQueryStore fromResource(String resourceName) {
        if (resourceName == null || resourceName.isBlank()) {
            return empty();
        }
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        try (InputStream in = loader.getResourceAsStream(resourceName)) {
            if (in == null) {
                throw new DBComponentException("No se encontró el archivo de consultas en el classpath: " + resourceName);
            }
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return fromReader(reader, "classpath:" + resourceName);
            }
        } catch (IOException e) {
            throw new DBComponentException("No se pudo leer Queries.json: " + resourceName, e);
        }
    }

    public static NamedQueryStore fromPath(Path path) {
        if (path == null) {
            return empty();
        }
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return fromReader(reader, path.toString());
        } catch (IOException e) {
            throw new DBComponentException("No se pudo leer el archivo de consultas: " + path, e);
        }
    }

    public static NamedQueryStore fromReader(Reader reader, String source) {
        try {
            Map<String, String> loaded = new Gson().fromJson(reader, MAP_TYPE);
            if (loaded == null) {
                return new NamedQueryStore(Map.of(), source);
            }
            Map<String, String> clean = new LinkedHashMap<>();
            for (Map.Entry<String, String> entry : loaded.entrySet()) {
                String name = entry.getKey() == null ? "" : entry.getKey().trim();
                String sql = entry.getValue() == null ? "" : entry.getValue().trim();
                if (name.isEmpty() || sql.isEmpty()) {
                    continue;
                }
                clean.put(name, sql);
            }
            return new NamedQueryStore(clean, source);
        } catch (RuntimeException e) {
            throw new DBComponentException("El archivo de consultas tiene un formato JSON inválido: " + source, e);
        }
    }

    public String get(String name) {
        if (name == null || name.isBlank()) {
            throw new DBComponentException("El nombre de la consulta es obligatorio");
        }
        String sql = queries.get(name);
        if (sql == null) {
            throw new DBComponentException("Consulta nombrada no encontrada: '" + name + "'. Disponibles: " + queries.keySet());
        }
        return sql;
    }

    public boolean contains(String name) {
        return name != null && queries.containsKey(name);
    }

    public Map<String, String> all() {
        return queries;
    }

    public String getSource() {
        return source;
    }
}
