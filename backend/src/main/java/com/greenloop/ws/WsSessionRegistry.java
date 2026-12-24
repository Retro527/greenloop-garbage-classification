package com.greenloop.ws;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class WsSessionRegistry {
    private final Map<Long, Set<WebSocketSession>> userSessions = new ConcurrentHashMap<>();
    private final Map<String, Set<WebSocketSession>> roleSessions = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;

    public WsSessionRegistry(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void register(WebSocketSession session) {
        Long userId = (Long) session.getAttributes().get("userId");
        String role = (String) session.getAttributes().get("role");
        if (userId == null || role == null) {
            return;
        }
        userSessions.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet()).add(session);
        roleSessions.computeIfAbsent(role, k -> ConcurrentHashMap.newKeySet()).add(session);
    }

    public void unregister(WebSocketSession session) {
        Long userId = (Long) session.getAttributes().get("userId");
        String role = (String) session.getAttributes().get("role");
        if (userId != null) {
            userSessions.computeIfPresent(userId, (id, set) -> {
                set.remove(session);
                return set.isEmpty() ? null : set;
            });
        }
        if (role != null) {
            roleSessions.computeIfPresent(role, (name, set) -> {
                set.remove(session);
                return set.isEmpty() ? null : set;
            });
        }
    }

    public void sendToUser(Long userId, Object payload) {
        Set<WebSocketSession> sessions = userSessions.get(userId);
        if (sessions != null) {
            sessions.forEach(session -> send(session, payload));
        }
    }

    public void broadcastRole(String role, Object payload) {
        Set<WebSocketSession> sessions = roleSessions.get(role);
        if (sessions != null) {
            sessions.forEach(session -> send(session, payload));
        }
    }

    public int onlineUsers() {
        return userSessions.size();
    }

    private void send(WebSocketSession session, Object payload) {
        if (!session.isOpen()) {
            unregister(session);
            return;
        }
        try {
            String json = objectMapper.writeValueAsString(payload);
            synchronized (session) {
                session.sendMessage(new TextMessage(json));
            }
        } catch (IOException | RuntimeException ignored) {
            // 推送失败不能影响已提交的业务；移除失效会话，离线消息由下一次补拉恢复。
            unregister(session);
        }
    }
}
