package in.raahi.backend.service;

import in.raahi.backend.entity.FuelRate;
import in.raahi.backend.repository.FuelRateRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class LiveFuelRateSyncService {

    private static final Logger log = LoggerFactory.getLogger(LiveFuelRateSyncService.class);

    private static final String PETROL_URL = "https://www.goodreturns.in/petrol-price.html";
    private static final String DIESEL_URL = "https://www.goodreturns.in/diesel-price.html";
    private static final String CNG_URL = "https://www.goodreturns.in/cng-price.html";
    private static final String LIVE_SOURCE = "LIVE_FEED";
    private static final long STALE_HOURS = 6L;
    private static final long RETRY_COOLDOWN_MS = 2 * 60 * 1000L;

    private static final Pattern ROW_PATTERN = Pattern.compile("<tr[^>]*>(.*?)</tr>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern CELL_PATTERN = Pattern.compile("<t[dh][^>]*>(.*?)</t[dh]>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern TAG_PATTERN = Pattern.compile("<[^>]+>");
    private static final Pattern PRICE_PATTERN = Pattern.compile("(\\d+(?:\\.\\d{1,2})?)");

    private final FuelRateRepository fuelRateRepository;
    private final RestTemplate restTemplate;
    private final AtomicLong lastAttemptMs = new AtomicLong(0L);
    private final Object syncLock = new Object();

    public LiveFuelRateSyncService(FuelRateRepository fuelRateRepository) {
        this.fuelRateRepository = fuelRateRepository;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(8_000);
        factory.setReadTimeout(10_000);
        this.restTemplate = new RestTemplate(factory);
    }

    public void refreshIfStale() {
        List<FuelRate> existing = fuelRateRepository.findAll();
        if (!isStale(existing)) {
            return;
        }
        long now = System.currentTimeMillis();
        long prev = lastAttemptMs.get();
        if (now - prev < RETRY_COOLDOWN_MS) {
            return;
        }
        syncNow();
    }

    @Scheduled(fixedDelay = 6 * 60 * 60 * 1000L, initialDelay = 5_000L)
    public void scheduledSync() {
        syncNow();
    }

    public boolean syncNow() {
        synchronized (syncLock) {
            long now = System.currentTimeMillis();
            lastAttemptMs.set(now);
            try {
                Map<String, Double> petrol = fetchStatePrices(PETROL_URL);
                Map<String, Double> diesel = fetchStatePrices(DIESEL_URL);
                if (petrol.isEmpty() || diesel.isEmpty()) {
                    log.warn("Live fuel feed returned incomplete data (petrol={}, diesel={})", petrol.size(), diesel.size());
                    return false;
                }
                Map<String, Double> cng = fetchStatePrices(CNG_URL);

                Map<String, FuelRate> existingByLower = new HashMap<>();
                for (FuelRate r : fuelRateRepository.findAll()) {
                    if (r.getState() != null) {
                        existingByLower.put(r.getState().trim().toLowerCase(Locale.ENGLISH), r);
                    }
                }

                Instant stamp = Instant.now();
                List<FuelRate> toSave = new ArrayList<>();

                for (Map.Entry<String, Double> entry : petrol.entrySet()) {
                    String state = entry.getKey();
                    Double p = entry.getValue();
                    Double d = diesel.get(state);
                    if (p == null || d == null || state.length() > 50) continue;

                    Double c = cng.get(state);
                    FuelRate row = existingByLower.getOrDefault(state.toLowerCase(Locale.ENGLISH), new FuelRate());
                    if (row.getState() == null) {
                        row.setState(state);
                    }
                    row.setPetrol(BigDecimal.valueOf(p).setScale(2, RoundingMode.HALF_UP));
                    row.setDiesel(BigDecimal.valueOf(d).setScale(2, RoundingMode.HALF_UP));
                    if (c != null) {
                        row.setCng(BigDecimal.valueOf(c).setScale(2, RoundingMode.HALF_UP));
                    }
                    row.setSource(LIVE_SOURCE);
                    row.setUpdatedAt(stamp);
                    toSave.add(row);

                    // Keep legacy "UP" seed key updated with Uttar Pradesh live rates
                    if ("Uttar Pradesh".equalsIgnoreCase(state)) {
                        FuelRate upRow = existingByLower.get("up");
                        if (upRow != null) {
                            upRow.setPetrol(row.getPetrol());
                            upRow.setDiesel(row.getDiesel());
                            if (row.getCng() != null) upRow.setCng(row.getCng());
                            upRow.setSource(LIVE_SOURCE);
                            upRow.setUpdatedAt(stamp);
                            toSave.add(upRow);
                        }
                    }
                }

                if (!toSave.isEmpty()) {
                    fuelRateRepository.saveAll(toSave);
                    log.info("Synced {} live fuel rate rows at {}", toSave.size(), stamp);
                    return true;
                }
            } catch (Exception e) {
                log.warn("Live fuel rate sync failed: {}", e.getMessage());
            }
            return false;
        }
    }

    private boolean isStale(List<FuelRate> rates) {
        if (rates.isEmpty()) return true;
        Instant cutoff = Instant.now().minus(STALE_HOURS, ChronoUnit.HOURS);
        for (FuelRate r : rates) {
            if (!"SEED_INDICATIVE".equals(r.getSource())
                    && r.getUpdatedAt() != null
                    && r.getUpdatedAt().isAfter(cutoff)) {
                return false;
            }
        }
        return true;
    }

    private Map<String, Double> fetchStatePrices(String url) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("User-Agent", "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 Chrome/126.0 Safari/537.36");
            headers.set("Accept", "text/html,application/xhtml+xml");
            ResponseEntity<String> resp = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(headers), String.class);
            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                return Collections.emptyMap();
            }
            return parseStatePricesFromHtml(resp.getBody());
        } catch (Exception e) {
            log.debug("Failed fetching {}: {}", url, e.getMessage());
            return Collections.emptyMap();
        }
    }

    static Map<String, Double> parseStatePricesFromHtml(String html) {
        Map<String, Double> out = new LinkedHashMap<>();
        boolean inStateTable = false;
        Matcher rowMatcher = ROW_PATTERN.matcher(html);
        while (rowMatcher.find()) {
            List<String> cells = new ArrayList<>();
            Matcher cellMatcher = CELL_PATTERN.matcher(rowMatcher.group(1));
            while (cellMatcher.find()) {
                String clean = decodeHtmlEntities(TAG_PATTERN.matcher(cellMatcher.group(1)).replaceAll("")).trim();
                cells.add(clean);
            }
            if (cells.size() < 2) continue;
            String first = cells.get(0);
            if ("State".equalsIgnoreCase(first)) {
                inStateTable = true;
                continue;
            }
            if ("City".equalsIgnoreCase(first)) {
                inStateTable = false;
                continue;
            }
            if (!inStateTable || first.isBlank()) continue;

            Matcher priceMatcher = PRICE_PATTERN.matcher(cells.get(1));
            if (priceMatcher.find()) {
                double val = Double.parseDouble(priceMatcher.group(1));
                if (val >= 30.0 && val <= 250.0) {
                    out.put(normalizeStateName(first), val);
                }
            }
        }
        return out;
    }

    private static String normalizeStateName(String raw) {
        String trimmed = raw.trim();
        String lower = trimmed.toLowerCase(Locale.ENGLISH);
        if ("chhatisgarh".equals(lower)) return "Chhattisgarh";
        if ("pondicherry".equals(lower)) return "Puducherry";
        return trimmed;
    }

    private static String decodeHtmlEntities(String input) {
        return input
                .replace("&#x20b9;", "₹")
                .replace("&#x20B9;", "₹")
                .replace("&#8377;", "₹")
                .replace("&amp;", "&")
                .replace("&#39;", "'")
                .replace("&nbsp;", " ")
                .replaceAll("\\s+", " ");
    }
}
