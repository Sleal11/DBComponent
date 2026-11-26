package com.dbcomponent.core;

import java.util.List;
import java.util.Optional;

/** Contrato CRUD genérico: independiente de la entidad, la tabla y el motor. */
public interface Repository<T, K> {

    T insert(T entity);

    List<T> findAll();

    Optional<T> findById(K id);

    boolean update(T entity);

    boolean delete(K id);

    long count();
}
