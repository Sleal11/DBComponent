package com.dbcomponent.metadata;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Metadatos de una tabla.
 */
public final class TableMetadata {

    private final String name;
    private final String schema;
    private final String catalog;
    private final List<ColumnMetadata> columns;
    private final List<String> primaryKeys;
    private final List<ForeignKeyMetadata> foreignKeys;

    public TableMetadata(String name, String schema, String catalog,
                         List<ColumnMetadata> columns, List<String> primaryKeys,
                         List<ForeignKeyMetadata> foreignKeys) {
        this.name = name;
        this.schema = schema;
        this.catalog = catalog;
        this.columns = columns == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(columns));
        this.primaryKeys = primaryKeys == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(primaryKeys));
        this.foreignKeys = foreignKeys == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(foreignKeys));
    }

    public String getName() { return name; }
    public String getSchema() { return schema; }
    public String getCatalog() { return catalog; }
    public List<ColumnMetadata> getColumns() { return columns; }
    public List<String> getPrimaryKeys() { return primaryKeys; }
    public List<ForeignKeyMetadata> getForeignKeys() { return foreignKeys; }
}
