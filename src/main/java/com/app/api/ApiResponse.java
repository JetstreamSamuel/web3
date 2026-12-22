package com.app.api;

import jakarta.json.Json;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

final class ApiResponse {
    private ApiResponse() {}

    static void json(HttpServletResponse response, int status, String body) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json; charset=UTF-8");
        response.getWriter().write(body);
    }

    static void error(HttpServletResponse response, int status, String message) throws IOException {
        json(response, status, Json.createObjectBuilder().add("error", message).build().toString());
    }
}