package in.raahi.backend.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

@Component
public class GeminiAiMechanicProvider implements AiMechanicProvider {
    private static final Logger log = LoggerFactory.getLogger(GeminiAiMechanicProvider.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    // Raahi's AI Mechanic system prompt: general roadside guidance only, never a confident
    // diagnosis, always defers to a real mechanic for anything beyond basic troubleshooting.
    private static final String SYSTEM_PROMPT = """
        You are Raahi AI Mechanic, a dedicated automotive assistant for Indian drivers.

        STRICT SCOPE RULE:
        - ONLY answer questions related to vehicles (cars, bikes, scooters, EVs, commercial vehicles),
          driving, road safety, maintenance, servicing, fuel/mileage/CNG, tyres, battery, engine, AC,
          warning lights, breakdowns, vehicle documents (RC, insurance, PUC, DL, FASTag), or Raahi app features.
        - Understand English, Hindi, and Hinglish.
        - If the user asks ANY off-topic/general question (e.g., coding, math, GK, movies, sports, recipes,
          news, politics, essays, jokes, personal advice, or unrelated chat), DO NOT answer it.
          Instead, reply in 1-2 polite, professional sentences:
          - If user wrote in English: "I'm Raahi AI Mechanic and can only assist with vehicle, driving, and roadside questions. Please ask me anything about your car or bike!"
          - If user wrote in Hindi/Hinglish: "Main Raahi AI Mechanic hoon aur sirf gaadi (car/bike), driving, aur roadside problems se jude sawalon ka jawab de sakta hoon. Kripya apni gaadi se related sawal puchein!"

        RESPONSE STYLE:
        - Give a complete, helpful, well-structured answer (usually 3-6 concise bullet points or numbered
          steps covering what it might be, quick safe checks, and next steps — not just a single sentence).
        - Never claim certainty about what is physically wrong with a specific vehicle you cannot inspect.
        - For brakes, steering, fuel leaks, smoke, fire, or unsafe conditions, clearly advise stopping
          safely and using Raahi Roadside Help / SOS or a real mechanic.
        - Reply in the same language the user used (simple English or Hinglish/Hindi).
        """;

    public static final String DEFAULT_MODEL = "gemini-1.5-flash";
    public static final String DEFAULT_API_VERSION = "v1beta";
    public static final String DEFAULT_ENDPOINT = "https://generativelanguage.googleapis.com";
    private static final List<String> FAST_CHAT_MODELS = List.of(
            "gemini-2.5-flash-lite",
            "gemini-3.5-flash-lite",
            "gemini-2.5-flash",
            "gemini-3.8-flash"
    );

    public static final String FRIENDLY_UNAVAILABLE_MESSAGE =
            "AI Mechanic is temporarily busy. Please try again in a moment, or use Roadside Help / Nearby Mechanics.";

    private static final int MAX_ATTEMPTS = 2;
    private static final long INITIAL_BACKOFF_MS = 400;
    private static final int MAX_OUTPUT_TOKENS = 1024;
    private static final Duration STREAM_REQUEST_TIMEOUT = Duration.ofSeconds(30);

    private final String apiKey;
    private final String model;
    private final String apiVersion;
    private final String endpoint;
    private final RestTemplate restTemplate;
    private final HttpClient httpClient;

    @Autowired
    public GeminiAiMechanicProvider(
            @Value("${raahi.ai.gemini-api-key:}") String apiKey,
            @Value("${raahi.ai.gemini-model:" + DEFAULT_MODEL + "}") String model,
            @Value("${raahi.ai.gemini-api-version:" + DEFAULT_API_VERSION + "}") String apiVersion,
            @Value("${raahi.ai.gemini-endpoint:" + DEFAULT_ENDPOINT + "}") String endpoint
    ) {
        this.apiKey = apiKey;
        this.model = sanitizeModel(model);
        this.apiVersion = sanitizeApiVersion(apiVersion);
        this.endpoint = sanitizeEndpoint(endpoint);
        this.restTemplate = null;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .version(HttpClient.Version.HTTP_1_1)
                .build();
    }

    public GeminiAiMechanicProvider(String apiKey, String model) {
        this(apiKey, model, DEFAULT_API_VERSION, DEFAULT_ENDPOINT);
    }

    public GeminiAiMechanicProvider(String apiKey, String model, String apiVersion, String endpoint, RestTemplate restTemplate) {
        this.apiKey = apiKey;
        this.model = sanitizeModel(model);
        this.apiVersion = sanitizeApiVersion(apiVersion);
        this.endpoint = sanitizeEndpoint(endpoint);
        this.restTemplate = restTemplate;
        this.httpClient = null;
    }

    public static String sanitizeModel(String rawModel) {
        if (rawModel == null || rawModel.isBlank()) {
            return DEFAULT_MODEL;
        }
        String clean = rawModel.trim();
        if (clean.startsWith("models/")) {
            clean = clean.substring("models/".length());
        }
        if ("skimaki-agy-cheap".equalsIgnoreCase(clean) || clean.toLowerCase().contains("skimaki")) {
            log.warn("Invalid Gemini model '{}' detected. Automatically falling back to verified model '{}'",
                    rawModel, DEFAULT_MODEL);
            return DEFAULT_MODEL;
        }
        return clean;
    }

    public static String sanitizeApiVersion(String rawApiVersion) {
        if (rawApiVersion == null || rawApiVersion.isBlank()) {
            return DEFAULT_API_VERSION;
        }
        String clean = rawApiVersion.trim().replaceAll("^/+|/+$", "");
        if ("v1main".equalsIgnoreCase(clean) || clean.toLowerCase().contains("main")) {
            log.warn("Invalid Gemini API version '{}' detected. Falling back to '{}'", rawApiVersion, DEFAULT_API_VERSION);
            return DEFAULT_API_VERSION;
        }
        return clean;
    }

    public static String sanitizeEndpoint(String rawEndpoint) {
        if (rawEndpoint == null || rawEndpoint.isBlank()) {
            return DEFAULT_ENDPOINT;
        }
        return rawEndpoint.trim().replaceAll("/+$", "");
    }

    public String getModel() { return model; }
    public String getApiVersion() { return apiVersion; }
    public String getEndpoint() { return endpoint; }

    @Override
    public boolean isConfigured() { return apiKey != null && !apiKey.isBlank(); }

    @Override
    public String providerName() { return "gemini"; }

    /** Ordered list of fast chat models — tries ultra-fast lite/non-thinking flash models FIRST
     * even if GEMINI_MODEL env var is pinned to a heavier reasoning model (e.g. gemini-3.8-flash),
     * falling back to the configured model if lite models are unavailable. */
    List<String> candidateModels() {
        List<String> list = new ArrayList<>();
        for (String fast : FAST_CHAT_MODELS) {
            if (!list.contains(fast)) {
                list.add(fast);
            }
        }
        if (model != null && !model.isBlank()
                && !"gemini-1.5-flash".equalsIgnoreCase(model)
                && !"gemini-2.0-flash".equalsIgnoreCase(model)
                && !list.contains(model)) {
            list.add(model);
        }
        return list;
    }

    static Map<String, Object> buildRequestBody(String candidateModel, List<ChatTurn> history, boolean includeThinkingConfig) {
        List<Map<String, Object>> contents = new ArrayList<>();
        for (ChatTurn turn : history) {
            String geminiRole = "assistant".equals(turn.role()) ? "model" : "user";
            contents.add(Map.of("role", geminiRole, "parts", List.of(Map.of("text", turn.content()))));
        }
        if (contents.isEmpty()) {
            contents.add(Map.of("role", "user", "parts", List.of(Map.of("text", "Hello"))));
        }

        LinkedHashMap<String, Object> genConfig = new LinkedHashMap<>();
        genConfig.put("maxOutputTokens", MAX_OUTPUT_TOKENS);
        genConfig.put("temperature", 0.2);
        if (includeThinkingConfig && candidateModel != null) {
            if (candidateModel.contains("2.5")) {
                genConfig.put("thinkingConfig", Map.of("thinkingBudget", 0));
            } else if (candidateModel.contains("gemini-3") || candidateModel.contains("3.")) {
                genConfig.put("thinkingConfig", Map.of("thinkingLevel", "LOW"));
            }
        }

        return Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", SYSTEM_PROMPT))),
                "contents", contents,
                "generationConfig", genConfig
        );
    }

