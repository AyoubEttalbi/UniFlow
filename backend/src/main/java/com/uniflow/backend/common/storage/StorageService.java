package com.uniflow.backend.common.storage;

public interface StorageService {

    StoredFile store(String namespace, byte[] content);

    byte[] load(String storageKey);

    void delete(String storageKey);
}
