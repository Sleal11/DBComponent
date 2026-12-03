package com.dbcomponent.datamodel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Representación en memoria de un modelo de datos cargado desde YAML.
 * El componente lo interpreta; la aplicación puede inspeccionarlo o mostrarlo.
 */
public final class DataModel {

    private String version;
    private String database;
    private List<EntityModel> entities = new ArrayList<>();

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getDatabase() {
        return database;
    }

    public void setDatabase(String database) {
        this.database = database;
    }

    public List<EntityModel> getEntities() {
        return entities == null ? List.of() : Collections.unmodifiableList(entities);
    }

    public void setEntities(List<EntityModel> entities) {
        this.entities = entities == null ? new ArrayList<>() : new ArrayList<>(entities);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("version", version);
        map.put("database", database);
        List<Map<String, Object>> entityMaps = new ArrayList<>();
        for (EntityModel entity : getEntities()) {
            entityMaps.add(entity.toMap());
        }
        map.put("entities", entityMaps);
        return map;
    }

    public static final class EntityModel {
        private String name;
        private List<ColumnModel> columns = new ArrayList<>();

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public List<ColumnModel> getColumns() {
            return columns == null ? List.of() : Collections.unmodifiableList(columns);
        }

        public void setColumns(List<ColumnModel> columns) {
            this.columns = columns == null ? new ArrayList<>() : new ArrayList<>(columns);
        }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("name", name);
            List<Map<String, Object>> cols = new ArrayList<>();
            for (ColumnModel col : getColumns()) {
                cols.add(col.toMap());
            }
            map.put("columns", cols);
            return map;
        }
    }

    public static final class ColumnModel {
        private String name;
        private String type;
        private Boolean primaryKey;
        private Boolean autoIncrement;
        private Boolean nullable;
        private Integer length;
        private String references;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public Boolean getPrimaryKey() { return primaryKey; }
        public void setPrimaryKey(Boolean primaryKey) { this.primaryKey = primaryKey; }
        public Boolean getAutoIncrement() { return autoIncrement; }
        public void setAutoIncrement(Boolean autoIncrement) { this.autoIncrement = autoIncrement; }
        public Boolean getNullable() { return nullable; }
        public void setNullable(Boolean nullable) { this.nullable = nullable; }
        public Integer getLength() { return length; }
        public void setLength(Integer length) { this.length = length; }
        public String getReferences() { return references; }
        public void setReferences(String references) { this.references = references; }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("name", name);
            map.put("type", type);
            if (primaryKey != null) map.put("primaryKey", primaryKey);
            if (autoIncrement != null) map.put("autoIncrement", autoIncrement);
            if (nullable != null) map.put("nullable", nullable);
            if (length != null) map.put("length", length);
            if (references != null) map.put("references", references);
            return map;
        }
    }
}
