package in.raahi.backend.ai;

import in.raahi.backend.entity.VerificationDocument;

/**
 * Verifies uploaded KYC images (Aadhaar front, Aadhaar back, Selfie) using AI Vision:
 * 1) Confirms the image actually matches the requested document type (rejects random/wrong photos)
 * 2) Extracts name & Aadhaar number from Aadhaar front and checks name consistency against profile
 * 3) Returns a salted SHA-256 hash of the Aadhaar number so duplicate accounts cannot reuse one Aadhaar.
 */
public interface DocumentVerificationProvider {

    VerificationResult verifyDocument(
            VerificationDocument.DocType docType,
            byte[] imageBytes,
            String contentType,
            String expectedProfileName
    );

    record VerificationResult(
            boolean valid,
            String detectedDocument,
            String extractedName,
            String aadhaarLast4,
            String aadhaarHash,
            boolean nameMatches,
            VerificationDocument.AiStatus aiStatus,
            String message
    ) {}
}
