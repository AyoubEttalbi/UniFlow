package com.uniflow.backend.common.storage;

public record StoredFile(
        String storageKey,
        String checksumSha256,
        long sizeBytes
) {
}
