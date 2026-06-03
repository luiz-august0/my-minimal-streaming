package com.minimal.streaming.infra.health;

import com.minimal.streaming.infra.service.storage.drive.DriveClientFactory;
import com.minimal.streaming.infra.service.storage.drive.DriveFolderResolver;
import io.quarkus.arc.lookup.LookupIfProperty;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;

@Slf4j
@Readiness
@ApplicationScoped
@RequiredArgsConstructor
@LookupIfProperty(name = "app.streaming.storage.kind", stringValue = "drive")
public class DriveHealthCheck implements HealthCheck {

    private final DriveClientFactory clientFactory;
    private final DriveFolderResolver folderResolver;

    @Override
    public HealthCheckResponse call() {
        try {
            String rootFolderId = folderResolver.getRootFolderId();
            clientFactory.getDrive().files().list()
                    .setQ("'" + rootFolderId + "' in parents")
                    .setPageSize(1)
                    .setFields("files(id)")
                    .execute();
            return HealthCheckResponse.up("google-drive-storage");
        } catch (Exception e) {
            log.warn("DriveHealthCheck falhou: {}", e.getMessage());
            return HealthCheckResponse.builder()
                    .name("google-drive-storage")
                    .down()
                    .withData("error", e.getMessage())
                    .build();
        }
    }
}
