package com.app.api;

import com.app.auth.SessionAccount;
import jakarta.inject.Inject;
import jakarta.json.Json;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/api/*")
public class ControllerServlet extends HttpServlet {
    @Inject private SessionAccount account;

    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!account.isLoggedIn()) {
            ApiResponse.error(response, 401, "Требуется вход.");
            return;
        }
        String path = request.getPathInfo();
        if (path == null) path = "";
        switch (path) {
            case "/check" -> forward("AreaCheckServlet", "POST", request, response);
            case "/history.csv" -> forward("HistoryExportServlet", "GET", request, response);
            case "/session" -> {
                if (methodIs("GET", request, response)) {
                    ApiResponse.json(response, 200, Json.createObjectBuilder()
                            .add("csrfToken", account.getCsrf()).build().toString());
                }
            }
            default -> ApiResponse.error(response, 404, "Маршрут API не найден.");
        }
    }

    private void forward(String name, String method, HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (methodIs(method, request, response)) {
            getServletContext().getNamedDispatcher(name).forward(request, response);
        }
    }

    private boolean methodIs(String method, HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        if (method.equals(request.getMethod())) return true;
        response.setHeader("Allow", method);
        ApiResponse.error(response, 405, "Допустимый метод: " + method + ".");
        return false;
    }
}