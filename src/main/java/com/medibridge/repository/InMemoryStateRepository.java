package com.medibridge.repository;

import java.util.function.Supplier;

/**
 * In-memory implementation of StateRepository.
 */
public class InMemoryStateRepository<T> implements StateRepository<T> {
    private T current;

    public InMemoryStateRepository(Supplier<T> initialSupplier) {
        this.current = initialSupplier.get();
    }

    @Override
    public T load() {
        return current;
    }

    @Override
    public void save(T state) {
        this.current = state;
    }
}
