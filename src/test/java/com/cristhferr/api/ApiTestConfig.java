package com.cristhferr.api;

final class ApiTestConfig {
    private static final String DEFAULT_BASE_URL =
            "https://northwind-test-platform.vercel.app/api/v1";

    private ApiTestConfig() {
    }

    static String baseUrl() {
        String configuredUrl = System.getenv("API_BASE_URL");
        String baseUrl = configuredUrl == null || configuredUrl.isBlank()
                ? DEFAULT_BASE_URL
                : configuredUrl.trim();

        return baseUrl.replaceAll("/+$", "");
    }

    static String requiredEnvironmentVariable(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Missing required environment variable: " + name
            );
        }
        return value;
    }
}
