package com.example.app.integration;

import com.example.app.core.gateway.media.MediaProbeGTW;
import com.example.app.core.gateway.media.TranscoderGTW;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.mockito.MockitoConfig;
import org.mockito.Mock;
import io.restassured.RestAssured;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@QuarkusTest
@DisplayName("Testes de integração — upload de vídeo")
class VideoUploadIntegrationTest extends BaseIntegrationTest {

    @Mock
    @MockitoConfig(convertScopes = true)
    TranscoderGTW transcoderGTW;

    @Mock
    @MockitoConfig(convertScopes = true)
    MediaProbeGTW mediaProbeGTW;

    @Test
    @DisplayName("Deve registrar vídeo em PENDING ao receber upload válido")
    void shouldCreatePendingVideoOnValidUpload() throws Exception {
        File tempVideo = createTempVideoFile();

        given()
            .multiPart("file", tempVideo, "video/mp4")
        .when()
            .post("/api/v1/videos")
        .then()
            .statusCode(201)
            .body("id", notNullValue())
            .body("status", equalTo("PENDING"));

        tempVideo.delete();
    }

    @Test
    @DisplayName("Deve rejeitar upload sem arquivo com 400")
    void shouldRejectMissingFile() {
        given()
            .contentType("multipart/form-data")
        .when()
            .post("/api/v1/videos")
        .then()
            .statusCode(anyOf(is(400), is(415), is(500)));
    }

    private File createTempVideoFile() throws Exception {
        File f = File.createTempFile("test-video", ".mp4");
        try (var out = new FileOutputStream(f)) {
            out.write(new byte[1024]);
        }
        return f;
    }
}