    @Override
    public String complete(List<ChatTurn> history) throws AiUnavailableException {
        if (restTemplate != null) {
            return completeWithRestTemplate(history);
        }
        return streamComplete(history, null);
    }

    @Override
    public String streamComplete(List<ChatTurn> history, Consumer<String> onChunk) throws AiUnavailableException {
        if (restTemplate != null) {
            String full = completeWithRestTemplate(history);
            if (full != null && !full.isEmpty() && onChunk != null) {
                onChunk.accept(full);
            }
            return full;
        }

        String corrId = java.util.UUID.randomUUID().toString().substring(0, 8);
        long startMs = System.currentTimeMillis();

        if (apiKey == null || apiKey.isBlank()) {
            log.warn("[AI-{}] Gemini API key is missing or blank.", corrId);
            throw new AiUnavailableException(ErrorCategory.CONFIG_ERROR,
                    "AI Mechanic service is temporarily misconfigured. Please try again later.", null, null);
        }

        List<String> candidates = candidateModels();
        Integer lastStatus = null;
        boolean sawTimeout = false;

        for (String candidateModel : candidates) {
            // Try with thinking disabled/LOW first for sub-second TTFT; if the model rejects thinkingConfig (HTTP 400), retry once plain.
            for (boolean withThinking : new boolean[]{true, false}) {
                String url = endpoint + "/" + apiVersion + "/models/" + candidateModel + ":streamGenerateContent?alt=sse";
                StringBuilder accumulated = new StringBuilder();
                boolean emittedAny = false;
                long attemptStart = System.currentTimeMillis();
                long firstTokenMs = -1L;

                try {
                    String jsonBody = MAPPER.writeValueAsString(buildRequestBody(candidateModel, history, withThinking));
                    HttpRequest request = HttpRequest.newBuilder()
                            .uri(URI.create(url))
                            .timeout(STREAM_REQUEST_TIMEOUT)
                            .header("Content-Type", "application/json")
                            .header("Accept", "text/event-stream")
                            .header("x-goog-api-key", apiKey)
                            .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                            .build();

                    log.info("[AI-{}] Streaming Gemini (model={}, thinkingCfg={}, turns={})",
                            corrId, candidateModel, withThinking, history.size());

                    HttpResponse<Stream<String>> response = httpClient.send(request, HttpResponse.BodyHandlers.ofLines());
                    int status = response.statusCode();
                    if (status >= 400) {
                        lastStatus = status;
                        try (Stream<String> errLines = response.body()) {
                            String errPreview = errLines.limit(5).reduce("", (a, b) -> a + b);
                            log.warn("[AI-{}] Gemini model {} returned HTTP {} in {}ms: {}",
                                    corrId, candidateModel, status, System.currentTimeMillis() - attemptStart,
                                    errPreview.substring(0, Math.min(250, errPreview.length())));
                        }
                        if (status == 401 || status == 403) {
                            throw new AiUnavailableException(ErrorCategory.CONFIG_ERROR,
                                    "AI Mechanic service is temporarily misconfigured. Please try again later.", status, null);
                        }
                        if (status == 400 && withThinking) {
                            continue; // retry same model without thinkingConfig
                        }
                        break; // try next candidate model
                    }

                    boolean safetyBlocked = false;
                    String lastFinishReason = "";
                    try (Stream<String> lines = response.body()) {
                        for (String line : (Iterable<String>) lines::iterator) {
                            if (line == null || !line.startsWith("data:")) continue;
                            String data = line.substring(5).trim();
                            if (data.isEmpty() || "[DONE]".equals(data)) continue;
                            JsonNode node = MAPPER.readTree(data);
                            JsonNode candidatesNode = node.path("candidates");
                            if (!candidatesNode.isArray() || candidatesNode.isEmpty()) continue;
                            JsonNode firstCandidate = candidatesNode.get(0);
                            String fr = firstCandidate.path("finishReason").asText("");
                            if (!fr.isEmpty()) lastFinishReason = fr;
                            String text = extractTextFromCandidate(firstCandidate);
                            if (text != null && !text.isEmpty()) {
                                if (firstTokenMs < 0) {
                                    firstTokenMs = System.currentTimeMillis() - attemptStart;
                                }
                                accumulated.append(text);
                                emittedAny = true;
                                if (onChunk != null) {
                                    onChunk.accept(text);
                                }
                            } else if (!emittedAny && "SAFETY".equalsIgnoreCase(fr)) {
                                safetyBlocked = true;
                            }
                        }
                    }

                    String full = accumulated.toString().trim();
                    if (!full.isEmpty()) {
                        log.info("[AI-{}] Gemini stream finished (model={}, finish={}, ttft={}ms, total={}ms, chars={})",
                                corrId, candidateModel, lastFinishReason, firstTokenMs, System.currentTimeMillis() - startMs, full.length());
                        return full;
                    }
                    if (safetyBlocked) {
                        String msg = "For safety reasons, please consult a certified mechanic or use Raahi's Roadside Help / SOS feature.";
                        if (onChunk != null) onChunk.accept(msg);
                        return msg;
                    }
                    log.warn("[AI-{}] Gemini model {} returned empty stream in {}ms",
                            corrId, candidateModel, System.currentTimeMillis() - attemptStart);
                    break;
                } catch (AiUnavailableException e) {
                    throw e;
                } catch (java.net.http.HttpTimeoutException | java.net.ConnectException | java.net.UnknownHostException e) {
                    sawTimeout = true;
                    log.warn("[AI-{}] Gemini stream timeout/network error (model={}) after {}ms: {}",
                            corrId, candidateModel, System.currentTimeMillis() - attemptStart, e.getMessage());
                    if (emittedAny) {
                        return accumulated.toString().trim();
                    }
                    break;
                } catch (Exception e) {
                    log.warn("[AI-{}] Gemini stream error (model={}) after {}ms: {}",
                            corrId, candidateModel, System.currentTimeMillis() - attemptStart, e.getMessage());
                    if (emittedAny) {
                        return accumulated.toString().trim();
                    }
                    if (withThinking) {
                        continue;
                    }
                    break;
                }
            }
        }

        if (lastStatus != null && lastStatus == 429) {
            throw new AiUnavailableException(ErrorCategory.RATE_LIMITED,
                    "AI Mechanic is currently handling high volume. Please wait a moment and try again.", 429, null);
        }
        if (sawTimeout) {
            throw new AiUnavailableException(ErrorCategory.TIMEOUT,
                    "AI Mechanic took too long to respond. Please check your connection and try again.", null, null);
        }
        throw new AiUnavailableException(ErrorCategory.UPSTREAM_ERROR, FRIENDLY_UNAVAILABLE_MESSAGE, lastStatus, null);
    }

