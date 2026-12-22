package com.app.ws;

import jakarta.inject.Inject;
import jakarta.servlet.annotation.WebListener;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;

@WebListener
public class SessionCleanup implements HttpSessionListener {
    @Inject private HistorySockets sockets;

    @Override
    public void sessionDestroyed(HttpSessionEvent event) {
        sockets.endSession(event.getSession().getId());
    }
}