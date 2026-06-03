package com.minimal.streaming.core.gateway.storage;

import java.io.InputStream;
import java.nio.file.Path;

public interface StorageGTW {

    void put(String key, InputStream data, long size, String contentType);

    InputStream get(String key);

    InputStream openRange(String key, long start, long end);

    boolean exists(String key);

    long size(String key);

    /** Materializes the object as a local temp file and returns its path. Caller is responsible for deletion. */
    Path materializeLocal(String key);

    /** Recursively uploads all files under localRoot using keyPrefix + relative path as the key. */
    void putDirectory(String keyPrefix, Path localRoot);
}
