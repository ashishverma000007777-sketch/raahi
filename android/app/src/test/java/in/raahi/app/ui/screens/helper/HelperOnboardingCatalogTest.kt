package `in`.raahi.app.ui.screens.helper

import `in`.raahi.app.data.VehicleCatalogue
import `in`.raahi.app.data.VehicleCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HelperOnboardingCatalogTest {

    @Test
    fun `gearGroupsFor returns contextual prompts for selected services`() {
        val groups = HelperOnboardingCatalog.gearGroupsFor(setOf("PUNCTURE", "BATTERY", "TOWING"))
        assertEquals(listOf("PUNCTURE", "BATTERY", "TOWING"), groups.map { it.serviceId })

        val punctureOptions = groups[0].options.joinToString(" ")
        assertTrue(punctureOptions.contains("Jack", ignoreCase = true))
        assertTrue(punctureOptions.contains("Toolkit", ignoreCase = true))

        val batteryOptions = groups[1].options.joinToString(" ")
        assertTrue(batteryOptions.contains("Jumper Cables", ignoreCase = true))

        val towOptions = groups[2].options.joinToString(" ")
        assertTrue(towOptions.contains("Towing Cable", ignoreCase = true))
    }

    @Test
    fun `inferCategory detects bike car van and tow truck accurately`() {
        assertEquals(VehicleCategory.BIKE, VehicleCatalogue.inferCategory("Royal Enfield", "Classic 350"))
        assertEquals(VehicleCategory.BIKE, VehicleCatalogue.inferCategory("Honda (2-Wheelers)", "Activa 6G"))
        assertEquals(VehicleCategory.CAR, VehicleCatalogue.inferCategory("Hyundai", "Creta"))
        assertEquals(VehicleCategory.VAN, VehicleCatalogue.inferCategory("Force Motors", "Traveller"))
        assertEquals(VehicleCategory.TOW_TRUCK, VehicleCatalogue.inferCategory("Ashok Leyland", "Dost Recovery Crane"))
    }
}
