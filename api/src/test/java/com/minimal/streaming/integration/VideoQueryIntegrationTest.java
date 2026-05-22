package com.minimal.streaming.integration;

import com.minimal.streaming.core.domain.entity.VideoEntity;
import com.minimal.streaming.core.domain.enums.EnumVideoStatus;
import com.minimal.streaming.core.gateway.media.MediaProbeGTW;
import com.minimal.streaming.core.gateway.media.TranscoderGTW;
import com.minimal.streaming.core.repository.VideoRepository;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.mockito.MockitoConfig;
import jakarta.inject.Inject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
@DisplayName("Testes de integração — consulta de vídeos")
class VideoQueryIntegrationTest extends BaseIntegrationTest {

    @Mock
    @MockitoConfig(convertScopes = true)
    TranscoderGTW transcoderGTW;

    @Mock
    @MockitoConfig(convertScopes = true)
    MediaProbeGTW mediaProbeGTW;

    @Inject
    VideoRepository videoRepository;

    @Test
    @DisplayName("Deve retornar 404 para vídeo inexistente")
    void shouldReturn404ForUnknownVideo() {
        given()
                .when()
                .get("/api/v1/videos/" + UUID.randomUUID())
                .then()
                .statusCode(404);
    }

    @Test
    @DisplayName("Deve listar vídeos com seus status")
    void shouldListVideosWithStatuses() {
        var pending = new VideoEntity();
        pending.setTitle("pending.mp4");
        pending.setStatus(EnumVideoStatus.PENDING);
        pending.setSourceObjectKey("videos/" + UUID.randomUUID() + "/source/pending.mp4");
        videoRepository.save(pending);

        var failed = new VideoEntity();
        failed.setTitle("failed.mp4");
        failed.setStatus(EnumVideoStatus.FAILED);
        failed.setSourceObjectKey("videos/" + UUID.randomUUID() + "/source/failed.mp4");
        failed.setErrorMessage("Falha na transcodificação: codec inválido");
        videoRepository.save(failed);

        given()
                .when()
                .get("/api/v1/videos")
                .then()
                .statusCode(200)
                .body("$", not(empty()));

        videoRepository.deleteAll();
    }

    @Test
    @DisplayName("Vídeo com FAILED deve expor errorMessage")
    void shouldExposeErrorMessageOnFailedVideo() {
        var failed = new VideoEntity();
        failed.setTitle("broken.mp4");
        failed.setStatus(EnumVideoStatus.FAILED);
        failed.setSourceObjectKey("videos/" + UUID.randomUUID() + "/source/broken.mp4");
        failed.setErrorMessage("Arquivo corrompido ou formato não suportado");
        videoRepository.save(failed);

        given()
                .when()
                .get("/api/v1/videos/" + failed.getId())
                .then()
                .statusCode(200)
                .body("status", equalTo("FAILED"))
                .body("errorMessage", not(emptyOrNullString()));

        videoRepository.deleteAll();
    }
}
