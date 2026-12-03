package com.dbcomponent.metadata;

/**
 * Metadatos de una clave foránea.
 */
public final class ForeignKeyMetadata {

    private final String name;
    private final String columnName;
    private final String referencedTable;
    private final String referencedColumn;

    public ForeignKeyMetadata(String name, String columnName, String referencedTable, String referencedColumn) {
        this.name = name;
        this.columnName = columnName;
        this.referencedTable = referencedTable;
        this.referencedColumn = referencedColumn;
    }

    public String getName() { return name; }
    public String getColumnName() { return columnName; }
    public String getReferencedTable() { return referencedTable; }
    public String getReferencedColumn() { return referencedColumn; }
}
