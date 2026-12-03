package com.dbcomponent.metadata;

/**
 * Metadatos de una columna.
 */
public final class ColumnMetadata {

    private final String name;
    private final int sqlType;
    private final String typeName;
    private final Integer size;
    private final boolean nullable;
    private final boolean autoIncrement;
    private final String defaultValue;
    private final int ordinalPosition;

    public ColumnMetadata(String name, int sqlType, String typeName, Integer size,
                          boolean nullable, boolean autoIncrement, String defaultValue,
                          int ordinalPosition) {
        this.name = name;
        this.sqlType = sqlType;
        this.typeName = typeName;
        this.size = size;
        this.nullable = nullable;
        this.autoIncrement = autoIncrement;
        this.defaultValue = defaultValue;
        this.ordinalPosition = ordinalPosition;
    }

    public String getName() { return name; }
    public int getSqlType() { return sqlType; }
    public String getTypeName() { return typeName; }
    public Integer getSize() { return size; }
    public boolean isNullable() { return nullable; }
    public boolean isAutoIncrement() { return autoIncrement; }
    public String getDefaultValue() { return defaultValue; }
    public int getOrdinalPosition() { return ordinalPosition; }
}
