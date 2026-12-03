package com.dbcomponent.datamodel;

import com.dbcomponent.core.DBComponentException;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Carga e interpreta un modelo de datos desde un archivo YAML.
 */
public final class DataModelLoader {

    private DataModelLoader() {
    }

    public static DataModel fromResource(String resourceName) {
        if (resourceName == null || resourceName.isBlank()) {
            throw new DBComponentException("El nombre del recurso YAML es obligatorio");
        }
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        try (InputStream in = loader.getResourceAsStream(resourceName)) {
            if (in == null) {
                throw new DBComponentException("No se encontró el archivo YAML en el classpath: " + resourceName);
            }
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return fromReader(reader, "classpath:" + resourceName);
            }
        } catch (IOException e) {
            throw new DBComponentException("No se pudo leer el modelo YAML: " + resourceName, e);
        }
    }

    public static DataModel fromPath(Path path) {
        if (path == null) {
            throw new DBComponentException("La ruta del archivo YAML es obligatoria");
        }
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return fromReader(reader, path.toString());
        } catch (IOException e) {
            throw new DBComponentException("No se pudo leer el modelo YAML: " + path, e);
        }
    }

    public static DataModel fromReader(Reader reader, String source) {
        try {
            LoaderOptions options = new LoaderOptions();
            Constructor constructor = new Constructor(DataModel.class, options);
            Yaml yaml = new Yaml(constructor);
            DataModel model = yaml.load(reader);
            if (model == null) {
                throw new DBComponentException("El archivo YAML está vacío: " + source);
            }
            if (model.getEntities() == null) {
                model.setEntities(java.util.List.of());
            }
            return model;
        } catch (DBComponentException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new DBComponentException("El archivo YAML tiene un formato inválido: " + source, e);
        }
    }
}
