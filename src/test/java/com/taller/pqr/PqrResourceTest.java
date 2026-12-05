package com.taller.pqr;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;

/** Pruebas de la API levantando Quarkus. */
//@Disabled
@QuarkusTest
class PqrResourceTest {

    @Test
    void consultaPqrValida() {
        given()
                .when().get("/pqr/PQR-2026")
                .then()
                .statusCode(200)
                .body("id", equalTo("PQR-2026"))
                .body("mensaje", containsString("PQR-2026"));
    }

    @Test
    void rechazaIdInvalido() {
        given()
                .when().get("/pqr/<script>")
                .then()
                .statusCode(400);
    }

    @Test
    void healthDisponible() {
        given()
                .when().get("/q/health/ready")
                .then()
                .statusCode(200);
    }

    @Test
    void publicaMetricasDeLatenciaParaPrometheus() {
        // Genera al menos una petición para que exista la métrica HTTP.
        given().when().get("/pqr/PQR-1").then().statusCode(200);

        // /q/metrics debe publicar el histograma (buckets) con la ruta como plantilla, no con cada id.
        given()
                .when().get("/q/metrics")
                .then()
                .statusCode(200)
                .body(containsString("http_server_requests_seconds_bucket"))
                .body(containsString("uri=\"/pqr/{id}\""));
    }
}
