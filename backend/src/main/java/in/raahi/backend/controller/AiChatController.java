package in.raahi.backend.controller;

import in.raahi.backend.ai.AiMechanicProvider;
import in.raahi.backend.dto.ApiResponse;
import in.raahi.backend.dto.AiChatDtos.*;
import in.raahi.backend.entity.AiChatMessage;
import in.raahi.backend.entity.AiChatSession;
import in.raahi.backend.entity.User;
import in.raahi.backend.exception.ApiException;
import in.raahi.backend.repository.AiChatMessageRepository;
import in.raahi.backend.repository.AiChatSessionRepository;
import in.raahi.backend.repository.UserRepository;
import in.raahi.backend.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import in.raahi.backend.security.RateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/ai")
public class AiChatController {
    private static final Logger log = LoggerFactory.getLogger(AiChatController.class);
    private static final ObjectMapper SSE_MAPPER = new ObjectMapper();

    public static final int MAX_CONTEXT_TURNS = 6;
    public static final int MAX_TURN_LENGTH = 800;
    public static final int MAX_RPM = 5;
    public static final int MAX_DAILY_QUOTA = 50;
    public static final int MAX_SESSION_MESSAGES = 100;
    public static final int MAX_SESSIONS_PER_USER = 50;

    private final AiChatSessionRepository sessionRepository;
    private final AiChatMessageRepository messageRepository;
    private final UserRepository userRepository;
    private final AiMechanicProvider aiMechanicProvider;
    private final RateLimiter rateLimiter;

    public AiChatController(AiChatSessionRepository sessionRepository, AiChatMessageRepository messageRepository,
                             UserRepository userRepository, AiMechanicProvider aiMechanicProvider,
                             RateLimiter rateLimiter) {
        this.sessionRepository = sessionRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.aiMechanicProvider = aiMechanicProvider;
        this.rateLimiter = rateLimiter;
    }

    /** Real availability of the AI provider on this server (credential configured). */
    @GetMapping("/status")
    public ApiResponse<in.raahi.backend.dto.HomeDtos.AiStatusDto> status() {
        in.raahi.backend.dto.HomeDtos.AiStatusDto dto = new in.raahi.backend.dto.HomeDtos.AiStatusDto();
        dto.available = aiMechanicProvider.isConfigured();
        dto.state = dto.available ? "AVAILABLE" : "UNAVAILABLE";
        dto.provider = aiMechanicProvider.providerName();
        dto.message = dto.available ? null : "AI Mechanic is temporarily busy. Please try again in a moment, or use Roadside Help / Nearby Mechanics.";
        return ApiResponse.ok(dto);
    }

    @PostMapping("/sessions")
    @Transactional
    public ApiResponse<SessionDto> createSession(@AuthenticationPrincipal AuthenticatedUser principal) {
        String sessionRateLimitKey = "ai:session:create:" + principal.userId();
        if (!rateLimiter.allow(sessionRateLimitKey, 10, Duration.ofHours(1))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED",
                    "Too many sessions created. Please wait before creating another session.");
        }

