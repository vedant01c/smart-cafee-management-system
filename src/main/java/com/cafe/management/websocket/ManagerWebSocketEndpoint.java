package com.cafe.management.websocket;

import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@ServerEndpoint("/ws-cafe/{tenantSlug}")
public class ManagerWebSocketEndpoint {

    private static final Map<String, Set<Session>> SESSIONS = new ConcurrentHashMap<>();

    @OnOpen
    public void onOpen(Session session, @PathParam("tenantSlug") String tenantSlug) {
        SESSIONS.computeIfAbsent(tenantSlug, k -> new CopyOnWriteArraySet<>()).add(session);
    }

    @OnClose
    public void onClose(Session session, @PathParam("tenantSlug") String tenantSlug) {
        Set<Session> set = SESSIONS.get(tenantSlug);
        if (set != null) {
            set.remove(session);
        }
    }

    @OnError
    public void onError(Session session, Throwable error) {
        SESSIONS.values().forEach(set -> set.remove(session));
    }

    public static void broadcast(String tenantSlug, String jsonMessage) {
        Set<Session> set = SESSIONS.get(tenantSlug);
        if (set == null) return;
        for (Session session : set) {
            if (session.isOpen()) {
                try {
                    session.getAsyncRemote().sendText(jsonMessage);
                } catch (Exception ignored) {}
            }
        }
    }
}
