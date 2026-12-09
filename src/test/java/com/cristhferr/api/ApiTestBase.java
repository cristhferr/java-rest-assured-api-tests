package com.cristhferr.api;

import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeAll;

import java.util.Map;

import static io.restassured.RestAssured.given;

abstract class ApiTestBase {
    protected static RequestSpecification api;

    @BeforeAll
    static void authenticate() {
        String baseUrl = ApiTestConfig.baseUrl();
        Map<String, String> credentials = Map.of(
                "email", ApiTestConfig.requiredEnvironmentVariable("API_EMAIL"),
                "password", ApiTestConfig.requiredEnvironmentVariable("API_PASSWORD")
        );

        Response response = given()
                .baseUri(baseUrl)
                .accept(ContentType.JSON)
                .contentType(ContentType.JSON)
                .body(credentials)
                .when()
                .post("/auth/login");

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException(
                    "API login failed with HTTP " + response.statusCode()
            );
        }

        String token = firstNonBlank(
                response.jsonPath().getString("token"),
                response.jsonPath().getString("access_token"),
                response.jsonPath().getString("accessToken"),
                response.jsonPath().getString("data.token"),
                response.jsonPath().getString("data.access_token"),
                response.jsonPath().getString("data.accessToken")
        );

        if (token == null) {
            throw new IllegalStateException(
                    "API login succeeded but did not return an access token."
            );
        }

        api = new RequestSpecBuilder()
                .setBaseUri(baseUrl)
                .setAccept(ContentType.JSON)
                .setContentType(ContentType.JSON)
                .addHeader("Authorization", "Bearer " + token)
                .build();
    }

    private static String firstNonBlank(String... candidates) {
        for (String candidate : candidates) {
            if (candidate != null && !candidate.isBlank()) {
                return candidate;
            }
        }
        return null;
    }
}
