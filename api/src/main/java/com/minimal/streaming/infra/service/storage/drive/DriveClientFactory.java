package com.minimal.streaming.infra.service.storage.drive;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.HttpRequestInitializer;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;
import com.minimal.streaming.infra.config.storage.StorageConfig;
import io.quarkus.arc.lookup.LookupIfProperty;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.security.GeneralSecurityException;
import java.util.List;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor
@LookupIfProperty(name = "app.streaming.storage.kind", stringValue = "drive")
public class DriveClientFactory {

    private static final GsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();
    private static final List<String> SCOPES = List.of(DriveScopes.DRIVE_FILE);

    private final StorageConfig storageConfig;

    private Drive driveClient;

    @PostConstruct
    void init() {
        driveClient = buildDrive();
        log.info("DriveClientFactory inicializado com sucesso");
    }

    public Drive getDrive() {
        return driveClient;
    }

    private Drive buildDrive() {
        StorageConfig.DriveAuthSubConfig authConfig = storageConfig.drive().auth();
        String credentialsPath = authConfig.credentialsPath();
        if (credentialsPath == null || credentialsPath.isEmpty()) {
            return null;
        }

        try {
            NetHttpTransport transport = GoogleNetHttpTransport.newTrustedTransport();

            GoogleClientSecrets clientSecrets = GoogleClientSecrets.load(
                    JSON_FACTORY,
                    new InputStreamReader(new FileInputStream(authConfig.credentialsPath())));

            GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                    transport, JSON_FACTORY, clientSecrets, SCOPES)
                    .setDataStoreFactory(new FileDataStoreFactory(new File(authConfig.tokensDir())))
                    .setAccessType("offline")
                    .build();

            LocalServerReceiver receiver = new LocalServerReceiver.Builder().setPort(8888).build();
            Credential credential = new AuthorizationCodeInstalledApp(flow, receiver).authorize("user");

            int connectMs = storageConfig.drive().connectTimeoutMs();
            int readMs = storageConfig.drive().readTimeoutMs();
            HttpRequestInitializer requestInitializer = request -> {
                credential.initialize(request);
                request.setConnectTimeout(connectMs);
                request.setReadTimeout(readMs);
            };

            return new Drive.Builder(transport, JSON_FACTORY, requestInitializer)
                    .setApplicationName("minimal-streaming")
                    .build();

        } catch (GeneralSecurityException | IOException e) {
            throw new RuntimeException("Falha ao inicializar cliente Google Drive: " + e.getMessage());
        }
    }
}
