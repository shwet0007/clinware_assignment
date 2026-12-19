package com.clinware.stack;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;

@QuarkusTest
class StackResourceTest {

    @Test
    void pushThenReadState() {
        given().delete("/api/stack");

        given().contentType(ContentType.JSON).body("{\"value\":\"4\"}")
                .post("/api/stack/push").then().statusCode(200);
        given().contentType(ContentType.JSON).body("{\"value\":\"9\"}")
                .post("/api/stack/push").then().statusCode(200);

        given().get("/api/stack").then()
                .statusCode(200)
                .body("size", is(2));
    }
}
