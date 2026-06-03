package com.minimal.streaming.infra.service.storage.drive;

import com.google.api.services.drive.Drive;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.FileList;
import com.minimal.streaming.infra.config.storage.StorageConfig;
import io.quarkus.arc.lookup.LookupIfProperty;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor
@LookupIfProperty(name = "app.streaming.storage.kind", stringValue = "drive")
public class DriveFolderResolver {

    private static final String FOLDER_MIME = "application/vnd.google-apps.folder";

    private final DriveClientFactory clientFactory;
    private final StorageConfig storageConfig;

    private final ConcurrentHashMap<String, String> folderCache = new ConcurrentHashMap<>();
    private String rootFolderId;

    @PostConstruct
    void init() {
        rootFolderId = resolveOrCreateRoot();
        log.info("Drive client initialized for root folder {}", rootFolderId);
    }

    public String getRootFolderId() {
        return rootFolderId;
    }

    public String ensureFolder(String parentId, String name) {
        String cacheKey = parentId + "/" + name;
        return folderCache.computeIfAbsent(cacheKey, k -> findOrCreate(parentId, name));
    }

    public String resolveParentFolderForKey(String key) {
        String[] parts = key.split("/");
        String currentParent = rootFolderId;
        for (int i = 0; i < parts.length - 1; i++) {
            if (!parts[i].isBlank()) {
                currentParent = ensureFolder(currentParent, parts[i]);
            }
        }
        return currentParent;
    }

    private String resolveOrCreateRoot() {
        StorageConfig.DriveSubConfig driveConfig = storageConfig.drive();
        String configuredId = driveConfig.rootFolderId()
                .filter(s -> !s.isBlank())
                .orElse(null);
        if (configuredId != null) {
            return configuredId;
        }
        return findOrCreate("root", driveConfig.rootFolderName());
    }

    private String findOrCreate(String parentId, String name) {
        Drive drive = clientFactory.getDrive();
        try {
            String query = String.format(
                    "'%s' in parents and name = '%s' and mimeType = '%s' and trashed = false",
                    parentId, name, FOLDER_MIME);
            FileList result = drive.files().list()
                    .setQ(query)
                    .setFields("files(id)")
                    .execute();

            if (!result.getFiles().isEmpty()) {
                return result.getFiles().get(0).getId();
            }

            File metadata = new File()
                    .setName(name)
                    .setMimeType(FOLDER_MIME)
                    .setParents(List.of(parentId));

            File created = drive.files().create(metadata)
                    .setFields("id")
                    .execute();

            log.debug("Pasta criada no Drive: {} (parent={})", name, parentId);
            return created.getId();

        } catch (IOException e) {
            throw new RuntimeException("Erro ao resolver pasta no Drive '" + name + "': " + e.getMessage());
        }
    }
}
