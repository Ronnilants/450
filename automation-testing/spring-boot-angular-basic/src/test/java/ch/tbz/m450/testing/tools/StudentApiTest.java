package ch.tbz.m450.testing.tools;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

/**
 * Übung 1: Automatisierter Test der REST-Schnittstelle mit REST Assured.
 * Spring Boot startet das Backend auf einem freien Port, danach werden echte HTTP-Requests geschickt.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StudentApiTest {

    @LocalServerPort
    private int port;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
    }

    @Test
    void getStudentsReturnsStartData() {
        given()
        .when()
            .get("/students")
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body("name", hasItems("Jonas", "Patrick", "Yves", "Peter", "Ann"))
            .body("email", hasItem("jonas@tbz.ch"));
    }

    @Test
    void addStudentAndFindItInList() {
        given()
            .contentType(ContentType.JSON)
            .body("{\"name\": \"Testuser\", \"email\": \"testuser@tbz.ch\"}")
        .when()
            .post("/students")
        .then()
            .statusCode(200);

        given()
        .when()
            .get("/students")
        .then()
            .statusCode(200)
            .body("name", hasItem("Testuser"))
            .body("find { it.name == 'Testuser' }.email", equalTo("testuser@tbz.ch"));
    }

    @Test
    void unknownUrlReturns404() {
        given()
        .when()
            .get("/gibtsnicht")
        .then()
            .statusCode(404);
    }
}
