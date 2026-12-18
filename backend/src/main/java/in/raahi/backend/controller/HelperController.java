package in.raahi.backend.controller;

import in.raahi.backend.ai.AiTamperScreeningProvider;
import in.raahi.backend.ai.DocumentVerificationProvider;
import in.raahi.backend.dto.ApiResponse;
import in.raahi.backend.dto.HelperDtos.*;
import in.raahi.backend.entity.HelperApplication;
import in.raahi.backend.entity.MechanicProfile;
import in.raahi.backend.entity.User;
import in.raahi.backend.entity.VerificationDocument;
import in.raahi.backend.exception.ApiException;
import in.raahi.backend.repository.HelperApplicationRepository;
import in.raahi.backend.repository.MechanicProfileRepository;
import in.raahi.backend.repository.UserRepository;
import in.raahi.backend.repository.VerificationDocumentRepository;
import in.raahi.backend.security.AuthenticatedUser;
import in.raahi.backend.security.RateLimiter;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
public class HelperController {

    private static final long MAX_DOC_BYTES = 8 * 1024 * 1024; // 8MB per image

    private final HelperApplicationRepository applicationRepository;
    private final VerificationDocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final MechanicProfileRepository mechanicProfileRepository;
    private final AiTamperScreeningProvider aiTamperScreeningProvider;
    private final RateLimiter rateLimiter;
    private final in.raahi.backend.service.AuditService audit;
    private final in.raahi.backend.service.AdminGuard adminGuard;
    private final DocumentVerificationProvider documentVerificationProvider;
    @org.springframework.beans.factory.annotation.Value("${raahi.jwt.secret:raahi-preview-default-secret}")
    private String previewSigningSecret = "raahi-preview-default-secret";

    @org.springframework.beans.factory.annotation.Autowired
    public HelperController(HelperApplicationRepository applicationRepository,
                             VerificationDocumentRepository documentRepository,
                             UserRepository userRepository,
                             MechanicProfileRepository mechanicProfileRepository,
                             AiTamperScreeningProvider aiTamperScreeningProvider,
                             RateLimiter rateLimiter,
                             in.raahi.backend.service.AuditService audit,
                             in.raahi.backend.service.AdminGuard adminGuard,
                             DocumentVerificationProvider documentVerificationProvider) {
        this.applicationRepository = applicationRepository;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.mechanicProfileRepository = mechanicProfileRepository;
        this.aiTamperScreeningProvider = aiTamperScreeningProvider;
        this.rateLimiter = rateLimiter;
        this.audit = audit;
        this.adminGuard = adminGuard;
        this.documentVerificationProvider = documentVerificationProvider;
    }

    public HelperController(HelperApplicationRepository applicationRepository,
                             VerificationDocumentRepository documentRepository,
                             UserRepository userRepository,
                             MechanicProfileRepository mechanicProfileRepository,
                             AiTamperScreeningProvider aiTamperScreeningProvider,
                             RateLimiter rateLimiter,
                             in.raahi.backend.service.AuditService audit,
                             in.raahi.backend.service.AdminGuard adminGuard) {
        this(applicationRepository, documentRepository, userRepository, mechanicProfileRepository,
                aiTamperScreeningProvider, rateLimiter, audit, adminGuard, null);
    }

    // ---- Applicant-facing ----

    @PostMapping(value = "/api/v1/helper/documents/verify-preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<DocumentPreviewResponse> verifyDocumentPreview(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam("docType") String docTypeRaw,
            @RequestParam("file") MultipartFile file
    ) throws IOException {
        if (!rateLimiter.allow("helper:verify-doc:" + principal.userId(), 20, Duration.ofMinutes(10))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "Too many verification checks. Please wait.");
        }
        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found"));

