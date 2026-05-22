package com.minimal.streaming.core.gateway.storage;

import java.io.InputStream;

public interface StorageGTW {

    void put(String key, InputStream data, long size, String contentType);

    InputStream get(String key);

    InputStream openRange(String key, long start, long end);

    boolean exists(String key);

    long size(String key);
}
