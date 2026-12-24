package com.greenloop.ws;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class WsSessionRegistryTest {
    private final WsSessionRegistry registry = new WsSessionRegistry(new ObjectMapper());

    @Test
    void onlineUsersCountsDistinctConnectedUsersUntilTheirLastSessionCloses() {
        WebSocketSession firstTab = session(1L, "USER");
        WebSocketSession secondTab = session(1L, "USER");
        WebSocketSession anotherUser = session(2L, "RECYCLER");

        registry.register(firstTab);
        registry.register(secondTab);
        registry.register(anotherUser);
        assertThat(registry.onlineUsers()).isEqualTo(2);

        registry.unregister(firstTab);
        assertThat(registry.onlineUsers()).isEqualTo(2);
        assertThat(userSessions()).containsOnlyKeys(1L, 2L);

        registry.unregister(secondTab);
        registry.unregister(anotherUser);
        assertThat(registry.onlineUsers()).isZero();
        assertThat(userSessions()).isEmpty();
        assertThat(roleSessions()).isEmpty();
    }

    @Test
    void unregisteringOneRoleSessionKeepsOtherSessionsInThatRole() {
        WebSocketSession first = session(10L, "RECYCLER");
        WebSocketSession second = session(11L, "RECYCLER");
        registry.register(first);
        registry.register(second);

        registry.unregister(first);

        assertThat(roleSessions()).containsOnlyKeys("RECYCLER");
        assertThat(roleSessions().get("RECYCLER")).containsExactly(second);
    }

    @Test
    void sendingToClosedSessionDropsItFromOnlineCount() {
        WebSocketSession session = session(20L, "USER");
        registry.register(session);
        when(session.isOpen()).thenReturn(false);

        registry.sendToUser(20L, Map.of("type", "MESSAGE"));

        assertThat(registry.onlineUsers()).isZero();
        assertThat(userSessions()).isEmpty();
        assertThat(roleSessions()).isEmpty();
    }

    @Test
    void failedPushDropsBrokenSessionWithoutEscaping() throws IOException {
        WebSocketSession session = session(30L, "USER");
        registry.register(session);
        doThrow(new IOException("broken pipe")).when(session).sendMessage(any(TextMessage.class));

        registry.sendToUser(30L, Map.of("type", "MESSAGE"));

        assertThat(registry.onlineUsers()).isZero();
        assertThat(userSessions()).isEmpty();
        assertThat(roleSessions()).isEmpty();
    }

    private WebSocketSession session(Long userId, String role) {
        WebSocketSession session = mock(WebSocketSession.class);
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("userId", userId);
        attributes.put("role", role);
        when(session.getAttributes()).thenReturn(attributes);
        when(session.isOpen()).thenReturn(true);
        return session;
    }

    @SuppressWarnings("unchecked")
    private Map<Long, Set<WebSocketSession>> userSessions() {
        return (Map<Long, Set<WebSocketSession>>) ReflectionTestUtils.getField(registry, "userSessions");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Set<WebSocketSession>> roleSessions() {
        return (Map<String, Set<WebSocketSession>>) ReflectionTestUtils.getField(registry, "roleSessions");
    }
}