        if (sessionRepository.countByUserId(principal.userId()) >= MAX_SESSIONS_PER_USER) {
            throw ApiException.badRequest("MAX_SESSIONS_REACHED",
                    "Maximum session limit of " + MAX_SESSIONS_PER_USER + " reached. Please use an existing session.");
        }

        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found"));
        AiChatSession session = new AiChatSession();
        session.setUser(user);
        session = sessionRepository.save(session);
        return ApiResponse.ok(toSessionDto(session));
    }

    @GetMapping("/sessions")
    @Transactional(readOnly = true)
    public ApiResponse<List<SessionDto>> mySessions(@AuthenticationPrincipal AuthenticatedUser principal) {
        List<AiChatSession> sessions = sessionRepository.findByUserIdOrderByLastMessageAtDesc(principal.userId());
        return ApiResponse.ok(sessions.stream().map(this::toSessionDto).collect(Collectors.toList()));
    }

    @GetMapping("/sessions/{id}/messages")
    @Transactional(readOnly = true)
    public ApiResponse<List<MessageDto>> messages(@AuthenticationPrincipal AuthenticatedUser principal, @PathVariable UUID id) {
        AiChatSession session = ownedSession(principal, id);
        List<AiChatMessage> messages = messageRepository.findBySessionIdOrderByCreatedAtAsc(session.getId());
        return ApiResponse.ok(messages.stream().map(this::toMessageDto).collect(Collectors.toList()));
    }

    @PostMapping("/sessions/{id}/messages")
    public ApiResponse<MessageDto> sendMessage(@AuthenticationPrincipal AuthenticatedUser principal,
                                                @PathVariable UUID id, @Valid @RequestBody SendMessageRequest req) {
        if (req.content == null || req.content.trim().isEmpty()) {
            throw ApiException.badRequest("EMPTY_MESSAGE", "Message content cannot be blank");
        }
        if (req.content.length() > 2000) {
            throw ApiException.badRequest("MESSAGE_TOO_LONG", "Message content exceeds maximum allowed length of 2000 characters");
        }

        AiChatSession session = ownedSession(principal, id);

        long messageCount = messageRepository.countBySessionId(session.getId());
        if (messageCount >= MAX_SESSION_MESSAGES) {
            throw ApiException.badRequest("SESSION_LIMIT_EXCEEDED",
                    "Session message limit of " + MAX_SESSION_MESSAGES + " reached. Please start a new session.");
        }

        // 1. Per-user requests-per-minute rate limiting
        String rpmKey = "ai:rpm:" + principal.userId();
        if (!rateLimiter.allow(rpmKey, MAX_RPM, Duration.ofMinutes(1))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "AI_RATE_LIMIT",
                    "Too many AI requests. Please slow down and try again in a minute.");
        }

        // 2. Per-user daily quota
        String dailyKey = "ai:daily:" + principal.userId();
        if (!rateLimiter.allow(dailyKey, MAX_DAILY_QUOTA, Duration.ofDays(1))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "AI_DAILY_QUOTA_EXCEEDED",
                    "Daily AI Mechanic quota reached (" + MAX_DAILY_QUOTA + " requests/day). Please try again tomorrow.");
        }

        AiChatMessage userMessage = new AiChatMessage();
        userMessage.setSession(session);
        userMessage.setRole(AiChatMessage.Role.USER);
        userMessage.setContent(req.content);
        messageRepository.save(userMessage);

        List<AiChatMessage> history = messageRepository.findBySessionIdOrderByCreatedAtAsc(session.getId());
        
        // 3. Limit conversation context window to prevent massive prompt token costs
        if (history.size() > MAX_CONTEXT_TURNS) {
            history = history.subList(history.size() - MAX_CONTEXT_TURNS, history.size());
        }

        // 4. Truncate long turns for older history context
        List<AiMechanicProvider.ChatTurn> turns = history.stream()
                .map(m -> {
                    String text = m.getContent();
                    if (text != null && text.length() > MAX_TURN_LENGTH) {
                        text = text.substring(0, MAX_TURN_LENGTH) + "… [truncated for context]";
                    }
                    return new AiMechanicProvider.ChatTurn(m.getRole() == AiChatMessage.Role.USER ? "user" : "assistant", text);
                })
                .collect(Collectors.toList());

        String corrId = UUID.randomUUID().toString().substring(0, 8);
        long callStart = System.currentTimeMillis();
        String reply;
        try {
            reply = aiMechanicProvider.complete(turns);
        } catch (AiMechanicProvider.AiUnavailableException e) {
            long duration = System.currentTimeMillis() - callStart;
            log.warn("[AI-{}] Provider call failed after {}ms: category={}, httpStatus={}",
                    corrId, duration, e.getCategory(), e.getHttpStatus());

            HttpStatus status;
            String code;
            switch (e.getCategory()) {
                case TIMEOUT:
                    status = HttpStatus.GATEWAY_TIMEOUT;
                    code = "AI_TIMEOUT";
                    break;
                case RATE_LIMITED:
                    status = HttpStatus.TOO_MANY_REQUESTS;
                    code = "AI_RATE_LIMIT";
                    break;
                case CONFIG_ERROR:
                    status = HttpStatus.SERVICE_UNAVAILABLE;
                    code = "AI_CONFIG_ERROR";
                    break;
                case MALFORMED_RESPONSE:
                    status = HttpStatus.BAD_GATEWAY;
                    code = "AI_MALFORMED_RESPONSE";
                    break;
                case UPSTREAM_ERROR:
                default:
                    status = HttpStatus.SERVICE_UNAVAILABLE;
                    code = "AI_UNAVAILABLE";
                    break;
            }
            throw new ApiException(status, code, e.getMessage());
        }

        AiChatMessage assistantMessage = new AiChatMessage();
        assistantMessage.setSession(session);
        assistantMessage.setRole(AiChatMessage.Role.ASSISTANT);
        assistantMessage.setContent(reply);
        messageRepository.save(assistantMessage);

        session.setLastMessageAt(Instant.now());
        if (session.getTitle() == null) {
            session.setTitle(req.content.length() > 60 ? req.content.substring(0, 60) + "…" : req.content);
        }
        sessionRepository.save(session);

        MessageDto dto = toMessageDto(assistantMessage);
        dto.unavailable = false;
        return ApiResponse.ok(dto);
    }

    /** SSE streaming endpoint — emits incremental text chunks immediately as Gemini generates them. */
    @PostMapping(value = "/sessions/{id}/messages/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<StreamingResponseBody> sendMessageStream(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID id,
            @Valid @RequestBody SendMessageRequest req
    ) {
        if (req.content == null || req.content.trim().isEmpty()) {
            throw ApiException.badRequest("EMPTY_MESSAGE", "Message content cannot be blank");
        }
        if (req.content.length() > 2000) {
            throw ApiException.badRequest("MESSAGE_TOO_LONG", "Message content exceeds maximum allowed length of 2000 characters");
        }

        AiChatSession session = ownedSession(principal, id);

        long messageCount = messageRepository.countBySessionId(session.getId());
        if (messageCount >= MAX_SESSION_MESSAGES) {
            throw ApiException.badRequest("SESSION_LIMIT_EXCEEDED",
                    "Session message limit of " + MAX_SESSION_MESSAGES + " reached. Please start a new session.");
        }

        String rpmKey = "ai:rpm:" + principal.userId();
        if (!rateLimiter.allow(rpmKey, MAX_RPM, Duration.ofMinutes(1))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "AI_RATE_LIMIT",
                    "Too many AI requests. Please slow down and try again in a minute.");
        }

        String dailyKey = "ai:daily:" + principal.userId();
        if (!rateLimiter.allow(dailyKey, MAX_DAILY_QUOTA, Duration.ofDays(1))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "AI_DAILY_QUOTA_EXCEEDED",
                    "Daily AI Mechanic quota reached (" + MAX_DAILY_QUOTA + " requests/day). Please try again tomorrow.");
        }

        AiChatMessage userMessage = new AiChatMessage();
        userMessage.setSession(session);
        userMessage.setRole(AiChatMessage.Role.USER);
        userMessage.setContent(req.content);
        messageRepository.save(userMessage);

        List<AiChatMessage> history = messageRepository.findBySessionIdOrderByCreatedAtAsc(session.getId());
        if (history.size() > MAX_CONTEXT_TURNS) {
            history = history.subList(history.size() - MAX_CONTEXT_TURNS, history.size());
        }
        List<AiMechanicProvider.ChatTurn> turns = history.stream()
                .map(m -> {
                    String text = m.getContent();
                    if (text != null && text.length() > MAX_TURN_LENGTH) {
                        text = text.substring(0, MAX_TURN_LENGTH) + "… [truncated for context]";
                    }
                    return new AiMechanicProvider.ChatTurn(m.getRole() == AiChatMessage.Role.USER ? "user" : "assistant", text);
                })
                .collect(Collectors.toList());

        final AiChatSession targetSession = session;
        final String promptContent = req.content;

        StreamingResponseBody body = outputStream -> {
            try {
                writeSseEvent(outputStream, "start", Map.of("ok", true));
                String fullReply = aiMechanicProvider.streamComplete(turns, chunk -> {
                    try {
                        writeSseEvent(outputStream, "delta", Map.of("delta", chunk));
                    } catch (IOException ioEx) {
                        throw new java.io.UncheckedIOException(ioEx);
                    }
                });

                AiChatMessage assistantMessage = new AiChatMessage();
                assistantMessage.setSession(targetSession);
                assistantMessage.setRole(AiChatMessage.Role.ASSISTANT);
                assistantMessage.setContent(fullReply);
                messageRepository.save(assistantMessage);

                targetSession.setLastMessageAt(Instant.now());
                if (targetSession.getTitle() == null) {
                    targetSession.setTitle(promptContent.length() > 60 ? promptContent.substring(0, 60) + "…" : promptContent);
                }
                sessionRepository.save(targetSession);

                MessageDto dto = toMessageDto(assistantMessage);
                dto.unavailable = false;
                writeSseEvent(outputStream, "done", dto);
            } catch (AiMechanicProvider.AiUnavailableException e) {
                log.warn("[AI-STREAM] Provider failed: category={}, httpStatus={}", e.getCategory(), e.getHttpStatus());
                try {
                    writeSseEvent(outputStream, "error", Map.of("message", e.getMessage()));
                } catch (IOException ignored) {}
            } catch (java.io.UncheckedIOException e) {
                log.debug("[AI-STREAM] Client disconnected while streaming");
            } catch (Exception e) {
                log.warn("[AI-STREAM] Unexpected streaming error: {}", e.getMessage());
                try {
                    writeSseEvent(outputStream, "error", Map.of("message", "AI Mechanic is temporarily busy. Please try again."));
                } catch (IOException ignored) {}
            }
        };

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, MediaType.TEXT_EVENT_STREAM_VALUE + ";charset=UTF-8")
                .header(HttpHeaders.CACHE_CONTROL, "no-cache, no-transform")
                .header("X-Accel-Buffering", "no")
                .body(body);
    }

    private static void writeSseEvent(OutputStream out, String event, Object payload) throws IOException {
        String json = SSE_MAPPER.writeValueAsString(payload);
        String frame = "event: " + event + "\ndata: " + json + "\n\n";
        out.write(frame.getBytes(StandardCharsets.UTF_8));
        out.flush();
    }

    // Ownership check lives in exactly one place so every session-scoped endpoint goes
    // through it — the migration brief is explicit that "User A must never access User B's
    // AI sessions/history." 404 (not 403) so a guess at another user's session id doesn't
    // even confirm it exists.
    private AiChatSession ownedSession(AuthenticatedUser principal, UUID sessionId) {
        AiChatSession session = sessionRepository.findByIdWithUser(sessionId)
                .orElseThrow(() -> ApiException.notFound("SESSION_NOT_FOUND", "Session not found"));
        if (!session.getUser().getId().equals(principal.userId())) {
            throw ApiException.notFound("SESSION_NOT_FOUND", "Session not found");
        }
        return session;
    }

    private SessionDto toSessionDto(AiChatSession s) {
        SessionDto dto = new SessionDto();
        dto.id = s.getId().toString();
        dto.title = s.getTitle();
        dto.createdAt = s.getCreatedAt().toString();
        dto.lastMessageAt = s.getLastMessageAt().toString();
        return dto;
    }

    private MessageDto toMessageDto(AiChatMessage m) {
        MessageDto dto = new MessageDto();
        dto.id = m.getId().toString();
        dto.role = m.getRole().name();
        dto.content = m.getContent();
        dto.createdAt = m.getCreatedAt().toString();
        return dto;
    }
}
