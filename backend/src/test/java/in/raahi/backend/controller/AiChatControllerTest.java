package in.raahi.backend.controller;

import in.raahi.backend.ai.AiMechanicProvider;
import in.raahi.backend.dto.AiChatDtos.SendMessageRequest;
import in.raahi.backend.entity.AiChatMessage;
import in.raahi.backend.entity.AiChatSession;
import in.raahi.backend.entity.User;
import in.raahi.backend.exception.ApiException;
import in.raahi.backend.repository.AiChatMessageRepository;
import in.raahi.backend.repository.AiChatSessionRepository;
import in.raahi.backend.repository.UserRepository;
import in.raahi.backend.security.AuthenticatedUser;
import in.raahi.backend.security.RateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AiChatControllerTest {

    private AiChatSessionRepository sessionRepository;
    private AiChatMessageRepository messageRepository;
    private UserRepository userRepository;
    private AiMechanicProvider aiMechanicProvider;
    private RateLimiter rateLimiter;
    private AiChatController controller;

    private AuthenticatedUser principal;
    private UUID userId;
    private UUID sessionId;
    private User testUser;
    private AiChatSession session;

    @BeforeEach
    void setUp() {
        sessionRepository = mock(AiChatSessionRepository.class);
        messageRepository = mock(AiChatMessageRepository.class);
        userRepository = mock(UserRepository.class);
        aiMechanicProvider = mock(AiMechanicProvider.class);
        rateLimiter = mock(RateLimiter.class);

        controller = new AiChatController(sessionRepository, messageRepository, userRepository, aiMechanicProvider, rateLimiter);

        userId = UUID.randomUUID();
        sessionId = UUID.randomUUID();
        principal = new AuthenticatedUser(userId, "DRIVER");

        testUser = new User();
        testUser.setId(userId);

        session = new AiChatSession();
        session.setId(sessionId);
        session.setUser(testUser);

        when(rateLimiter.allow(anyString(), anyInt(), any())).thenReturn(true);
        when(sessionRepository.findByIdWithUser(sessionId)).thenReturn(Optional.of(session));
    }

    @Test
    void testBlankMessageRejected() {
        SendMessageRequest req = new SendMessageRequest();
        req.content = "   ";

        ApiException ex = assertThrows(ApiException.class, () -> controller.sendMessage(principal, sessionId, req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.status);
        assertEquals("EMPTY_MESSAGE", ex.code);
    }

    @Test
    void testTooLongMessageRejected() {
        SendMessageRequest req = new SendMessageRequest();
        req.content = "a".repeat(2001);

        ApiException ex = assertThrows(ApiException.class, () -> controller.sendMessage(principal, sessionId, req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.status);
        assertEquals("MESSAGE_TOO_LONG", ex.code);
    }

    @Test
    void testRpmRateLimitEnforced() {
        when(rateLimiter.allow(startsWith("ai:rpm:"), eq(AiChatController.MAX_RPM), any())).thenReturn(false);

        SendMessageRequest req = new SendMessageRequest();
        req.content = "Check engine light is flashing";

        ApiException ex = assertThrows(ApiException.class, () -> controller.sendMessage(principal, sessionId, req));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.status);
        assertEquals("AI_RATE_LIMIT", ex.code);
    }

    @Test
    void testDailyQuotaRateLimitEnforced() {
        when(rateLimiter.allow(startsWith("ai:rpm:"), anyInt(), any())).thenReturn(true);
        when(rateLimiter.allow(startsWith("ai:daily:"), eq(AiChatController.MAX_DAILY_QUOTA), any())).thenReturn(false);

        SendMessageRequest req = new SendMessageRequest();
        req.content = "Check engine light is flashing";

        ApiException ex = assertThrows(ApiException.class, () -> controller.sendMessage(principal, sessionId, req));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.status);
        assertEquals("AI_DAILY_QUOTA_EXCEEDED", ex.code);
    }

    @Test
    void testStreamEndpointEmitsDeltaAndDoneEvents() throws Exception {
        SendMessageRequest req = new SendMessageRequest();
        req.content = "Car overheating";
        when(messageRepository.countBySessionId(sessionId)).thenReturn(0L);
        when(messageRepository.save(any(AiChatMessage.class))).thenAnswer(inv -> {
            AiChatMessage m = inv.getArgument(0);
            try {
                var idField = AiChatMessage.class.getDeclaredField("id");
                idField.setAccessible(true);
                if (idField.get(m) == null) idField.set(m, UUID.randomUUID());
            } catch (Exception ignored) {}
            return m;
        });
        when(messageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId)).thenReturn(java.util.List.of());
        when(aiMechanicProvider.streamComplete(anyList(), any())).thenAnswer(inv -> {
            java.util.function.Consumer<String> onChunk = inv.getArgument(1);
            onChunk.accept("Pull over ");
            onChunk.accept("safely.");
            return "Pull over safely.";
        });

        var response = controller.sendMessageStream(principal, sessionId, req);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("no", response.getHeaders().getFirst("X-Accel-Buffering"));

        var out = new java.io.ByteArrayOutputStream();
        response.getBody().writeTo(out);
        String sse = out.toString(java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(sse.contains("event: start"));
        assertTrue(sse.contains("\"delta\":\"Pull over \""));
        assertTrue(sse.contains("\"delta\":\"safely.\""));
        assertTrue(sse.contains("event: done"));
        assertTrue(sse.contains("Pull over safely."));
    }

    @Test
    void testUnownedSessionReturnsNotFound() {
        UUID otherUserId = UUID.randomUUID();
        User otherUser = new User();
        otherUser.setId(otherUserId);

        AiChatSession otherSession = new AiChatSession();
        otherSession.setId(sessionId);
        otherSession.setUser(otherUser);

        when(sessionRepository.findByIdWithUser(sessionId)).thenReturn(Optional.of(otherSession));

        SendMessageRequest req = new SendMessageRequest();
        req.content = "Help with my tire";

        ApiException ex = assertThrows(ApiException.class, () -> controller.sendMessage(principal, sessionId, req));
        assertEquals(HttpStatus.NOT_FOUND, ex.status);
        assertEquals("SESSION_NOT_FOUND", ex.code);
    }

    @Test
    void testMaxSessionMessagesEnforced() {
        when(messageRepository.countBySessionId(sessionId)).thenReturn(100L);

        SendMessageRequest req = new SendMessageRequest();
        req.content = "Another message";

        ApiException ex = assertThrows(ApiException.class, () -> controller.sendMessage(principal, sessionId, req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.status);
        assertEquals("SESSION_LIMIT_EXCEEDED", ex.code);
    }

    @Test
    void testMaxSessionsPerUserEnforced() {
        when(sessionRepository.countByUserId(userId)).thenReturn(50L);

        ApiException ex = assertThrows(ApiException.class, () -> controller.createSession(principal));
        assertEquals(HttpStatus.BAD_REQUEST, ex.status);
        assertEquals("MAX_SESSIONS_REACHED", ex.code);
    }

    @Test
    void testSendMessageSuccess() throws Exception {
        when(aiMechanicProvider.complete(any())).thenReturn("Check battery terminals and jump start if needed.");
        when(messageRepository.save(any(AiChatMessage.class))).thenAnswer(i -> {
            AiChatMessage m = i.getArgument(0);
            org.springframework.test.util.ReflectionTestUtils.setField(m, "id", UUID.randomUUID());
            return m;
        });

        SendMessageRequest req = new SendMessageRequest();
        req.content = "Car won't start and clicking noise heard";

        var res = controller.sendMessage(principal, sessionId, req);
        assertNotNull(res);
        assertTrue(res.success);
        assertNotNull(res.data);
        assertEquals("Check battery terminals and jump start if needed.", res.data.content);
        assertFalse(res.data.unavailable);
    }

    @Test
    void testSendMessageTimeoutThrowsGatewayTimeout() throws Exception {
        when(aiMechanicProvider.complete(any())).thenThrow(
                new AiMechanicProvider.AiUnavailableException(
                        AiMechanicProvider.ErrorCategory.TIMEOUT,
                        "AI Mechanic took too long to respond. Please check your connection and try again.", null, null));

        SendMessageRequest req = new SendMessageRequest();
        req.content = "Car won't start";

        ApiException ex = assertThrows(ApiException.class, () -> controller.sendMessage(principal, sessionId, req));
        assertEquals(HttpStatus.GATEWAY_TIMEOUT, ex.status);
        assertEquals("AI_TIMEOUT", ex.code);
        assertTrue(ex.getMessage().contains("too long"));
    }

    @Test
    void testSendMessageRateLimitThrowsTooManyRequests() throws Exception {
        when(aiMechanicProvider.complete(any())).thenThrow(
                new AiMechanicProvider.AiUnavailableException(
                        AiMechanicProvider.ErrorCategory.RATE_LIMITED,
                        "AI Mechanic is currently handling high volume. Please wait a moment and try again.", 429, null));

        SendMessageRequest req = new SendMessageRequest();
        req.content = "Car won't start";

        ApiException ex = assertThrows(ApiException.class, () -> controller.sendMessage(principal, sessionId, req));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.status);
        assertEquals("AI_RATE_LIMIT", ex.code);
    }

    @Test
    void testSendMessageUpstreamErrorThrowsServiceUnavailable() throws Exception {
        when(aiMechanicProvider.complete(any())).thenThrow(
                new AiMechanicProvider.AiUnavailableException(
                        AiMechanicProvider.ErrorCategory.UPSTREAM_ERROR,
                        "AI Mechanic service is temporarily down. Please try again shortly.", 503, null));

        SendMessageRequest req = new SendMessageRequest();
        req.content = "Car won't start";

        ApiException ex = assertThrows(ApiException.class, () -> controller.sendMessage(principal, sessionId, req));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.status);
        assertEquals("AI_UNAVAILABLE", ex.code);
    }

    @Test
    void testSendMessageMalformedResponseThrowsBadGateway() throws Exception {
        when(aiMechanicProvider.complete(any())).thenThrow(
                new AiMechanicProvider.AiUnavailableException(
                        AiMechanicProvider.ErrorCategory.MALFORMED_RESPONSE,
                        "AI Mechanic response could not be parsed. Please try again.", null, null));

        SendMessageRequest req = new SendMessageRequest();
        req.content = "Car won't start";

        ApiException ex = assertThrows(ApiException.class, () -> controller.sendMessage(principal, sessionId, req));
        assertEquals(HttpStatus.BAD_GATEWAY, ex.status);
        assertEquals("AI_MALFORMED_RESPONSE", ex.code);
    }

    @Test
    void testSendMessageConfigErrorThrowsServiceUnavailable() throws Exception {
        when(aiMechanicProvider.complete(any())).thenThrow(
                new AiMechanicProvider.AiUnavailableException(
                        AiMechanicProvider.ErrorCategory.CONFIG_ERROR,
                        "AI Mechanic service is temporarily misconfigured. Please try again later.", null, null));

        SendMessageRequest req = new SendMessageRequest();
        req.content = "Car won't start";

        ApiException ex = assertThrows(ApiException.class, () -> controller.sendMessage(principal, sessionId, req));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.status);
        assertEquals("AI_CONFIG_ERROR", ex.code);
    }

    @Test
    void testSendMessageContextTrimsToMaxContextTurns() throws Exception {
        java.util.List<AiChatMessage> history = new java.util.ArrayList<>();
        for (int i = 0; i < 10; i++) {
            AiChatMessage m = new AiChatMessage();
            m.setRole(i % 2 == 0 ? AiChatMessage.Role.USER : AiChatMessage.Role.ASSISTANT);
            m.setContent("Turn " + i);
            history.add(m);
        }
        when(messageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId)).thenReturn(history);
        when(aiMechanicProvider.complete(any())).thenReturn("Reply");
        when(messageRepository.save(any(AiChatMessage.class))).thenAnswer(i -> {
            AiChatMessage m = i.getArgument(0);
            org.springframework.test.util.ReflectionTestUtils.setField(m, "id", UUID.randomUUID());
            return m;
        });

        SendMessageRequest req = new SendMessageRequest();
        req.content = "New turn";

        controller.sendMessage(principal, sessionId, req);

        verify(aiMechanicProvider).complete(argThat(turns -> turns.size() == AiChatController.MAX_CONTEXT_TURNS));
    }
}
