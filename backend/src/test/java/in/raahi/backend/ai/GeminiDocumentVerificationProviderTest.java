package in.raahi.backend.ai;

import in.raahi.backend.entity.VerificationDocument;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class GeminiDocumentVerificationProviderTest {

    private final GeminiDocumentVerificationProvider provider = new GeminiDocumentVerificationProvider(
            "test-api-key",
            "gemini-1.5-flash",
            "v1beta",
            "https://generativelanguage.googleapis.com",
            "unit-test-salt",
            mock(RestTemplate.class)
    );

    @Test
    void rejectsNonAadhaarImage() {
        String aiJson = """
            {
              "isTargetDocument": false,
              "detectedType": "RANDOM_PHOTO",
              "extractedName": null,
              "aadhaarNumber": null,
              "isTamperedOrScreenshot": false,
              "reason": "Image shows a motorcycle parked on a road, not an Aadhaar card"
            }
            """;

        var res = provider.evaluateAiJson(VerificationDocument.DocType.AADHAAR_FRONT, aiJson, "Harpreet Singh");
        assertFalse(res.valid());
        assertEquals("RANDOM_PHOTO", res.detectedDocument());
        assertTrue(res.message().contains("does not look like an Aadhaar Card"));
    }

    @Test
    void rejectsNameMismatchOnAadhaarFront() {
        String aiJson = """
            {
              "isTargetDocument": true,
              "detectedType": "AADHAAR_FRONT",
              "extractedName": "Rajesh Kumar",
              "aadhaarNumber": "123456789012",
              "isTamperedOrScreenshot": false,
              "reason": "Valid Aadhaar card front"
            }
            """;

        var res = provider.evaluateAiJson(VerificationDocument.DocType.AADHAAR_FRONT, aiJson, "Harpreet Singh");
        assertFalse(res.valid());
        assertFalse(res.nameMatches());
        assertEquals(VerificationDocument.AiStatus.SUSPICIOUS, res.aiStatus());
        assertTrue(res.message().contains("does not match"));
    }

    @Test
    void acceptsValidAadhaarFrontWithMatchingNameAndGeneratesHash() {
        String aiJson = """
            ```json
            {
              "isTargetDocument": true,
              "detectedType": "AADHAAR_FRONT",
              "extractedName": "Harpreet Singh Gill",
              "aadhaarNumber": "1234 5678 9012",
              "isTamperedOrScreenshot": false,
              "reason": "Clear Aadhaar front card"
            }
            ```
            """;

        var res = provider.evaluateAiJson(VerificationDocument.DocType.AADHAAR_FRONT, aiJson, "Harpreet Singh");
        assertTrue(res.valid());
        assertTrue(res.nameMatches());
        assertEquals("9012", res.aadhaarLast4());
        assertNotNull(res.aadhaarHash());
        assertEquals(64, res.aadhaarHash().length());
        assertEquals(VerificationDocument.AiStatus.LIKELY_UNMODIFIED, res.aiStatus());
    }

    @Test
    void rejectsFrontUploadedIntoBackSlot() {
        String aiJson = """
            {
              "isTargetDocument": false,
              "detectedType": "AADHAAR_FRONT",
              "extractedName": "Harpreet Singh",
              "aadhaarNumber": "123456789012",
              "isTamperedOrScreenshot": false,
              "reason": "This is front side, not back side"
            }
            """;

        var res = provider.evaluateAiJson(VerificationDocument.DocType.AADHAAR_BACK, aiJson, "Harpreet Singh");
        assertFalse(res.valid());
        assertTrue(res.message().contains("back side"));
    }

    @Test
    void rejectsWhenApiKeyIsNotConfigured() {
        var unconfigured = new GeminiDocumentVerificationProvider(
                "",
                "gemini-1.5-flash",
                "v1beta",
                "https://generativelanguage.googleapis.com",
                "salt",
                mock(RestTemplate.class)
        );
        var res = unconfigured.verifyDocument(
                VerificationDocument.DocType.AADHAAR_FRONT,
                new byte[]{1, 2, 3},
                "image/jpeg",
                "Harpreet Singh"
        );
        assertFalse(res.valid());
        assertEquals(VerificationDocument.AiStatus.UNAVAILABLE, res.aiStatus());
    }
}
