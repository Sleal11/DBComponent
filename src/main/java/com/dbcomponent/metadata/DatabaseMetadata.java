package com.dbcomponent.metadata;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Metadatos generales de la base de datos.
 */
public final class DatabaseMetadata {

    private final String productName;
    private final String productVersion;
    private final String driverName;
    private final String driverVersion;
    private final String url;
    private final String userName;
    private final List<TableMetadata> tables;

    public DatabaseMetadata(String productName, String productVersion, String driverName,
                            String driverVersion, String url, String userName,
                            List<TableMetadata> tables) {
        this.productName = productName;
        this.productVersion = productVersion;
        this.driverName = driverName;
        this.driverVersion = driverVersion;
        this.url = url;
        this.userName = userName;
        this.tables = tables == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(tables));
    }

    public String getProductName() { return productName; }
    public String getProductVersion() { return productVersion; }
    public String getDriverName() { return driverName; }
    public String getDriverVersion() { return driverVersion; }
    public String getUrl() { return url; }
    public String getUserName() { return userName; }
    public List<TableMetadata> getTables() { return tables; }
}
