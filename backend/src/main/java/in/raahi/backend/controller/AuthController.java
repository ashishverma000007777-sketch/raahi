package in.raahi.backend.controller;

import java.util.Optional;
import java.util.List;

import com.google.firebase.auth.FirebaseToken;
import in.raahi.backend.dto.ApiResponse;
import in.raahi.backend.dto.AuthDtos.*;
import in.raahi.backend.dto.HelperDtos.HelperApplicationDto;
import in.raahi.backend.entity.Subscription;
import in.raahi.backend.entity.User;
import in.raahi.backend.exception.ApiException;
import in.raahi.backend.repository.SubscriptionRepository;
import in.raahi.backend.repository.HelperApplicationRepository;
import in.raahi.backend.entity.HelperApplication;
import in.raahi.backend.repository.UserRepository;
import in.raahi.backend.security.AuthenticatedUser;
import in.raahi.backend.security.FirebaseVerifier;
import in.raahi.backend.security.JwtService;
import in.raahi.backend.security.RateLimiter;
import jakarta.validation.Valid;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final FirebaseVerifier firebaseVerifier;
    private final UserRepository userRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final HelperApplicationRepository helperApplicationRepository;
    private final JwtService jwtService;
    private final in.raahi.backend.websocket.WebSocketSessionRegistry sessionRegistry;
    private final RateLimiter rateLimiter;

    public AuthController(FirebaseVerifier firebaseVerifier, UserRepository userRepository,
                           SubscriptionRepository subscriptionRepository, HelperApplicationRepository helperApplicationRepository, JwtService jwtService,
                           in.raahi.backend.websocket.WebSocketSessionRegistry sessionRegistry,
                           RateLimiter rateLimiter) {
        this.firebaseVerifier = firebaseVerifier;
        this.userRepository = userRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.helperApplicationRepository = helperApplicationRepository;
        this.jwtService = jwtService;
        this.sessionRegistry = sessionRegistry;
        this.rateLimiter = rateLimiter;
    }

    // Replaces the old /auth/verifyOtp + /auth/verify-firebase duplicate endpoints.
    @PostMapping("/verify")
    @Transactional
    public ApiResponse<VerifyResponse> verify(@Valid @RequestBody VerifyRequest req, jakarta.servlet.http.HttpServletRequest httpReq) {
        String clientIp = httpReq != null ? httpReq.getHeader("X-Forwarded-For") : null;
        if (clientIp == null || clientIp.isBlank()) {
            clientIp = httpReq != null ? httpReq.getRemoteAddr() : "unknown";
        } else if (clientIp.contains(",")) {
            clientIp = clientIp.split(",")[0].trim();
        }
        String ipKey = "auth:verify:ip:" + clientIp;
        if (!rateLimiter.allow(ipKey, 15, Duration.ofMinutes(1))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "Too many verification attempts from this IP. Please wait.");
        }

        // Hash the full token so distinct Firebase JWTs (which share identical Base64 headers) get distinct buckets.
        String verifyKey = "auth:verify:" + sha256Hex(req.idToken);
        if (!rateLimiter.allow(verifyKey, 10, Duration.ofMinutes(1))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "Too many verification attempts. Please wait.");
        }

        FirebaseToken decoded = firebaseVerifier.verify(req.idToken);

        String phone = decoded.getClaims() != null && decoded.getClaims().get("phone_number") != null
                ? decoded.getClaims().get("phone_number").toString().trim() : null;

        String rawDeviceId = (req.deviceId != null && !req.deviceId.isBlank())
                ? req.deviceId
                : (httpReq != null ? httpReq.getHeader("X-Device-Id") : null);
        String cleanDeviceId = (rawDeviceId == null || rawDeviceId.isBlank())
                ? null
                : rawDeviceId.trim().toLowerCase();
        if (cleanDeviceId != null && cleanDeviceId.length() > 128) {
            throw ApiException.badRequest("INVALID_DEVICE_ID", "Device identifier exceeds maximum length");
        }

        Optional<User> existingUser = findExistingUser(decoded.getUid(), phone);

        if (cleanDeviceId != null) {
            Optional<User> boundOwner = userRepository.findByBoundDeviceId(cleanDeviceId);
            if (boundOwner != null && boundOwner.isPresent()) {
                User bound = boundOwner.get();
                if (existingUser.isEmpty() || !bound.getId().equals(existingUser.get().getId())) {
                    throw ApiException.forbidden(
                            "DEVICE_BOUND_TO_ANOTHER_ACCOUNT",
                            "Only one Raahi account is allowed per phone. This phone is already registered to another account."
                    );
                }
            }
        }

        boolean isNewUser = existingUser.isEmpty()
                || existingUser.get().getName() == null
                || existingUser.get().getName().isBlank();

        boolean emailVerified = Boolean.TRUE.equals(decoded.isEmailVerified())
                || (decoded.getClaims() != null && Boolean.TRUE.equals(decoded.getClaims().get("email_verified")));

        User user;
        if (existingUser.isPresent()) {
            user = existingUser.get();
            boolean changed = false;

            if (user.getFirebaseUid() == null || !user.getFirebaseUid().equals(decoded.getUid())) {
                user.setFirebaseUid(decoded.getUid());
                changed = true;
            }

            if (phone != null && !phone.isBlank() && (user.getPhone() == null || !user.getPhone().equals(phone))) {
                user.setPhone(phone);
                changed = true;
            }

            if (decoded.getEmail() != null && !decoded.getEmail().isBlank() && !decoded.getEmail().equals(user.getEmail())) {
                user.setEmail(decoded.getEmail());
                changed = true;
            }

            if (emailVerified != user.isEmailVerified()) {
                user.setEmailVerified(emailVerified);
                changed = true;
            }

            if (cleanDeviceId != null && (user.getBoundDeviceId() == null || user.getBoundDeviceId().isBlank())) {
                user.setBoundDeviceId(cleanDeviceId);
                changed = true;
            }

            if (changed) {
                user = userRepository.save(user);
            }

            if (user.getRole() == User.Role.DRIVER && subscriptionRepository.findByUserId(user.getId()).isEmpty()) {
                Subscription sub = new Subscription();
                sub.setUser(user);
                sub.setTier(Subscription.Tier.NONE);
                sub.setStatus(Subscription.Status.INACTIVE);
                subscriptionRepository.save(sub);
            }
        } else {
            User u = new User();
            u.setFirebaseUid(decoded.getUid());
            u.setPhone(phone);
            u.setEmail(decoded.getEmail());
            u.setEmailVerified(emailVerified);
            User.Role initialRole = User.Role.DRIVER;
            if (req.requestedRole != null && !req.requestedRole.isBlank()) {
                String cleanRole = req.requestedRole.trim().toUpperCase();
                if ("VEHICLE_OWNER".equals(cleanRole) || "OWNER".equals(cleanRole)) {
                    initialRole = User.Role.VEHICLE_OWNER;
                } else if ("TRAVEL_AGENT".equals(cleanRole)) {
                    initialRole = User.Role.TRAVEL_AGENT;
                }
            }
            u.setRole(initialRole);
            if (cleanDeviceId != null) {
                u.setBoundDeviceId(cleanDeviceId);
            }
            user = userRepository.save(u);

            if (initialRole == User.Role.DRIVER) {
                Subscription sub = new Subscription();
                sub.setUser(user);
                sub.setTier(Subscription.Tier.NONE);
                sub.setStatus(Subscription.Status.INACTIVE);
                subscriptionRepository.save(sub);
            }
        }

        if (user.getStatus() == User.Status.SUSPENDED) {
            throw ApiException.forbidden("ACCOUNT_SUSPENDED", "Account suspended");
        }

        String token = jwtService.issue(user.getId(), user.getRole().name());

        VerifyResponse res = new VerifyResponse();
        res.token = token;
        res.isNewUser = isNewUser;
        res.user = toDto(user);
        return ApiResponse.ok(res);
    }

    /**
     * DEV-ONLY admin bootstrap.
     * Requires RAAHI_ADMIN_BOOTSTRAP_SECRET and is intended only for local/staging testing.
     */
    @PostMapping("/dev/bootstrap-admin")
    public ApiResponse<UserDto> bootstrapAdmin(
            @RequestHeader(value = "X-Admin-Bootstrap-Secret", required = false) String secret,
            @RequestParam String phone) {

        String devAuth = System.getenv("RAAHI_DEV_AUTH_ENABLED");
        if (!"true".equalsIgnoreCase(devAuth)) {
            throw ApiException.notFound("NOT_FOUND", "Not found");
        }

        String expected = System.getenv("RAAHI_ADMIN_BOOTSTRAP_SECRET");
        if (expected == null || expected.isBlank()
                || secret == null || !java.security.MessageDigest.isEqual(
                    expected.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                    secret.getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
            throw ApiException.forbidden("FORBIDDEN", "Invalid bootstrap secret");
        }

        String normalizedPhone = phone == null ? "" : phone.replaceAll("\\D", "");
        String last10 = normalizedPhone.length() > 10
                ? normalizedPhone.substring(normalizedPhone.length() - 10)
                : normalizedPhone;

        User user = userRepository.findByPhone(phone)
                .or(() -> userRepository.findByPhone(normalizedPhone))
                .or(() -> userRepository.findByPhone("+" + normalizedPhone))
                .or(() -> userRepository.findByPhoneEndingWith(last10))
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found"));

        user.setRole(User.Role.ADMIN);
        user.setStatus(User.Status.ACTIVE);
        userRepository.save(user);

        return ApiResponse.ok(toDto(user));
    }

    @GetMapping("/dev/helper-applications")
    @Transactional(readOnly = true)
    public ApiResponse<List<HelperApplicationDto>> devHelperApplications(
            @RequestHeader(value = "X-Admin-Bootstrap-Secret", required = false) String secret) {

        String devAuth = System.getenv("RAAHI_DEV_AUTH_ENABLED");
        if (!"true".equalsIgnoreCase(devAuth)) {
            throw ApiException.notFound("NOT_FOUND", "Not found");
        }

        String expected = System.getenv("RAAHI_ADMIN_BOOTSTRAP_SECRET");
        if (expected == null || expected.isBlank() || secret == null ||
                !java.security.MessageDigest.isEqual(
                        expected.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        secret.getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
            throw ApiException.forbidden("FORBIDDEN", "Invalid dev admin secret");
        }

        var pending = helperApplicationRepository
                .findByStatusOrderBySubmittedAtAsc(HelperApplication.Status.PENDING);

        return ApiResponse.ok(pending.stream()
                .map(a -> {
                    HelperApplicationDto dto = new HelperApplicationDto();
                    dto.id = a.getId().toString();
                    dto.status = a.getStatus().name();
                    dto.userId = a.getUser().getId().toString();
                    dto.applicantName = a.getUser().getName();
                    dto.applicantPhone = a.getUser().getPhone();
                    dto.serviceArea = a.getServiceArea();
                    dto.services = a.getServices();
                    dto.vehicleType = a.getVehicleType();
                    dto.vehicleBrand = a.getVehicleBrand();
                    dto.vehicleModel = a.getVehicleModel();
                    dto.vehicleReg = a.getVehicleReg();
                    dto.submittedAt = a.getSubmittedAt() != null ? a.getSubmittedAt().toString() : null;
                    return dto;
                })
                .toList());
    }

    @GetMapping("/me")
    public ApiResponse<UserDto> me(@AuthenticationPrincipal AuthenticatedUser principal) {
        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found"));
        return ApiResponse.ok(toDto(user));
    }

    @PutMapping("/profile")
    public ApiResponse<UserDto> updateProfile(@AuthenticationPrincipal AuthenticatedUser principal,
                                               @RequestBody UpdateProfileRequest req) {
        if (!rateLimiter.allow("auth:profile:" + principal.userId(), 20, Duration.ofMinutes(1))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "Profile updates too frequent. Please wait.");
        }

        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found"));

        if (req.name != null) {
            String clean = req.name.replaceAll("[\\p{Cntrl}&&[^\r\n\t]]", "").trim();
            if (clean.length() > 100) throw ApiException.badRequest("NAME_TOO_LONG", "Name exceeds 100 characters");
            user.setName(clean);
        }
        if (req.vehicleType != null) {
            String clean = req.vehicleType.replaceAll("[\\p{Cntrl}]", "").trim();
            if (clean.length() > 50) throw ApiException.badRequest("TYPE_TOO_LONG", "Vehicle type exceeds 50 characters");
            user.setVehicleType(clean);
        }
        if (req.vehicleReg != null) {
            String clean = req.vehicleReg.trim().toUpperCase();
            if (clean.length() > 20 || (!clean.isEmpty() && !clean.matches("^[A-Z0-9 -]{4,20}$"))) {
                throw ApiException.badRequest("INVALID_REG", "Invalid vehicle registration format");
            }
            user.setVehicleReg(clean);
        }
        if (req.language != null) {
            String clean = req.language.trim().toLowerCase();
            if (clean.length() > 10) throw ApiException.badRequest("INVALID_LANGUAGE", "Invalid language code");
            user.setLanguage(clean);
        }
        if (req.role != null && !req.role.isBlank()) {
            String cleanRole = req.role.trim().toUpperCase();
            // Do not allow ADMIN/HELPER/MECHANIC accounts to self-mutate their role via profile edit
            // (prevents helpers/mechanics from dodging commissions or suspensions).
            if (user.getRole() != User.Role.ADMIN
                    && user.getRole() != User.Role.HELPER
                    && user.getRole() != User.Role.MECHANIC) {
                if ("VEHICLE_OWNER".equals(cleanRole) || "OWNER".equals(cleanRole)) {
                    user.setRole(User.Role.VEHICLE_OWNER);
                } else if ("DRIVER".equals(cleanRole)) {
                    user.setRole(User.Role.DRIVER);
                } else if ("TRAVEL_AGENT".equals(cleanRole)) {
                    user.setRole(User.Role.TRAVEL_AGENT);
                }
            }
        }
        if (req.agencyName != null) {
            String cleanAgency = req.agencyName.trim();
            if (cleanAgency.length() > 100) throw ApiException.badRequest("AGENCY_NAME_TOO_LONG", "Agency name exceeds 100 characters");
            user.setAgencyName(cleanAgency.isEmpty() ? null : cleanAgency);
        }

        userRepository.save(user);
        return ApiResponse.ok(toDto(user));
    }

    private static String sha256Hex(String input) {
        try {
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    @PutMapping("/location")
    public ApiResponse<Object> updateLocation(@AuthenticationPrincipal AuthenticatedUser principal,
                                               @RequestBody LocationRequest req) {
        if (!rateLimiter.allow("auth:location:" + principal.userId(), 60, Duration.ofMinutes(1))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "Location updates too frequent");
        }

        if (req.lat == null || req.lng == null) {
            throw ApiException.badRequest("MISSING_COORDS", "lat and lng required");
        }
        if (req.lat < -90 || req.lat > 90 || req.lng < -180 || req.lng > 180) {
            throw ApiException.badRequest("INVALID_COORDS", "lat/lng out of range");
        }

        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found"));
        user.setLastLat(req.lat);
        user.setLastLng(req.lng);
        user.setLastLocationAt(Instant.now());
        userRepository.save(user);
        return ApiResponse.ok(java.util.Map.of("updated", true));
    }

    @PutMapping("/fcm-token")
    public ApiResponse<Object> updateFcmToken(@AuthenticationPrincipal AuthenticatedUser principal,
                                               @RequestBody FcmTokenRequest req) {
        if (!rateLimiter.allow("auth:fcm:" + principal.userId(), 10, Duration.ofHours(1))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "FCM token updates too frequent");
        }

        if (req.token == null || req.token.isBlank()) {
            throw ApiException.badRequest("MISSING_TOKEN", "token is required");
        }
        if (req.token.length() > 500) {
            throw ApiException.badRequest("TOKEN_TOO_LONG", "FCM token exceeds 500 characters");
        }

        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found"));
        user.setFcmToken(req.token);
        userRepository.save(user);
        return ApiResponse.ok(java.util.Map.of("updated", true));
    }

    @PostMapping("/sync-email")
    @Transactional
    public ApiResponse<UserDto> syncEmail(@AuthenticationPrincipal AuthenticatedUser principal,
                                          @Valid @RequestBody VerifyRequest req) {
        if (!rateLimiter.allow("auth:sync-email:" + principal.userId(), 10, Duration.ofMinutes(1))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", "Too many sync attempts. Please wait.");
        }
        FirebaseToken decoded = firebaseVerifier.verify(req.idToken);
        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found"));

        if (user.getFirebaseUid() == null || !decoded.getUid().equals(user.getFirebaseUid())) {
            throw ApiException.forbidden("UID_MISMATCH", "Token does not belong to authenticated user");
        }

        boolean tokenEmailVerified = Boolean.TRUE.equals(decoded.isEmailVerified())
                || Boolean.TRUE.equals(decoded.getClaims().get("email_verified"));
        String tokenEmail = decoded.getEmail();

        boolean isVerified = false;
        if (req.email != null && !req.email.isBlank()) {
            String requested = req.email.trim();
            if (tokenEmail != null && tokenEmail.trim().equalsIgnoreCase(requested) && tokenEmailVerified) {
                user.setEmail(tokenEmail.trim());
                isVerified = true;
            } else {
                user.setEmail(requested);
                isVerified = false;
            }
        } else {
            if (tokenEmail != null && !tokenEmail.isBlank()) {
                user.setEmail(tokenEmail.trim());
            }
            isVerified = tokenEmailVerified;
        }

        user.setEmailVerified(isVerified);
        userRepository.save(user);
        return ApiResponse.ok(toDto(user));
    }

    @PostMapping("/logout")
    public ApiResponse<Object> logout(@AuthenticationPrincipal AuthenticatedUser principal) {
        if (principal != null) {
            userRepository.findById(principal.userId()).ifPresent(user -> {
                user.setFcmToken(null);
                userRepository.save(user);
            });
            sessionRegistry.closeSessions(principal.userId());
        }
        return ApiResponse.ok(java.util.Map.of("loggedOut", true));
    }

    private Optional<User> findExistingUser(String firebaseUid, String phone) {
        // 1. Primary lookup by verified Firebase UID
        Optional<User> byUid = userRepository.findByFirebaseUid(firebaseUid);
        if (byUid.isPresent()) {
            return byUid;
        }

        // Without a verified phone claim, cannot reconcile by phone
        if (phone == null || phone.isBlank()) {
            return Optional.empty();
        }

        String rawPhone = phone.trim();
        String normalized = rawPhone.replaceAll("\\D", "");

        // Determine if phone is an Indian mobile number
        boolean isIndian = rawPhone.startsWith("+91")
                || (normalized.startsWith("91") && normalized.length() == 12)
                || (normalized.length() == 10 && normalized.charAt(0) >= '6' && normalized.charAt(0) <= '9');

        java.util.Set<String> phoneVariants = new java.util.LinkedHashSet<>();
        phoneVariants.add(rawPhone);
        if (!normalized.isBlank()) {
            phoneVariants.add(normalized);
            phoneVariants.add("+" + normalized);
        }

        if (isIndian) {
            String last10 = normalized.length() >= 10
                    ? normalized.substring(normalized.length() - 10)
                    : normalized;
            if (last10.length() == 10 && last10.charAt(0) >= '6' && last10.charAt(0) <= '9') {
                phoneVariants.add(last10);
                phoneVariants.add("0" + last10);
                phoneVariants.add("91" + last10);
                phoneVariants.add("+91" + last10);
            }
        }

        List<User> matches = userRepository.findByPhoneIn(phoneVariants);
        if (matches.isEmpty()) {
            return Optional.empty();
        }

        if (matches.size() > 1) {
            log.error("Ambiguous account reconciliation: found {} accounts matching phone variants for caller", matches.size());
            throw new ApiException(HttpStatus.CONFLICT, "AMBIGUOUS_ACCOUNT",
                    "Multiple accounts found matching this phone number. Please contact support.");
        }

        return Optional.of(matches.get(0));
    }

    private UserDto toDto(User u) {
        UserDto dto = new UserDto();
        dto.id = u.getId().toString();
        dto.name = u.getName();
        dto.phone = u.getPhone();
        dto.email = u.getEmail();
        dto.emailVerified = u.isEmailVerified();
        dto.role = u.getRole().name();
        dto.vehicleType = u.getVehicleType();
        dto.vehicleReg = u.getVehicleReg();
        dto.isVerified = u.isVerified();
        dto.ratingAvg = u.getRatingAvg() == null ? 0 : u.getRatingAvg();
        dto.totalHelps = u.getTotalHelps() == null ? 0 : u.getTotalHelps();
        dto.agencyName = u.getAgencyName();
        return dto;
    }
}
