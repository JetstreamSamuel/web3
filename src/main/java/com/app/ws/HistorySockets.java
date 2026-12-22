package com.app.ws;

import com.app.service.HistoryChanged;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.TransactionPhase;
import jakarta.servlet.http.HttpSession;
import jakarta.websocket.CloseReason;
import jakarta.websocket.Session;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@ApplicationScoped
public class HistorySockets {
    private final ConcurrentMap<Session, Client> clients = new ConcurrentHashMap<>();

    public boolean register(Session socket, HttpSession session) {
        var identity = HistorySocket.identity(session);
        if (identity == null) return false;
        String sessionId = session.getId();
        socket.getAsyncRemote().setSendTimeout(3000);
        clients.put(socket, new Client(identity.id(), sessionId, session));
        if (HistorySocket.identity(session) == null) {
            remove(socket);
            return false;
        }
        return true;
    }

    public void remove(Session socket) {
        clients.remove(socket);
    }

    public void endSession(String id) {
        clients.forEach((socket, client) -> {
            if (id.equals(client.sessionId()) && clients.remove(socket, client)) close(socket);
        });
    }

    public void notifyAfterCommit(@Observes(during = TransactionPhase.AFTER_SUCCESS) HistoryChanged event) {
        clients.forEach((socket, client) -> {
            if (client.owner() != event.accountId()) return;
            var identity = HistorySocket.identity(client.httpSession());
            if (!socket.isOpen() || identity == null || identity.id() != client.owner()) {
                remove(socket);
                close(socket);
                return;
            }
            try {
                socket.getAsyncRemote().sendText("{\"type\":\"history-changed\"}", result -> {
                    if (!result.isOK()) {
                        remove(socket);
                        close(socket);
                    }
                });
            } catch (IllegalStateException e) {
                remove(socket);
                close(socket);
            }
        });
    }

    static void close(Session socket) {
        try {
            if (socket.isOpen()) socket.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "Session closed"));
        } catch (IOException | IllegalStateException ignored) {}
    }

    private record Client(long owner, String sessionId, HttpSession httpSession) {}
}