package com.example.app.integration;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
@DisplayName("Testes de integração do endpoint /ping")
class PingIntegrationTest extends BaseIntegrationTest {

    @Test
    @DisplayName("Deve responder pong com timestamp")
    void shouldRespondWithPong() {
        given()
            .when().get("/api/v1/ping")
            .then()
            .statusCode(200)
            .body("message", equalTo("pong"))
            .body("timestamp", notNullValue());
    }

}
