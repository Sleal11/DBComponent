package com.dbcomponent.core;

import java.util.List;

/** Catálogo de contextos disponibles. La UI sólo conoce esta interfaz. */
public interface DataContextProvider extends AutoCloseable {

    List<String> names();

    String activeName();

    DataContext get(String name);

    @Override
    void close();
}
