package com.greenloop.service;

import com.greenloop.ws.WsSessionRegistry;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    private final WsSessionRegistry registry;

    public NotificationService(WsSessionRegistry registry) {
        this.registry = registry;
    }

    public void push(Long userId, Object payload) {
        registry.sendToUser(userId, payload);
    }

    public void broadcast(String role, Object payload) {
        registry.broadcastRole(role, payload);
    }

    public int onlineUsers() {
        return registry.onlineUsers();
    }
}
