package in.raahi.backend.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.raahi.backend.entity.VerificationDocument;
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
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public class GeminiDocumentVerificationProvider implements DocumentVerificationProvider {

    private static final Logger log = LoggerFactory.getLogger(GeminiDocumentVerificationProvider.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Set<String> HONORIFICS = Set.of("mr", "mrs", "ms", "miss", "shri", "smt", "dr", "md", "late");

    private final String apiKey;
    private final String model;
    private final String apiVersion;
    private final String endpoint;
    private final String hashSalt;
    private final RestTemplate restTemplate;
    private final HttpClient httpClient;

    @Autowired
    public GeminiDocumentVerificationProvider(
            @Value("${raahi.ai.gemini-api-key:}") String apiKey,
            @Value("${raahi.ai.gemini-model:" + GeminiAiMechanicProvider.DEFAULT_MODEL + "}") String model,
            @Value("${raahi.ai.gemini-api-version:" + GeminiAiMechanicProvider.DEFAULT_API_VERSION + "}") String apiVersion,
            @Value("${raahi.ai.gemini-endpoint:" + GeminiAiMechanicProvider.DEFAULT_ENDPOINT + "}") String endpoint,
            @Value("${raahi.jwt.secret:raahi-aadhaar-default-salt}") String hashSalt
    ) {
        this.apiKey = apiKey;
        this.model = GeminiAiMechanicProvider.sanitizeModel(model);
        this.apiVersion = GeminiAiMechanicProvider.sanitizeApiVersion(apiVersion);
        this.endpoint = GeminiAiMechanicProvider.sanitizeEndpoint(endpoint);
        this.hashSalt = (hashSalt == null || hashSalt.isBlank()) ? "raahi-aadhaar-default-salt" : hashSalt;
        this.restTemplate = null;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .version(HttpClient.Version.HTTP_2)
                .build();
    }

    public GeminiDocumentVerificationProvider(
            String apiKey,
            String model,
            String apiVersion,
            String endpoint,
            String hashSalt,
            RestTemplate restTemplate
    ) {
        this.apiKey = apiKey;
        this.model = GeminiAiMechanicProvider.sanitizeModel(model);
        this.apiVersion = GeminiAiMechanicProvider.sanitizeApiVersion(apiVersion);
        this.endpoint = GeminiAiMechanicProvider.sanitizeEndpoint(endpoint);
        this.hashSalt = (hashSalt == null || hashSalt.isBlank()) ? "raahi-aadhaar-default-salt" : hashSalt;
        this.restTemplate = restTemplate;
        this.httpClient = null;
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    @Override
    public VerificationResult verifyDocument(
            VerificationDocument.DocType docType,
            byte[] imageBytes,
            String contentType,
            String expectedProfileName
    ) {
        if (!isConfigured()) {
            return new VerificationResult(
                    false,
                    "UNAVAILABLE",
                    null,
                    null,
                    null,
                    false,
                    VerificationDocument.AiStatus.UNAVAILABLE,
                    "AI document verification is not configured on this server."
            );
        }

        String base64 = Base64.getEncoder().encodeToString(imageBytes);
        String prompt = buildPrompt(docType);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-goog-api-key", apiKey);

        List<String> candidates = candidateModels();
        Integer lastHttpStatus = null;
        String lastFailureKind = null;
        String lastFailureDetail = null;

        for (String candidateModel : candidates) {
            String url = endpoint + "/" + apiVersion + "/models/" + candidateModel + ":generateContent";
            Map<String, Object> body = buildRequestBody(candidateModel, prompt, contentType, base64, true);
            try {
                JsonNode response = postGeminiJson(url, body, headers);
                String rawJson = extractTextFromGeminiResponse(response);
                if (rawJson == null || rawJson.isBlank()) {
                    log.warn("Gemini model {} returned empty text for {}", candidateModel, docType);
                    lastFailureKind = "empty_response";
                    lastFailureDetail = candidateModel + " returned empty output";
                    continue;
                }
                return evaluateAiJson(docType, rawJson, expectedProfileName);
            } catch (HttpStatusCodeException e) {
                int status = e.getStatusCode().value();
                if (!"timeout".equals(lastFailureKind)) {
                    lastHttpStatus = status;
                    lastFailureDetail = candidateModel + " HTTP " + status;
                }
                String errBody = e.getResponseBodyAsString();
                log.warn("Gemini model {} returned HTTP {} for {}: {}",
                        candidateModel, status, docType,
                        errBody != null ? errBody.substring(0, Math.min(300, errBody.length())) : e.getMessage());
                if (status == 400) {
                    try {
                        Map<String, Object> plainBody = buildRequestBody(candidateModel, prompt, contentType, base64, false);
                        JsonNode retryResp = postGeminiJson(url, plainBody, headers);
                        String retryText = extractTextFromGeminiResponse(retryResp);
                        if (retryText != null && !retryText.isBlank()) {
                            return evaluateAiJson(docType, retryText, expectedProfileName);
                        }
                    } catch (Exception retryEx) {
                        log.warn("Fallback plain request for {} failed: {}", candidateModel, retryEx.getMessage());
                    }
                }
                if (status == 401 || status == 403) {
                    return unavailableResult("AI document verification rejected by provider (HTTP " + status + "). Check GEMINI_API_KEY permissions.");
                }
            } catch (ResourceAccessException e) {
                lastFailureKind = "timeout";
                lastFailureDetail = candidateModel + ": " + (e.getMessage() != null ? e.getMessage() : "timeout");
                log.warn("Gemini model {} network/timeout failure for {}: {}", candidateModel, docType, e.getMessage());
            } catch (Exception e) {
                lastFailureKind = "error";
                lastFailureDetail = candidateModel + ": " + e.getClass().getSimpleName();
                log.warn("Gemini model {} unexpected failure for {}: {}", candidateModel, docType, e.getMessage());
            }
        }

        if ("timeout".equals(lastFailureKind)) {
            return unavailableResult("AI server connection timed out (" + lastFailureDetail + "). Please tap Retry.");
        }
        if (lastHttpStatus != null) {
            return unavailableResult("AI document verification temporarily unavailable (HTTP " + lastHttpStatus + "). Please try again.");
        }
        return unavailableResult("AI document verification is temporarily unavailable. Please try again.");
    }

    private JsonNode postGeminiJson(String url, Map<String, Object> body, HttpHeaders headers) throws Exception {
        if (restTemplate != null) {
            return restTemplate.postForObject(url, new HttpEntity<>(body, headers), JsonNode.class);
        }
        String jsonBody = MAPPER.writeValueAsString(body);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(35))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> resp;
        try {
            resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (java.net.http.HttpTimeoutException | java.net.ConnectException | java.net.UnknownHostException e) {
            throw new ResourceAccessException(e.getClass().getSimpleName() + ": " + e.getMessage(), e);
        } catch (java.io.IOException e) {
            throw new ResourceAccessException(e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName(), e);
        }
        int code = resp.statusCode();
        if (code >= 400) {
            byte[] errBytes = resp.body() != null ? resp.body().getBytes(StandardCharsets.UTF_8) : new byte[0];
            throw org.springframework.web.client.HttpClientErrorException.create(
                    org.springframework.http.HttpStatusCode.valueOf(code),
                    "HTTP " + code,
                    HttpHeaders.EMPTY,
                    errBytes,
                    StandardCharsets.UTF_8
            );
        }
        return MAPPER.readTree(resp.body());
    }

    private List<String> candidateModels() {
        List<String> list = new ArrayList<>();
        // Fastest non-thinking vision models first for instant KYC response
        for (String fast : List.of("gemini-2.5-flash-lite", "gemini-2.0-flash", "gemini-2.5-flash")) {
            list.add(fast);
        }
        if (model != null && !model.isBlank()
                && !"gemini-1.5-flash".equalsIgnoreCase(model)
                && !list.contains(model)) {
            list.add(model);
        }
        return list;
    }

    private static Map<String, Object> buildRequestBody(
            String candidateModel,
            String prompt,
            String contentType,
            String base64,
            boolean jsonMimeType
    ) {
        java.util.LinkedHashMap<String, Object> genConfig = new java.util.LinkedHashMap<>();
        genConfig.put("temperature", 0.0);
        genConfig.put("maxOutputTokens", 500);
        if (jsonMimeType) {
            genConfig.put("responseMimeType", "application/json");
            if (candidateModel != null && candidateModel.contains("2.5")) {
                genConfig.put("thinkingConfig", Map.of("thinkingBudget", 0));
            }
        }

        return Map.of(
                "contents", List.of(Map.of(
                        "role", "user",
                        "parts", List.of(
                                Map.of("text", prompt),
                                Map.of("inline_data", Map.of(
                                        "mime_type", contentType,
                                        "data", base64
                                ))
                        )
                )),
                "generationConfig", genConfig
        );
    }

    private VerificationResult unavailableResult(String msg) {
        return new VerificationResult(
                false,
                "UNAVAILABLE",
                null,
                null,
                null,
                false,
                VerificationDocument.AiStatus.UNAVAILABLE,
                msg
        );
    }

    VerificationResult evaluateAiJson(
            VerificationDocument.DocType docType,
            String rawJson,
            String expectedProfileName
    ) {
        try {
            String cleaned = stripJsonFences(rawJson);
            JsonNode node = MAPPER.readTree(cleaned);

            boolean isTargetDoc = node.path("isTargetDocument").asBoolean(false);
            String detectedType = node.path("detectedType").asText("UNKNOWN").trim().toUpperCase(Locale.ROOT);
            String extractedName = textOrNull(node.path("extractedName"));
            String rawAadhaar = textOrNull(node.path("aadhaarNumber"));
            boolean tampered = node.path("isTamperedOrScreenshot").asBoolean(false);
            String reason = textOrNull(node.path("reason"));

            if (tampered) {
                return new VerificationResult(
                        false,
                        detectedType,
                        extractedName,
                        null,
                        null,
                        false,
                        VerificationDocument.AiStatus.SUSPICIOUS,
                        reason != null ? reason : "Document appears edited or is not an original photo. Please upload a clear live photo."
                );
            }

            String expectedTypeName = docType.name();
            if (!isTargetDoc || !expectedTypeName.equals(detectedType)) {
                String friendly = switch (docType) {
                    case AADHAAR_FRONT -> "This image does not look like an Aadhaar Card (front side). Detected: " + friendlyDocLabel(detectedType) + ". Please upload your Aadhaar front photo.";
                    case AADHAAR_BACK -> "This image does not look like an Aadhaar Card (back side with address/QR). Detected: " + friendlyDocLabel(detectedType) + ". Please upload your Aadhaar back photo.";
                    case SELFIE -> "This image does not appear to be a clear live selfie. Detected: " + friendlyDocLabel(detectedType) + ". Please upload a clear photo of your face.";
                };
                return new VerificationResult(
                        false,
                        detectedType,
                        extractedName,
                        null,
                        null,
                        false,
                        VerificationDocument.AiStatus.POTENTIALLY_MANIPULATED,
                        reason != null && !isTargetDoc ? friendly : friendly
                );
            }

            if (docType == VerificationDocument.DocType.AADHAAR_FRONT) {
                String digits = rawAadhaar == null ? "" : rawAadhaar.replaceAll("\\D", "");
                String last4 = digits.length() == 12 ? digits.substring(8) : null;
                String hash = digits.length() == 12 ? sha256Hex(hashSalt + ":" + digits) : null;

                if (digits.length() != 12) {
                    return new VerificationResult(
                            false,
                            detectedType,
                            extractedName,
                            null,
                            null,
                            false,
                            VerificationDocument.AiStatus.POTENTIALLY_MANIPULATED,
                            "Could not read the 12-digit Aadhaar number clearly. Please upload a sharper photo of your Aadhaar front."
                    );
                }

                boolean hasExpectedName = expectedProfileName != null && !expectedProfileName.isBlank();
                if (hasExpectedName) {
                    if (extractedName == null || extractedName.isBlank()) {
                        return new VerificationResult(
                                false,
                                detectedType,
                                null,
                                last4,
                                hash,
                                false,
                                VerificationDocument.AiStatus.POTENTIALLY_MANIPULATED,
                                "Could not read your name clearly on the Aadhaar front. Please upload a clearer photo."
                        );
                    }
                    if (!isNameMatch(expectedProfileName, extractedName)) {
                        return new VerificationResult(
                                false,
                                detectedType,
                                extractedName,
                                last4,
                                hash,
                                false,
                                VerificationDocument.AiStatus.SUSPICIOUS,
                                "Name on Aadhaar (\"" + extractedName + "\") does not match your Raahi profile name (\"" + expectedProfileName + "\"). Please upload your own Aadhaar card."
                        );
                    }
                }

                return new VerificationResult(
                        true,
                        detectedType,
                        extractedName,
                        last4,
                        hash,
                        true,
                        VerificationDocument.AiStatus.LIKELY_UNMODIFIED,
                        "Aadhaar front verified" + (extractedName != null ? " · " + extractedName : "")
                );
            }

            return new VerificationResult(
                    true,
                    detectedType,
                    extractedName,
                    null,
                    null,
                    true,
                    VerificationDocument.AiStatus.LIKELY_UNMODIFIED,
                    docType == VerificationDocument.DocType.AADHAAR_BACK
                            ? "Aadhaar back verified"
                            : "Selfie verified"
            );
        } catch (Exception e) {
            log.warn("Failed to parse Gemini verification JSON: {}", e.getMessage());
            return unavailableResult("AI could not read this document cleanly. Please upload a clearer photo.");
        }
    }

    public static boolean isNameMatch(String profileName, String aadhaarName) {
        if (profileName == null || aadhaarName == null) return false;
        List<String> t1 = tokenizeName(profileName);
        List<String> t2 = tokenizeName(aadhaarName);
        if (t1.isEmpty() || t2.isEmpty()) return false;

        String norm1 = String.join(" ", t1);
        String norm2 = String.join(" ", t2);
        if (norm1.equals(norm2)) return true;
        if (norm1.contains(norm2) || norm2.contains(norm1)) return true;

        Set<String> s1 = new HashSet<>(t1);
        Set<String> s2 = new HashSet<>(t2);
        long matches = s1.stream().filter(s2::contains).count();
        int minSize = Math.min(s1.size(), s2.size());
        if (minSize >= 2 && matches >= minSize) return true;
        if (minSize == 1 && matches == 1 && t1.get(0).length() >= 3) return true;

        int dist = levenshtein(norm1, norm2);
        int maxLen = Math.max(norm1.length(), norm2.length());
        double similarity = maxLen == 0 ? 0.0 : 1.0 - ((double) dist / maxLen);
        return similarity >= 0.78;
    }

    private static List<String> tokenizeName(String raw) {
        String clean = raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z\\s]", " ").trim();
        if (clean.isEmpty()) return List.of();
        List<String> out = new ArrayList<>();
        for (String tok : clean.split("\\s+")) {
            if (!tok.isBlank() && !HONORIFICS.contains(tok)) {
                out.add(tok);
            }
        }
        return out;
    }

    private static int levenshtein(String a, String b) {
        int[][] dp = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) dp[i][0] = i;
        for (int j = 0; j <= b.length(); j++) dp[0][j] = j;
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                dp[i][j] = Math.min(
                        Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                        dp[i - 1][j - 1] + cost
                );
            }
        }
        return dp[a.length()][b.length()];
    }

    private static String buildPrompt(VerificationDocument.DocType docType) {
        return switch (docType) {
            case AADHAAR_FRONT ->
                "Strict KYC check. Is this the FRONT of an Indian Aadhaar Card (UIDAI, photo, name, 12-digit number)? " +
                "Reject selfies, screenshots, other IDs, or non-Aadhaar photos. " +
                "Return JSON: {\"isTargetDocument\":boolean,\"detectedType\":\"AADHAAR_FRONT\"|\"AADHAAR_BACK\"|\"SELFIE\"|\"PAN_CARD\"|\"DRIVING_LICENCE\"|\"OTHER_ID\"|\"RANDOM_PHOTO\"|\"UNREADABLE\",\"extractedName\":string|null,\"aadhaarNumber\":\"12 digits\"|null,\"isTamperedOrScreenshot\":boolean,\"reason\":string}";
            case AADHAAR_BACK ->
                "Strict KYC check. Is this the BACK of an Indian Aadhaar Card (address, QR code)? " +
                "Reject front side, selfies, screenshots, or non-Aadhaar photos. " +
                "Return JSON: {\"isTargetDocument\":boolean,\"detectedType\":\"AADHAAR_BACK\"|\"AADHAAR_FRONT\"|\"SELFIE\"|\"OTHER_ID\"|\"RANDOM_PHOTO\"|\"UNREADABLE\",\"extractedName\":null,\"aadhaarNumber\":null,\"isTamperedOrScreenshot\":boolean,\"reason\":string}";
            case SELFIE ->
                "Strict KYC check. Is this a clear live face selfie of a real person? " +
                "Reject ID cards, cartoons, screens, or obstructed faces. " +
                "Return JSON: {\"isTargetDocument\":boolean,\"detectedType\":\"SELFIE\"|\"AADHAAR_FRONT\"|\"AADHAAR_BACK\"|\"RANDOM_PHOTO\"|\"UNREADABLE\",\"extractedName\":null,\"aadhaarNumber\":null,\"isTamperedOrScreenshot\":boolean,\"reason\":string}";
        };
    }

    private static String extractTextFromGeminiResponse(JsonNode response) {
        if (response == null) return null;
        JsonNode candidates = response.path("candidates");
        if (!candidates.isArray() || candidates.isEmpty()) return null;
        JsonNode parts = candidates.get(0).path("content").path("parts");
        if (!parts.isArray() || parts.isEmpty()) return null;
        StringBuilder sb = new StringBuilder();
        for (JsonNode part : parts) {
            if (part.hasNonNull("text")) {
                sb.append(part.get("text").asText());
            }
        }
        return sb.toString().trim();
    }

    private static String stripJsonFences(String raw) {
        String s = raw.trim();
        if (s.startsWith("```")) {
            int firstNewline = s.indexOf('\n');
            if (firstNewline > 0) s = s.substring(firstNewline + 1);
            if (s.endsWith("```")) s = s.substring(0, s.length() - 3);
        }
        return s.trim();
    }

    private static String textOrNull(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) return null;
        String s = node.asText("").trim();
        return s.isEmpty() || "null".equalsIgnoreCase(s) ? null : s;
    }

    private static String friendlyDocLabel(String detectedType) {
        return switch (detectedType) {
            case "AADHAAR_FRONT" -> "Aadhaar Front";
            case "AADHAAR_BACK" -> "Aadhaar Back";
            case "SELFIE" -> "Selfie / Face Photo";
            case "PAN_CARD" -> "PAN Card";
            case "DRIVING_LICENCE" -> "Driving Licence";
            case "OTHER_ID" -> "Another ID Card";
            case "UNREADABLE" -> "Unreadable / Blurry Image";
            default -> "Non-Aadhaar Image";
        };
    }

    public static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
