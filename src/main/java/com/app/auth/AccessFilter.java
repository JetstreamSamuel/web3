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
    @Inject SessionAccount account;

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
        boolean login = "/login.xhtml".equals(path) && req.getPathInfo() == null;
        if (!login && !account.isLoggedIn()) {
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
            return;
        }

        if ("POST".equals(req.getMethod())) {
            String token = req.getParameter("csrf");
            String expected = account.getCsrf();
            if (token == null || token.length() != expected.length() || !MessageDigest.isEqual(
                    token.getBytes(StandardCharsets.UTF_8), expected.getBytes(StandardCharsets.UTF_8))) {
                res.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
        }
        chain.doFilter(req, res);
    }
}