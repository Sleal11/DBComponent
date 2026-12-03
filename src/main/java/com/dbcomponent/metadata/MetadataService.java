package com.dbcomponent.metadata;

import com.dbcomponent.core.DBComponentException;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Consulta metadatos de la base de datos usando JDBC DatabaseMetaData.
 */
public final class MetadataService {

    private MetadataService() {
    }

    public static DatabaseMetadata read(Connection connection) {
        if (connection == null) {
            throw new DBComponentException("No hay conexión activa para leer metadatos");
        }
        try {
            DatabaseMetaData meta = connection.getMetaData();
            String catalog = connection.getCatalog();
            String schema = null;
            try {
                schema = connection.getSchema();
            } catch (SQLException ignored) {
                // Algunos drivers no lo soportan.
            }

            List<TableMetadata> tables = readTables(meta, catalog, schema);
            return new DatabaseMetadata(
                meta.getDatabaseProductName(),
                meta.getDatabaseProductVersion(),
                meta.getDriverName(),
                meta.getDriverVersion(),
                safe(meta::getURL),
                safe(meta::getUserName),
                tables
            );
        } catch (SQLException e) {
            throw new DBComponentException("No se pudieron leer los metadatos de la base de datos", e);
        }
    }

    private static List<TableMetadata> readTables(DatabaseMetaData meta, String catalog, String schema) throws SQLException {
        List<TableMetadata> tables = new ArrayList<>();
        try (ResultSet rs = meta.getTables(catalog, schema, "%", new String[]{"TABLE", "VIEW"})) {
            while (rs.next()) {
                String tableName = rs.getString("TABLE_NAME");
                String tableSchema = rs.getString("TABLE_SCHEM");
                String tableCatalog = rs.getString("TABLE_CAT");
                if (tableName == null || tableName.startsWith("sqlite_")) {
                    continue;
                }
                List<String> primaryKeys = readPrimaryKeys(meta, tableCatalog, tableSchema, tableName);
                List<ForeignKeyMetadata> foreignKeys = readForeignKeys(meta, tableCatalog, tableSchema, tableName);
                List<ColumnMetadata> columns = readColumns(meta, tableCatalog, tableSchema, tableName, primaryKeys);
                tables.add(new TableMetadata(tableName, tableSchema, tableCatalog, columns, primaryKeys, foreignKeys));
            }
        }
        return tables;
    }

    private static List<ColumnMetadata> readColumns(DatabaseMetaData meta, String catalog, String schema,
                                                    String table, List<String> primaryKeys) throws SQLException {
        Set<String> pkSet = new LinkedHashSet<>();
        for (String pk : primaryKeys) {
            if (pk != null) pkSet.add(pk.toLowerCase());
        }
        List<ColumnMetadata> columns = new ArrayList<>();
        try (ResultSet rs = meta.getColumns(catalog, schema, table, "%")) {
            while (rs.next()) {
                String name = rs.getString("COLUMN_NAME");
                int sqlType = rs.getInt("DATA_TYPE");
                String typeName = rs.getString("TYPE_NAME");
                int size = rs.getInt("COLUMN_SIZE");
                Integer sizeValue = rs.wasNull() ? null : size;
                boolean nullable = rs.getInt("NULLABLE") != DatabaseMetaData.columnNoNulls;
                String auto = rs.getString("IS_AUTOINCREMENT");
                boolean autoIncrement = "YES".equalsIgnoreCase(auto);
                String defaultValue = rs.getString("COLUMN_DEF");
                int ordinal = rs.getInt("ORDINAL_POSITION");
                // SQLite PK integer sometimes reported oddly; keep PK info separate but flag is useful.
                if (name != null && pkSet.contains(name.toLowerCase())) {
                    nullable = false;
                }
                columns.add(new ColumnMetadata(name, sqlType, typeName, sizeValue, nullable, autoIncrement, defaultValue, ordinal));
            }
        }
        return columns;
    }

    private static List<String> readPrimaryKeys(DatabaseMetaData meta, String catalog, String schema, String table) throws SQLException {
        List<String> keys = new ArrayList<>();
        try (ResultSet rs = meta.getPrimaryKeys(catalog, schema, table)) {
            while (rs.next()) {
                String name = rs.getString("COLUMN_NAME");
                if (name != null) keys.add(name);
            }
        }
        return keys;
    }

    private static List<ForeignKeyMetadata> readForeignKeys(DatabaseMetaData meta, String catalog, String schema, String table) throws SQLException {
        List<ForeignKeyMetadata> keys = new ArrayList<>();
        try (ResultSet rs = meta.getImportedKeys(catalog, schema, table)) {
            while (rs.next()) {
                keys.add(new ForeignKeyMetadata(
                    rs.getString("FK_NAME"),
                    rs.getString("FKCOLUMN_NAME"),
                    rs.getString("PKTABLE_NAME"),
                    rs.getString("PKCOLUMN_NAME")
                ));
            }
        }
        return keys;
    }

    private interface SqlSupplier<T> {
        T get() throws SQLException;
    }

    private static String safe(SqlSupplier<String> supplier) {
        try {
            return supplier.get();
        } catch (SQLException e) {
            return null;
        }
    }
}
