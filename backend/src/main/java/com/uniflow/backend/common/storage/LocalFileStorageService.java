package com.uniflow.backend.common.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class LocalFileStorageService implements StorageService {

    private static final String NAMESPACE_PATTERN = "[a-zA-Z0-9/_-]+";

    private final Path root;

    public LocalFileStorageService(@Value("${app.storage.location:./uploads}") String location) {
        this.root = Path.of(location).toAbsolutePath().normalize();
    }

    @Override
    public StoredFile store(String namespace, byte[] content) {
        if (namespace == null || !namespace.matches(NAMESPACE_PATTERN) || namespace.contains("..")) {
            throw new IllegalArgumentException("Invalid storage namespace");
        }
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException("Stored content must not be empty");
        }

        String storageKey = namespace + "/" + UUID.randomUUID();
        Path target = resolve(storageKey);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, content, StandardOpenOption.CREATE_NEW);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not store file", exception);
        }
        return new StoredFile(storageKey, sha256(content), content.length);
    }

    @Override
    public byte[] load(String storageKey) {
        try {
            return Files.readAllBytes(resolve(storageKey));
        } catch (IOException exception) {
            throw new IllegalStateException("Could not load file", exception);
        }
    }

    @Override
    public void delete(String storageKey) {
        try {
            Files.deleteIfExists(resolve(storageKey));
        } catch (IOException exception) {
            throw new IllegalStateException("Could not delete file", exception);
        }
    }

    private Path resolve(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new IllegalArgumentException("Storage key is required");
        }
        Path resolved = root.resolve(storageKey).normalize();
        if (!resolved.startsWith(root)) {
            throw new IllegalArgumentException("Storage key escapes the storage root");
        }
        return resolved;
    }

    private String sha256(byte[] content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(content));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
