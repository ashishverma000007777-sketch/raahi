package in.raahi.backend.service;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LiveFuelRateSyncServiceTest {

    @Test
    void parseStatePricesFromHtml_extractsStatesOnly() {
        String html = """
                <table>
                    <tr><th>City</th><th>Price</th></tr>
                    <tr><td>Mumbai</td><td>&#x20b9;111.21</td></tr>
                </table>
                <table>
                    <tr><th>State</th><th>Price</th></tr>
                    <tr><td>Maharashtra</td><td>&#x20b9;111.21</td></tr>
                    <tr><td>Chhatisgarh</td><td>&#x20b9;108.06</td></tr>
                    <tr><td>Uttar Pradesh</td><td>&#x20b9;102.23</td></tr>
                </table>
                """;
        Map<String, Double> prices = LiveFuelRateSyncService.parseStatePricesFromHtml(html);
        assertEquals(3, prices.size());
        assertEquals(111.21, prices.get("Maharashtra"));
        assertEquals(108.06, prices.get("Chhattisgarh"));
        assertEquals(102.23, prices.get("Uttar Pradesh"));
        assertFalse(prices.containsKey("Mumbai"));
    }
}
