package com.minimal.streaming.infra.config.storage;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;
import io.smallrye.config.WithName;

import java.util.Optional;

@ConfigMapping(prefix = "app.streaming.storage")
public interface StorageConfig {

    @WithDefault("drive")
    String kind();

    @WithName("working-dir")
    @WithDefault("/tmp/streaming-workdir")
    String workingDir();

    DriveSubConfig drive();

    interface DriveSubConfig {

        DriveAuthSubConfig auth();

        @WithName("root-folder-id")
        Optional<String> rootFolderId();

        @WithName("root-folder-name")
        @WithDefault("minimal-streaming")
        String rootFolderName();

        @WithName("upload-chunk-size")
        @WithDefault("10485760")
        int uploadChunkSize();

        @WithName("connect-timeout-ms")
        @WithDefault("10000")
        int connectTimeoutMs();

        @WithName("read-timeout-ms")
        @WithDefault("600000")
        int readTimeoutMs();

        @WithName("manifest-cache-ttl-seconds")
        @WithDefault("60")
        int manifestCacheTtlSeconds();

        @WithName("strict-exists")
        @WithDefault("false")
        boolean strictExists();
    }

    interface DriveAuthSubConfig {

        @WithName("credentials-path")
        String credentialsPath();

        @WithName("tokens-dir")
        @WithDefault("/run/secrets/drive-tokens")
        String tokensDir();
    }
}
