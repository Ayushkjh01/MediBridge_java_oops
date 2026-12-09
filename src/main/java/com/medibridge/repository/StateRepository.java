package com.medibridge.repository;

/**
 * Generic Repository abstraction for persistence.
 */
public interface StateRepository<T> {
    T load();
    void save(T state);
}
