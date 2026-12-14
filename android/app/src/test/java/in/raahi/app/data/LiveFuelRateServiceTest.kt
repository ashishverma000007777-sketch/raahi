package `in`.raahi.app.data

import `in`.raahi.app.network.FuelRateDto
import `in`.raahi.app.network.VehicleDto
import `in`.raahi.app.ui.screens.home.FuelPrice
import `in`.raahi.app.ui.screens.home.fuelPriceText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class LiveFuelRateServiceTest {

    @Test
    fun parseStatePricesFromHtml_extractsStateRowsAndNormalizesNames() {
        val sampleHtml = """
            <table>
                <tr><th>City</th><th>Price</th><th>Change</th></tr>
                <tr><td>New Delhi</td><td>&#x20b9;102.12</td><td>0.00</td></tr>
            </table>
            <table>
                <tr><th>State</th><th>Price</th><th>Price Change</th></tr>
                <tr><td>Delhi</td><td>&#x20b9;102.12</td><td>0.00</td></tr>
                <tr><td>Chhatisgarh</td><td>&#x20b9;108.06</td><td>0.00</td></tr>
                <tr><td>Pondicherry</td><td>&#x20b9;103.58</td><td>0.00</td></tr>
                <tr><td>Punjab</td><td>&#x20b9;105.56</td><td>0.00</td></tr>
            </table>
        """.trimIndent()

        val parsed = LiveFuelRateService.parseStatePricesFromHtml(sampleHtml)
        assertEquals(102.12, parsed["Delhi"]!!, 0.001)
        assertEquals(108.06, parsed["Chhattisgarh"]!!, 0.001)
        assertEquals(103.58, parsed["Puducherry"]!!, 0.001)
        assertEquals(105.56, parsed["Punjab"]!!, 0.001)
        assertEquals(null, parsed["New Delhi"])
    }

    @Test
    fun fuelPriceText_formatsLiveFeedWithoutIndicativeLabel() {
        val vehicle = VehicleDto(
            id = "v1", brand = "Maruti", model = "Swift", variant = null, modelYear = 2021,
            fuelType = "PETROL", registrationNumber = "PB01AA1111", odometerKm = 10000,
            odometerUpdatedAt = null, lastServiceDate = null, lastServiceOdometerKm = null,
            insuranceExpiry = null, pucExpiry = null, tyreReplacedDate = null,
            tyreReplacedOdometerKm = null, batteryReplacedDate = null, batteryReplacedOdometerKm = null,
            createdAt = null, updatedAt = null,
        )
        val live = FuelPrice(
            FuelRateDto("Punjab", 105.56, 90.12, null, "2026-12-14T10:00:00Z", "LIVE_FEED")
        )
        val text = fuelPriceText(vehicle, live, ZoneId.of("UTC"))!!
        assertTrue(text.contains("Petrol ₹105.56/L"))
        assertTrue(text.contains("Punjab"))
        assertTrue(text.contains("live, updated 14 Dec"))
    }
}