        VerificationDocument.DocType docType;
        try {
            docType = VerificationDocument.DocType.valueOf(docTypeRaw.trim().toUpperCase());
        } catch (Exception e) {
            throw ApiException.badRequest("INVALID_DOC_TYPE", "docType must be AADHAAR_FRONT, AADHAAR_BACK, or SELFIE");
        }
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("MISSING_DOCUMENT", docType + " is required");
        }
        if (file.getSize() > MAX_DOC_BYTES) {
            throw ApiException.badRequest("DOCUMENT_TOO_LARGE", docType + " exceeds the 8MB limit");
        }
        byte[] bytes = file.getBytes();
        String mime = detectAndValidateMimeType(docType, bytes);

        DocumentVerificationProvider.VerificationResult result = verifyWithAiOrThrow(user, docType, bytes, mime);

        DocumentPreviewResponse res = new DocumentPreviewResponse();
        res.valid = result.valid();
        res.docType = docType.name();
        res.detectedDocument = result.detectedDocument();
        res.extractedName = result.extractedName();
        res.aadhaarLast4 = result.aadhaarLast4();
        res.nameMatches = result.nameMatches();
        res.message = result.message();
        res.previewToken = issuePreviewToken(user.getId(), docType, bytes, result);
        return ApiResponse.ok(res);
    }

    public ApiResponse<HelperApplicationDto> apply(
            AuthenticatedUser principal,
            String email,
            Integer experienceYears,
            String serviceArea,
            String services,
            String equipment,
            String vehicleType,
            String vehicleBrand,
            String vehicleModel,
            String vehicleVariant,
            String vehicleReg,
            Integer serviceRadiusKm,
            String payoutUpi,
            String payoutHolder,
            String payoutBankAcct,
            String payoutIfsc,
            MultipartFile aadhaarFront,
            MultipartFile aadhaarBack,
            MultipartFile selfie
    ) throws IOException {
        return apply(principal, email, experienceYears, serviceArea, services, equipment,
                vehicleType, vehicleBrand, vehicleModel, vehicleVariant, vehicleReg,
                serviceRadiusKm, payoutUpi, payoutHolder, payoutBankAcct, payoutIfsc,
                null, null, null, aadhaarFront, aadhaarBack, selfie);
    }

    @PostMapping(value = "/api/v1/helper/apply", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public ApiResponse<HelperApplicationDto> apply(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) Integer experienceYears,
            @RequestParam(required = false) String serviceArea,
            @RequestParam(required = false) String services,
            @RequestParam(required = false) String equipment,
            @RequestParam(required = false) String vehicleType,
            @RequestParam(required = false) String vehicleBrand,
            @RequestParam(required = false) String vehicleModel,
            @RequestParam(required = false) String vehicleVariant,
            @RequestParam(required = false) String vehicleReg,
            @RequestParam(required = false) Integer serviceRadiusKm,
            @RequestParam(required = false) String payoutUpi,
            @RequestParam(required = false) String payoutHolder,
            @RequestParam(required = false) String payoutBankAcct,
            @RequestParam(required = false) String payoutIfsc,
            @RequestParam(required = false) String aadhaarFrontToken,
            @RequestParam(required = false) String aadhaarBackToken,
            @RequestParam(required = false) String selfieToken,
            @RequestParam("aadhaarFront") MultipartFile aadhaarFront,
            @RequestParam("aadhaarBack") MultipartFile aadhaarBack,
            @RequestParam("selfie") MultipartFile selfie
    ) throws IOException {
        String rateLimitKey = "helper:apply:" + principal.userId();
        if (!rateLimiter.allow(rateLimitKey, 5, Duration.ofHours(1))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "Too many application attempts. Please wait.");
        }

        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found"));

        if (user.getPhone() == null || user.getPhone().isBlank()) {
            throw ApiException.badRequest("PHONE_NOT_VERIFIED", "Phone must be verified before submitting helper application");
        }

        if (applicationRepository.findByUserId(user.getId())
                .filter(a -> a.getStatus() == HelperApplication.Status.PENDING).isPresent()) {
            throw ApiException.conflict("APPLICATION_PENDING", "You already have an application under review");
        }

        applicationRepository.findByUserId(user.getId()).ifPresent(a -> {
            if (a.getStatus() == HelperApplication.Status.APPROVED) {
                throw ApiException.conflict("ALREADY_APPROVED", "You are already an approved helper");
            }
            if (a.getStatus() == HelperApplication.Status.SUSPENDED) {
                throw ApiException.forbidden("HELPER_SUSPENDED", "Your helper account is suspended. Contact support.");
            }
        });
        String normServices = validateOnboarding(experienceYears, serviceArea, services, vehicleType, vehicleBrand,
                vehicleModel, vehicleReg, serviceRadiusKm, payoutUpi, payoutBankAcct, payoutIfsc, payoutHolder);
        HelperApplication application = applicationRepository.findByUserId(user.getId()).orElseGet(HelperApplication::new);
        application.setUser(user);
        application.setEmail(email);
        application.setExperienceYears(experienceYears);
        application.setServiceArea(serviceArea.trim());
        application.setServices(normServices);
        application.setEquipment(equipment == null ? null : equipment.trim());
        application.setVehicleType(vehicleType.trim());
        application.setVehicleBrand(vehicleBrand.trim());
        application.setVehicleModel(vehicleModel.trim());
        application.setVehicleVariant(vehicleVariant == null ? null : vehicleVariant.trim());
        application.setVehicleReg(vehicleReg.trim().toUpperCase());
        application.setServiceRadiusKm(serviceRadiusKm);
        application.setPayoutUpi(payoutUpi == null || payoutUpi.isBlank() ? null : payoutUpi.trim());
        application.setPayoutHolder(payoutHolder == null ? null : payoutHolder.trim());
        application.setPayoutBankAcct(payoutBankAcct == null || payoutBankAcct.isBlank() ? null : payoutBankAcct.trim());
        application.setPayoutIfsc(payoutIfsc == null || payoutIfsc.isBlank() ? null : payoutIfsc.trim().toUpperCase());
        application.setSuspensionReason(null);
        application.setStatus(HelperApplication.Status.PENDING);
        application.setRejectionReason(null);
        application.setReviewedAt(null);
        application.setReviewedBy(null);

        VerifiedDoc frontVerified = storeAndVerifyDocument(user, VerificationDocument.DocType.AADHAAR_FRONT, aadhaarFront, aadhaarFrontToken);
        VerifiedDoc backVerified = storeAndVerifyDocument(user, VerificationDocument.DocType.AADHAAR_BACK, aadhaarBack, aadhaarBackToken);
        application.setAadhaarFront(frontVerified.doc());
        application.setAadhaarBack(backVerified.doc());
        if (frontVerified.aadhaarHash() != null) {
            application.setAadhaarHash(frontVerified.aadhaarHash());
        }
        if (selfie != null && !selfie.isEmpty()) {
            VerifiedDoc selfieSaved = storeSelfieWithoutAi(user, selfie);
            application.setSelfie(selfieSaved.doc());
        }

        application = applicationRepository.save(application);
        return ApiResponse.ok(toDto(application, false));
    }

    @GetMapping("/api/v1/helper/application/me")
    @Transactional(readOnly = true)
    public ApiResponse<HelperApplicationDto> myApplication(@AuthenticationPrincipal AuthenticatedUser principal) {
        HelperApplication application = applicationRepository.findByUserId(principal.userId())
                .orElseThrow(() -> ApiException.notFound("NO_APPLICATION", "No application submitted yet"));
        return ApiResponse.ok(toDto(application, false));
    }

    // Serves the raw image bytes for one document. Authorized only to the document's owner
    // or an ADMIN reviewing the application — never any other authenticated user.
    @GetMapping("/api/v1/helper/documents/{docId}")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> getDocument(@AuthenticationPrincipal AuthenticatedUser principal, @PathVariable UUID docId) {
        String rateLimitKey = "helper:doc:view:" + principal.userId();
        if (!rateLimiter.allow(rateLimitKey, 30, Duration.ofMinutes(1))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "Too many document download requests. Please wait.");
        }

        VerificationDocument doc = documentRepository.findByIdWithUser(docId)
                .orElseThrow(() -> ApiException.notFound("DOC_NOT_FOUND", "Document not found"));

        boolean isOwner = doc.getUser().getId().equals(principal.userId());
        boolean isAdmin = false;
        try {
            User admin = adminGuard.require(principal);
            isAdmin = (admin != null && admin.getRole() == User.Role.ADMIN && admin.getStatus() == User.Status.ACTIVE);
        } catch (Exception ignored) {
            // Not an active admin
        }

        if (!isOwner && !isAdmin) {
            throw ApiException.forbidden("FORBIDDEN", "Not authorized to view this document");
        }

        String docTypeName = doc.getDocType() != null ? doc.getDocType().name().toLowerCase() : "document";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(doc.getContentType()))
                .header(HttpHeaders.CACHE_CONTROL, "no-store, no-cache, must-revalidate, max-age=0")
                .header(HttpHeaders.PRAGMA, "no-cache")
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", "default-src 'none'")
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + docTypeName + "_" + doc.getId() + "\"")
                .body(doc.getContent());
    }

    // Admin-specific document viewing endpoint with database-backed admin verification
    @GetMapping("/api/v1/admin/documents/{docId}")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> getAdminDocument(@AuthenticationPrincipal AuthenticatedUser principal, @PathVariable UUID docId) {
        adminGuard.require(principal);
        String rateLimitKey = "admin:doc:view:" + principal.userId();
        if (!rateLimiter.allow(rateLimitKey, 60, Duration.ofMinutes(1))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "Too many document download requests");
        }

        VerificationDocument doc = documentRepository.findById(docId)
                .orElseThrow(() -> ApiException.notFound("DOC_NOT_FOUND", "Document not found"));

        String docTypeName = doc.getDocType() != null ? doc.getDocType().name().toLowerCase() : "document";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(doc.getContentType()))
                .header(HttpHeaders.CACHE_CONTROL, "no-store, no-cache, must-revalidate, max-age=0")
                .header(HttpHeaders.PRAGMA, "no-cache")
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", "default-src 'none'")
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + docTypeName + "_" + doc.getId() + "\"")
                .body(doc.getContent());
    }

    // ---- Admin-facing ----

    @GetMapping("/api/v1/admin/helper-applications")
    @Transactional(readOnly = true)
    public ApiResponse<List<HelperApplicationDto>> queue(@AuthenticationPrincipal AuthenticatedUser principal) {
        adminGuard.require(principal);
        List<HelperApplication> pending = applicationRepository.findByStatusOrderBySubmittedAtAsc(HelperApplication.Status.PENDING);
        return ApiResponse.ok(pending.stream().map(a -> toDto(a, true)).collect(Collectors.toList()));
    }

    @GetMapping("/api/v1/admin/helper-applications/{id}")
    @Transactional(readOnly = true)
    public ApiResponse<HelperApplicationDto> getForReview(@AuthenticationPrincipal AuthenticatedUser principal, @PathVariable UUID id) {
        adminGuard.require(principal);
        HelperApplication application = applicationRepository.findByIdWithDetails(id)
                .orElseThrow(() -> ApiException.notFound("APPLICATION_NOT_FOUND", "Application not found"));
        return ApiResponse.ok(toDto(application, true));
    }

    @PostMapping("/api/v1/admin/helper-applications/{id}/approve")
    @Transactional
    public ApiResponse<HelperApplicationDto> approve(@AuthenticationPrincipal AuthenticatedUser principal, @PathVariable UUID id) {
        User admin = adminGuard.require(principal);
        String rateLimitKey = "admin:review:" + principal.userId();
        if (!rateLimiter.allow(rateLimitKey, 60, Duration.ofMinutes(1))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "Too many review requests");
        }

        HelperApplication application = applicationRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("APPLICATION_NOT_FOUND", "Application not found"));
        if (application.getStatus() != HelperApplication.Status.PENDING) {
            throw ApiException.conflict("ALREADY_REVIEWED", "This application was already reviewed");
        }

        User user = application.getUser();
        if (user.getPhone() == null || user.getPhone().isBlank()) {
            throw ApiException.badRequest("PHONE_NOT_VERIFIED", "Applicant phone must be verified before approval");
        }
        if (application.getAadhaarFront() == null || application.getAadhaarBack() == null) {
            throw ApiException.badRequest("DOCUMENTS_INCOMPLETE", "Both Aadhaar front and back documents are required");
        }

        boolean hasSuspiciousDoc = (application.getAadhaarFront() != null && application.getAadhaarFront().getAiStatus() == VerificationDocument.AiStatus.SUSPICIOUS)
                || (application.getAadhaarBack() != null && application.getAadhaarBack().getAiStatus() == VerificationDocument.AiStatus.SUSPICIOUS);
        if (hasSuspiciousDoc) {
            throw ApiException.badRequest("UNRESOLVED_DOCUMENT_RISK", "Application has high-risk document tampering signals and cannot be approved");
        }

        application.setStatus(HelperApplication.Status.APPROVED);
        application.setReviewedAt(Instant.now());
        application.setReviewedBy(admin);
        applicationRepository.save(application);

        user.setRole(User.Role.HELPER);
        user.setVerified(true);
        userRepository.save(user);

        // Synchronize MechanicProfile so approved helper immediately appears in nearby discovery
        MechanicProfile profile = mechanicProfileRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    MechanicProfile mp = new MechanicProfile();
                    mp.setUser(user);
                    return mp;
                });
        profile.setVerificationStatus(MechanicProfile.VerificationStatus.APPROVED);
        profile.setAvailable(true);
        mechanicProfileRepository.save(profile);

        audit.log(admin.getId(), "ADMIN", "HELPER_APPROVED", "HELPER_APPLICATION", id.toString(), "Approved helper application");

        return ApiResponse.ok(toDto(application, true));
    }

    @PostMapping("/api/v1/admin/helper-applications/{id}/reject")
    @Transactional
    public ApiResponse<HelperApplicationDto> reject(@AuthenticationPrincipal AuthenticatedUser principal,
                                                      @PathVariable UUID id, @Valid @RequestBody RejectRequest req) {
        User admin = adminGuard.require(principal);
        if (req.reason == null || req.reason.trim().isBlank()) {
            throw ApiException.badRequest("REJECTION_REASON_REQUIRED", "Rejection reason is mandatory");
        }

        String rateLimitKey = "admin:review:" + principal.userId();
        if (!rateLimiter.allow(rateLimitKey, 60, Duration.ofMinutes(1))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "Too many review requests");
        }

        HelperApplication application = applicationRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("APPLICATION_NOT_FOUND", "Application not found"));
        if (application.getStatus() != HelperApplication.Status.PENDING) {
            throw ApiException.conflict("ALREADY_REVIEWED", "This application was already reviewed");
        }

        application.setStatus(HelperApplication.Status.REJECTED);
        application.setRejectionReason(req.reason.trim());
        application.setReviewedAt(Instant.now());
        application.setReviewedBy(admin);
        applicationRepository.save(application);

        // If a profile exists, ensure it is marked REJECTED and unavailable
        mechanicProfileRepository.findByUserId(application.getUser().getId()).ifPresent(p -> {
            p.setVerificationStatus(MechanicProfile.VerificationStatus.REJECTED);
            p.setAvailable(false);
            mechanicProfileRepository.save(p);
        });

        audit.log(admin.getId(), "ADMIN", "HELPER_REJECTED", "HELPER_APPLICATION", id.toString(), req.reason.trim());

        return ApiResponse.ok(toDto(application, true));
    }

    @PostMapping("/api/v1/admin/helper-applications/{id}/request-resubmission")
    @Transactional
    public ApiResponse<HelperApplicationDto> requestResubmission(@AuthenticationPrincipal AuthenticatedUser principal,
                                                                  @PathVariable UUID id, @Valid @RequestBody RejectRequest req) {
        User admin = adminGuard.require(principal);
        if (req.reason == null || req.reason.trim().isBlank()) {
            throw ApiException.badRequest("REJECTION_REASON_REQUIRED", "Resubmission reason is mandatory");
        }

        String rateLimitKey = "admin:review:" + principal.userId();
        if (!rateLimiter.allow(rateLimitKey, 60, Duration.ofMinutes(1))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "Too many review requests");
        }

        HelperApplication application = applicationRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("APPLICATION_NOT_FOUND", "Application not found"));
        if (application.getStatus() != HelperApplication.Status.PENDING) {
            throw ApiException.conflict("ALREADY_REVIEWED", "This application was already reviewed");
        }

        String resubmissionReason = "Resubmission requested: " + req.reason.trim();
        application.setStatus(HelperApplication.Status.REJECTED);
        application.setRejectionReason(resubmissionReason);
        application.setReviewedAt(Instant.now());
        application.setReviewedBy(admin);
        applicationRepository.save(application);

        mechanicProfileRepository.findByUserId(application.getUser().getId()).ifPresent(p -> {
            p.setVerificationStatus(MechanicProfile.VerificationStatus.REJECTED);
            p.setAvailable(false);
            mechanicProfileRepository.save(p);
        });

        audit.log(admin.getId(), "ADMIN", "HELPER_RESUBMISSION_REQUESTED", "HELPER_APPLICATION", id.toString(), req.reason.trim());

        return ApiResponse.ok(toDto(application, true));
    }

    private static final java.util.regex.Pattern REG = java.util.regex.Pattern.compile("^[A-Za-z]{2}[0-9]{1,2}[A-Za-z]{0,3}[0-9]{4}$");
    private static final java.util.regex.Pattern UPI = java.util.regex.Pattern.compile("^[A-Za-z0-9._-]{2,}@[A-Za-z]{2,}$");
    private static final java.util.regex.Pattern IFSC = java.util.regex.Pattern.compile("^[A-Za-z]{4}0[A-Za-z0-9]{6}$");
    private static final java.util.regex.Pattern SERVICE = java.util.regex.Pattern.compile("^[A-Z_]{2,30}$");

    /** Server-side validation of the onboarding form; returns the normalized services list. */
    private String validateOnboarding(Integer experienceYears, String serviceArea, String services, String vehicleType,
                                      String vehicleBrand, String vehicleModel, String vehicleReg, Integer radiusKm,
                                      String upi, String bankAcct, String ifsc, String holder) {
        if (experienceYears == null || experienceYears < 0 || experienceYears > 60) {
            throw ApiException.badRequest("INVALID_EXPERIENCE", "Experience must be between 0 and 60 years");
        }
        if (serviceArea == null || serviceArea.isBlank() || serviceArea.length() > 120) {
            throw ApiException.badRequest("INVALID_SERVICE_AREA", "Service area is required");
        }
        if (services == null || services.isBlank()) {
            throw ApiException.badRequest("INVALID_SERVICES", "Select at least one service");
        }
        java.util.List<String> list = java.util.Arrays.stream(services.split(","))
                .map(x -> x.trim().toUpperCase()).filter(x -> !x.isEmpty()).distinct().collect(Collectors.toList());
        if (list.isEmpty() || list.size() > 10 || list.stream().anyMatch(x -> !SERVICE.matcher(x).matches())) {
            throw ApiException.badRequest("INVALID_SERVICES", "Select between 1 and 10 valid services");
        }
        if (vehicleType == null || vehicleType.isBlank() || vehicleBrand == null || vehicleBrand.isBlank()
                || vehicleModel == null || vehicleModel.isBlank()) {
            throw ApiException.badRequest("INVALID_VEHICLE", "Service vehicle type, brand and model are required");
        }
        if (vehicleType.length() > 30 || vehicleBrand.length() > 60 || vehicleModel.length() > 60) {
            throw ApiException.badRequest("INVALID_VEHICLE", "Vehicle details are too long");
        }
        if (vehicleReg == null || !REG.matcher(vehicleReg.trim().replace(" ", "")).matches()) {
            throw ApiException.badRequest("INVALID_VEHICLE_REG", "Enter a valid vehicle registration number");
        }
        if (radiusKm == null || radiusKm < 1 || radiusKm > 100) {
            throw ApiException.badRequest("INVALID_RADIUS", "Service radius must be between 1 and 100 km");
        }
        boolean hasUpi = upi != null && !upi.isBlank();
        boolean hasBank = bankAcct != null && !bankAcct.isBlank();
        if (!hasUpi && !hasBank) {
            throw ApiException.badRequest("INVALID_PAYOUT", "Add a UPI ID or bank account");
        }
        if (hasUpi && !UPI.matcher(upi.trim()).matches()) {
            throw ApiException.badRequest("INVALID_UPI", "Enter a valid UPI ID");
        }
        if (hasBank) {
            if (!bankAcct.trim().matches("^[0-9]{9,18}$")) {
                throw ApiException.badRequest("INVALID_BANK_ACCOUNT", "Enter a valid bank account number");
            }
            if (ifsc == null || !IFSC.matcher(ifsc.trim()).matches()) {
                throw ApiException.badRequest("INVALID_IFSC", "Enter a valid IFSC code");
            }
            if (holder == null || holder.isBlank() || holder.length() > 100) {
                throw ApiException.badRequest("INVALID_HOLDER", "Account holder name is required");
            }
        }
        return String.join(",", list);
    }

    private record VerifiedDoc(VerificationDocument doc, String aadhaarHash) {}

    private DocumentVerificationProvider.VerificationResult verifyWithAiOrThrow(
            User user,
            VerificationDocument.DocType type,
            byte[] bytes,
            String mime
    ) {
        if (documentVerificationProvider == null) {
            AiTamperScreeningProvider.ScreeningResult screening = aiTamperScreeningProvider.screen(bytes, mime);
            return new DocumentVerificationProvider.VerificationResult(
                    true, type.name(), user.getName(), null, null, true, screening.status(), screening.note()
            );
        }

        DocumentVerificationProvider.VerificationResult result =
                documentVerificationProvider.verifyDocument(type, bytes, mime, user.getName());
        if (result == null) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_VERIFICATION_UNAVAILABLE",
                    "AI document verification returned no result. Please try again.");
        }

        if (!result.valid()) {
            if (result.aiStatus() == VerificationDocument.AiStatus.UNAVAILABLE) {
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_VERIFICATION_UNAVAILABLE", result.message());
            }
            if (type == VerificationDocument.DocType.AADHAAR_FRONT
                    && !result.nameMatches()
                    && result.extractedName() != null
                    && user.getName() != null
                    && !user.getName().isBlank()) {
                throw ApiException.badRequest("AADHAAR_NAME_MISMATCH", result.message());
            }
            throw ApiException.badRequest("INVALID_AADHAAR_DOCUMENT", result.message());
        }

        if (type == VerificationDocument.DocType.AADHAAR_FRONT && result.aadhaarHash() != null) {
            if (applicationRepository.existsByAadhaarHashAndUserIdNot(result.aadhaarHash(), user.getId())) {
                throw ApiException.conflict(
                        "DUPLICATE_AADHAAR",
                        "This Aadhaar card is already linked to another Raahi account. One person cannot create two accounts."
                );
            }
        }
        return result;
    }

    private VerifiedDoc storeSelfieWithoutAi(User user, MultipartFile file) throws IOException {
        if (file.getSize() > MAX_DOC_BYTES) {
            throw ApiException.badRequest("DOCUMENT_TOO_LARGE", "SELFIE exceeds the 8MB limit");
        }
        byte[] bytes = file.getBytes();
        String validatedContentType = detectAndValidateMimeType(VerificationDocument.DocType.SELFIE, bytes);
        VerificationDocument doc = new VerificationDocument();
        doc.setUser(user);
        doc.setDocType(VerificationDocument.DocType.SELFIE);
        doc.setContent(bytes);
        doc.setContentType(validatedContentType);
        doc.setAiStatus(VerificationDocument.AiStatus.LIKELY_UNMODIFIED);
        doc.setAiNote("Live camera selfie");
        return new VerifiedDoc(documentRepository.save(doc), null);
    }

    private VerifiedDoc storeAndVerifyDocument(
            User user,
            VerificationDocument.DocType type,
            MultipartFile file,
            String previewToken
    ) throws IOException {
        if (file.isEmpty()) {
            throw ApiException.badRequest("MISSING_DOCUMENT", type + " is required");
        }
        if (file.getSize() > MAX_DOC_BYTES) {
            throw ApiException.badRequest("DOCUMENT_TOO_LARGE", type + " exceeds the 8MB limit");
        }

        byte[] bytes = file.getBytes();
        String validatedContentType = detectAndValidateMimeType(type, bytes);
        DocumentVerificationProvider.VerificationResult aiResult = verifyPreviewToken(user, type, bytes, previewToken);
        if (aiResult == null) {
            aiResult = verifyWithAiOrThrow(user, type, bytes, validatedContentType);
        } else if (type == VerificationDocument.DocType.AADHAAR_FRONT && aiResult.aadhaarHash() != null) {
            if (applicationRepository.existsByAadhaarHashAndUserIdNot(aiResult.aadhaarHash(), user.getId())) {
                throw ApiException.conflict(
                        "DUPLICATE_AADHAAR",
                        "This Aadhaar card is already linked to another Raahi account. One person cannot create two accounts."
                );
            }
        }

        VerificationDocument doc = new VerificationDocument();
        doc.setUser(user);
        doc.setDocType(type);
        doc.setContent(bytes);
        doc.setContentType(validatedContentType);
        doc.setAiStatus(aiResult.aiStatus());
        doc.setAiNote(aiResult.message());
        return new VerifiedDoc(documentRepository.save(doc), aiResult.aadhaarHash());
    }

    private String issuePreviewToken(
            UUID userId,
            VerificationDocument.DocType docType,
            byte[] bytes,
            DocumentVerificationProvider.VerificationResult result
    ) {
        try {
            String imgHash = in.raahi.backend.ai.GeminiDocumentVerificationProvider.sha256Hex(
                    java.util.Base64.getEncoder().encodeToString(bytes)
            );
            long exp = Instant.now().plusSeconds(1800).toEpochMilli();
            String aadhaarHash = result.aadhaarHash() == null ? "" : result.aadhaarHash();
            String aiStatus = result.aiStatus() == null ? "LIKELY_UNMODIFIED" : result.aiStatus().name();
            String payload = userId + "|" + docType.name() + "|" + imgHash + "|" + aadhaarHash + "|" + aiStatus + "|" + exp;
            String sig = hmacSha256Hex(payload);
            return java.util.Base64.getUrlEncoder().withoutPadding()
                    .encodeToString((payload + "|" + sig).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception e) {
            return null;
        }
    }

    private DocumentVerificationProvider.VerificationResult verifyPreviewToken(
            User user,
            VerificationDocument.DocType docType,
            byte[] bytes,
            String token
    ) {
        if (token == null || token.isBlank()) return null;
        try {
            String decoded = new String(java.util.Base64.getUrlDecoder().decode(token.trim()), java.nio.charset.StandardCharsets.UTF_8);
            String[] parts = decoded.split("\\|", -1);
            if (parts.length != 7) return null;
            if (!user.getId().toString().equals(parts[0])) return null;
            if (!docType.name().equals(parts[1])) return null;
            String expectedImgHash = in.raahi.backend.ai.GeminiDocumentVerificationProvider.sha256Hex(
                    java.util.Base64.getEncoder().encodeToString(bytes)
            );
            if (!java.security.MessageDigest.isEqual(
                    expectedImgHash.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                    parts[2].getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
                return null;
            }
            long exp = Long.parseLong(parts[5]);
            if (Instant.now().toEpochMilli() > exp) return null;
            String payload = parts[0] + "|" + parts[1] + "|" + parts[2] + "|" + parts[3] + "|" + parts[4] + "|" + parts[5];
            String expectedSig = hmacSha256Hex(payload);
            if (!java.security.MessageDigest.isEqual(
                    expectedSig.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                    parts[6].getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
                return null;
            }
            String aadhaarHash = parts[3].isBlank() ? null : parts[3];
            VerificationDocument.AiStatus status = VerificationDocument.AiStatus.valueOf(parts[4]);
            return new DocumentVerificationProvider.VerificationResult(
                    true, docType.name(), user.getName(), null, aadhaarHash, true, status, "Pre-verified by AI"
            );
        } catch (Exception e) {
            return null;
        }
    }

    private String hmacSha256Hex(String payload) throws Exception {
        String key = (previewSigningSecret == null || previewSigningSecret.isBlank())
                ? "raahi-preview-default-secret"
                : previewSigningSecret;
        javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
        mac.init(new javax.crypto.spec.SecretKeySpec(key.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] raw = mac.doFinal(payload.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder(raw.length * 2);
        for (byte b : raw) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private String detectAndValidateMimeType(VerificationDocument.DocType type, byte[] bytes) {
        if (bytes == null || bytes.length < 100) {
            throw ApiException.badRequest("INVALID_DOCUMENT_CONTENT", "Uploaded file is too small or corrupted (minimum 100 bytes required)");
        }
        // JPEG magic bytes: FF D8 FF
        if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        // PNG magic bytes: 89 50 4E 47 (0x89 'P' 'N' 'G')
        if ((bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47) {
            return "image/png";
        }
        // WebP magic bytes: RIFF ... WEBP
        if (bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "image/webp";
        }
        // PDF magic bytes: %PDF- (0x25 0x50 0x44 0x46)
        if (bytes[0] == 0x25 && bytes[1] == 0x50 && bytes[2] == 0x44 && bytes[3] == 0x46) {
            if (type == VerificationDocument.DocType.SELFIE) {
                throw ApiException.badRequest("INVALID_DOCUMENT_FORMAT", "Selfie must be an image (JPEG, PNG, or WebP), not a PDF document");
            }
            return "application/pdf";
        }
        throw ApiException.badRequest("INVALID_DOCUMENT_SIGNATURE",
                "Uploaded file must be a genuine JPEG, PNG, WebP image" + (type == VerificationDocument.DocType.SELFIE ? "" : " or PDF document"));
    }

    private HelperApplicationDto toDto(HelperApplication a, boolean includeApplicant) {
        HelperApplicationDto dto = new HelperApplicationDto();
        dto.id = a.getId().toString();
        dto.status = a.getStatus().name();
        dto.email = a.getEmail() != null ? a.getEmail() : (a.getUser() != null ? a.getUser().getEmail() : null);
        dto.emailVerified = a.getUser() != null && a.getUser().isEmailVerified();
        dto.phoneVerified = a.getUser() != null && a.getUser().getPhone() != null && !a.getUser().getPhone().isBlank();
        dto.rejectionReason = a.getRejectionReason();
        dto.submittedAt = a.getSubmittedAt() != null ? a.getSubmittedAt().toString() : null;
        dto.reviewedAt = a.getReviewedAt() != null ? a.getReviewedAt().toString() : null;
        dto.aadhaarFront = toDocSummary(a.getAadhaarFront());
        dto.aadhaarBack = toDocSummary(a.getAadhaarBack());
        dto.selfie = toDocSummary(a.getSelfie());
        dto.userId = a.getUser().getId().toString();
        dto.suspensionReason = a.getSuspensionReason();
        dto.experienceYears = a.getExperienceYears();
        dto.serviceArea = a.getServiceArea();
        dto.services = a.getServices();
        dto.equipment = a.getEquipment();
        dto.vehicleType = a.getVehicleType();
        dto.vehicleBrand = a.getVehicleBrand();
        dto.vehicleModel = a.getVehicleModel();
        dto.vehicleVariant = a.getVehicleVariant();
        dto.vehicleReg = a.getVehicleReg();
        dto.serviceRadiusKm = a.getServiceRadiusKm();
        dto.payoutUpi = a.getPayoutUpi();
        dto.payoutHolder = a.getPayoutHolder();
        String acct = a.getPayoutBankAcct();
        dto.payoutBankAcctMasked = acct == null ? null : "XXXX" + acct.substring(Math.max(0, acct.length() - 4));
        dto.payoutIfsc = a.getPayoutIfsc();
        if (includeApplicant) {
            dto.applicantName = a.getUser().getName();
            dto.applicantPhone = a.getUser().getPhone();
        }
        return dto;
    }

    private DocSummary toDocSummary(VerificationDocument doc) {
        if (doc == null) return null;
        DocSummary s = new DocSummary();
        s.id = doc.getId() != null ? doc.getId().toString() : null;
        s.aiStatus = doc.getAiStatus() != null ? doc.getAiStatus().name() : null;
        s.aiNote = doc.getAiNote();
        return s;
    }
}
