package com.app.ws;

import com.app.auth.Accounts;
import com.app.auth.SessionAccount;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpSession;
import jakarta.websocket.EndpointConfig;
import jakarta.websocket.HandshakeResponse;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.HandshakeRequest;
import jakarta.websocket.server.ServerEndpoint;
import jakarta.websocket.server.ServerEndpointConfig;

import java.net.URI;
import java.util.List;
import java.util.Map;

@ServerEndpoint(value = "/ws/history", configurator = HistorySocket.Handshake.class)
public class HistorySocket {
    private static final String HTTP_SESSION = HistorySocket.class.getName() + ".httpSession";

    @Inject private HistorySockets sockets;

    @OnOpen
    public void open(Session socket, EndpointConfig config) {
        if (!(config.getUserProperties().get(HTTP_SESSION) instanceof HttpSession session)
                || !sockets.register(socket, session)) {
            HistorySockets.close(socket);
        }
    }

    @OnClose
    public void close(Session socket) {
        sockets.remove(socket);
    }

    @OnError
    public void error(Session socket, Throwable error) {
        if (socket != null) {
            sockets.remove(socket);
            HistorySockets.close(socket);
        }
    }

    static Accounts.Identity identity(HttpSession session) {
        try {
            Object value = session.getAttribute(SessionAccount.IDENTITY_ATTRIBUTE);
            return value instanceof Accounts.Identity identity ? identity : null;
        } catch (IllegalStateException expired) {
            return null;
        }
    }

    public static class Handshake extends ServerEndpointConfig.Configurator {
        @Override
        public void modifyHandshake(ServerEndpointConfig config, HandshakeRequest request,
                                    HandshakeResponse response) {
            if (request.getHttpSession() instanceof HttpSession session
                    && identity(session) != null && sameOrigin(request)) {
                config.getUserProperties().put(HTTP_SESSION, session);
            }
        }

        private boolean sameOrigin(HandshakeRequest request) {
            String origin = first(request.getHeaders(), "Origin");
            String host = first(request.getHeaders(), "Host");
            if (origin == null || host == null) return false;
            try {
                URI uri = URI.create(origin);
                boolean validScheme = "http".equals(uri.getScheme()) || "https".equals(uri.getScheme());
                return validScheme && uri.getUserInfo() == null && uri.getHost() != null
                        && uri.getRawAuthority().equalsIgnoreCase(host)
                        && uri.getRawPath().isEmpty() && uri.getRawQuery() == null && uri.getFragment() == null;
            } catch (IllegalArgumentException e) {
                return false;
            }
        }

        private String first(Map<String, List<String>> headers, String name) {
            for (var entry : headers.entrySet()) {
                if (name.equalsIgnoreCase(entry.getKey()) && entry.getValue().size() == 1) {
                    return entry.getValue().getFirst();
                }
            }
            return null;
        }
    }
}