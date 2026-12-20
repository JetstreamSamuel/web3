package com.app.auth;

import jakarta.inject.Inject;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@WebFilter("/*")
public class AccessFilter implements Filter {
    @Inject private SessionAccount account;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        var req = (HttpServletRequest) request;
        var res = (HttpServletResponse) response;
        String path = req.getServletPath();
        if (path.startsWith("/jakarta.faces.resource/")) {
            chain.doFilter(req, res);
            return;
        }

        res.setHeader("Cache-Control", "no-store");
        res.setHeader("X-Content-Type-Options", "nosniff");
        String uri = req.getRequestURI().substring(req.getContextPath().length());
        boolean api = "/api".equals(path) || uri.startsWith("/api/");
        boolean login = "/login.xhtml".equals(path) && req.getPathInfo() == null;

        if (!login && !account.isLoggedIn()) {
            if (api || "websocket".equalsIgnoreCase(req.getHeader("Upgrade"))) {
                deny(res, 401, api, "Требуется вход.");
            } else {
                redirectToLogin(req, res);
            }
            return;
        }

        if ("/admin.xhtml".equals(path) && !account.isAdmin()) {
            deny(res, 403, false, "Страница доступна только администратору.");
            return;
        }

        if (!"GET".equals(req.getMethod()) && !"HEAD".equals(req.getMethod())
                && !"OPTIONS".equals(req.getMethod())) {
            String token = api ? req.getHeader("X-CSRF-Token") : req.getParameter("csrf");
            String expected = account.getCsrf();
            if (token == null || token.length() != expected.length() || !MessageDigest.isEqual(
                    token.getBytes(StandardCharsets.UTF_8), expected.getBytes(StandardCharsets.UTF_8))) {
                deny(res, 403, api, "Некорректный CSRF-токен.");
                return;
            }
        }
        chain.doFilter(req, res);
    }

    private void redirectToLogin(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String target = req.getContextPath() + "/login.xhtml";
        if ("partial/ajax".equals(req.getHeader("Faces-Request"))) {
            res.setContentType("text/xml; charset=UTF-8");
            String url = target.replace("&", "&amp;").replace("\"", "&quot;")
                    .replace("<", "&lt;").replace(">", "&gt;");
            res.getWriter().write("<partial-response><redirect url=\"" + url
                    + "\"/></partial-response>");
        } else {
            res.sendRedirect(target);
        }
    }

    private void deny(HttpServletResponse res, int status, boolean api, String message) throws IOException {
        if (api) {
            res.setStatus(status);
            res.setContentType("application/json; charset=UTF-8");
            res.getWriter().write(jakarta.json.Json.createObjectBuilder().add("error", message).build().toString());
        } else {
            res.sendError(status, message);
        }
    }
}