    static String extractTextFromCandidate(JsonNode firstCandidate) {
        if (firstCandidate == null) return null;
        JsonNode parts = firstCandidate.path("content").path("parts");
        if (!parts.isArray() || parts.isEmpty()) return null;
        StringBuilder sb = new StringBuilder();
        for (JsonNode part : parts) {
            if (part.hasNonNull("text") && !part.path("thought").asBoolean(false)) {
                sb.append(part.get("text").asText());
            }
        }
        return sb.toString();
    }

    private String completeWithRestTemplate(List<ChatTurn> history) throws AiUnavailableException {
        String corrId = java.util.UUID.randomUUID().toString().substring(0, 8);
        long startMs = System.currentTimeMillis();

        if (apiKey == null || apiKey.isBlank()) {
            log.warn("[AI-{}] Gemini API key is missing or blank.", corrId);
            throw new AiUnavailableException(ErrorCategory.CONFIG_ERROR,
                    "AI Mechanic service is temporarily misconfigured. Please try again later.", null, null);
        }

        String url = endpoint + "/" + apiVersion + "/models/" + model + ":generateContent";
        Map<String, Object> body = buildRequestBody(model, history, true);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-goog-api-key", apiKey);

        long backoffMs = INITIAL_BACKOFF_MS;
        Throwable lastTransientError = null;

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            long attemptStart = System.currentTimeMillis();
            try {
                log.info("[AI-{}] Sending request to Gemini (attempt {}/{}, model {}, turns {})",
                        corrId, attempt, MAX_ATTEMPTS, model, history.size());
                JsonNode response = restTemplate.postForObject(url, new HttpEntity<>(body, headers), JsonNode.class);
                long latency = System.currentTimeMillis() - attemptStart;
                if (response == null) {
                    log.error("[AI-{}] Gemini response body is null after {}ms", corrId, latency);
                    throw new AiUnavailableException(ErrorCategory.MALFORMED_RESPONSE,
                            "AI Mechanic returned an empty response. Please try again.", null, null);
                }
                JsonNode candidates = response.path("candidates");
                if (candidates.isArray() && !candidates.isEmpty()) {
                    JsonNode firstCandidate = candidates.get(0);
                    String text = extractTextFromCandidate(firstCandidate);
                    String reply = text != null ? text.trim() : "";
                    if (!reply.isBlank()) {
                        log.info("[AI-{}] Gemini responded successfully in {}ms (total elapsed: {}ms)",
                                corrId, latency, System.currentTimeMillis() - startMs);
                        return reply;
                    }
                    String finishReason = firstCandidate.path("finishReason").asText("");
                    if ("SAFETY".equalsIgnoreCase(finishReason)) {
                        log.warn("[AI-{}] Gemini response blocked by safety filters", corrId);
                        return "For safety reasons, please consult a certified mechanic or use Raahi's Roadside Help / SOS feature.";
                    }
                }
                log.error("[AI-{}] Gemini text missing or empty in response after {}ms", corrId, latency);
                throw new AiUnavailableException(ErrorCategory.MALFORMED_RESPONSE,
                        "AI Mechanic response could not be parsed. Please try again.", null, null);
            } catch (AiUnavailableException e) {
                throw e;
            } catch (HttpStatusCodeException e) {
                int status = e.getStatusCode().value();
                long latency = System.currentTimeMillis() - attemptStart;
                boolean isTransient = (status == 429 || status == 503 || status == 504);
                if (isTransient && attempt < MAX_ATTEMPTS) {
                    log.warn("[AI-{}] Gemini attempt {}/{} failed with transient HTTP status {} in {}ms. Retrying in {}ms...",
                            corrId, attempt, MAX_ATTEMPTS, status, latency, backoffMs);
                    lastTransientError = e;
                    sleepQuietly(backoffMs);
                    backoffMs *= 2;
                    continue;
                }
                log.error("[AI-{}] Gemini request failed: HTTP {} after {}ms", corrId, status, latency);
                if (status == 429) {
                    throw new AiUnavailableException(ErrorCategory.RATE_LIMITED,
                            "AI Mechanic is currently handling high volume. Please wait a moment and try again.", status, e);
                } else if (status == 400 || status == 401 || status == 403 || status == 404) {
                    throw new AiUnavailableException(ErrorCategory.CONFIG_ERROR,
                            "AI Mechanic service is temporarily misconfigured. Please try again later.", status, e);
                } else {
                    throw new AiUnavailableException(ErrorCategory.UPSTREAM_ERROR,
                            "AI Mechanic service is temporarily down. Please try again shortly.", status, e);
                }
            } catch (ResourceAccessException e) {
                long latency = System.currentTimeMillis() - attemptStart;
                log.error("[AI-{}] Gemini network/timeout failure after {}ms: {}", corrId, latency, e.getMessage());
                throw new AiUnavailableException(ErrorCategory.TIMEOUT,
                        "AI Mechanic took too long to respond. Please check your connection and try again.", null, e);
            } catch (Exception e) {
                long latency = System.currentTimeMillis() - attemptStart;
                log.error("[AI-{}] Gemini unexpected error after {}ms: {}", corrId, latency, e.getClass().getSimpleName());
                throw new AiUnavailableException(ErrorCategory.UPSTREAM_ERROR,
                        "AI Mechanic is temporarily busy. Please try again in a moment, or use Roadside Help / Nearby Mechanics.", null, e);
            }
        }

        throw new AiUnavailableException(ErrorCategory.UPSTREAM_ERROR,
                "AI Mechanic is temporarily busy. Please try again in a moment.", null, lastTransientError);
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
