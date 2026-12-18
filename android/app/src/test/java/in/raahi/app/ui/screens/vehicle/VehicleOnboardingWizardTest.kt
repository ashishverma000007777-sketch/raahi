package `in`.raahi.app.ui.screens.vehicle

import `in`.raahi.app.data.VehicleCatalogue
import org.junit.Assert.*
import org.junit.Test

class VehicleOnboardingWizardTest {

    @Test
    fun `company change clears previously selected model and variant`() {
        val form = VehicleWizardForm()
            .selectBrand("Hyundai")
            .selectModel("Creta")
            .copy(variant = "SX(O)")
            .selectBrand("Tata")

        assertEquals("Tata", form.brand)
        assertEquals("", form.model)
        assertEquals("", form.variant)
    }

    @Test
    fun `random or cross-brand model mapping is strictly rejected`() {
        val form = VehicleWizardForm()
            .selectBrand("Maruti Suzuki")
            .selectModel("Creta") // Creta belongs to Hyundai, NOT Maruti Suzuki

        assertEquals("Maruti Suzuki", form.brand)
        assertEquals("", form.model)
        assertFalse(VehicleCatalogue.isValidBrandModel("Maruti Suzuki", "Creta"))
        assertTrue(VehicleCatalogue.isValidBrandModel("Hyundai", "Creta"))
    }

    @Test
    fun `valid model selection sets accurate default fuel type`() {
        val evForm = VehicleWizardForm()
            .selectBrand("Tata")
            .selectModel("Nexon EV")

        assertEquals("Nexon EV", evForm.model)
        assertEquals("ELECTRIC", evForm.fuelType)
    }

    @Test
    fun `service odometer cannot exceed current odometer`() {
        val form = VehicleWizardForm(
            currentStep = VehicleWizardStep.SERVICE,
            brand = "Hyundai",
            model = "Creta",
            modelYear = 2023,
            fuelType = "DIESEL",
            odometerKm = "20000",
            registrationNumber = "DL01AB1234",
            lastServiceDate = "2026-06-01",
            lastServiceOdometerKm = "25000",
        )

        val err = form.validateStep(VehicleWizardStep.SERVICE)
        assertNotNull(err)
        assertTrue(err!!.contains("cannot exceed"))
    }

    @Test
    fun `checklist parts map cleanly to upsert request`() {
        val form = VehicleWizardForm(
            brand = "Toyota",
            model = "Innova Hycross",
            modelYear = 2024,
            fuelType = "HYBRID",
            odometerKm = "35000",
            registrationNumber = "mh12ab3456",
            lastServiceDate = "2026-10-01",
            lastServiceOdometerKm = "30000",
        )
            .toggleServicePart("Engine Oil & Filter")
            .toggleServicePart("Tyres Replaced")
            .toggleServicePart("Battery Replaced")

        val req = form.toUpsertRequest()
        assertEquals("MH12AB3456", req.registrationNumber)
        assertEquals("2026-10-01", req.tyreReplacedDate)
        assertEquals(30000, req.tyreReplacedOdometerKm)
        assertEquals("2026-10-01", req.batteryReplacedDate)
        assertEquals(30000, req.batteryReplacedOdometerKm)
        assertTrue(req.lastServiceParts!!.contains("Engine Oil & Filter"))
        assertTrue(req.lastServiceParts!!.contains("Tyres Replaced"))
        assertTrue(req.lastServiceParts!!.contains("Battery Replaced"))
    }

    @Test
    fun `future last service date is rejected`() {
        val futureDate = java.time.LocalDate.now().plusDays(10).toString()
        val form = VehicleWizardForm(
            currentStep = VehicleWizardStep.SERVICE,
            brand = "Hyundai",
            model = "Creta",
            modelYear = 2023,
            fuelType = "PETROL",
            odometerKm = "15000",
            registrationNumber = "DL01AB1234",
            lastServiceDate = futureDate,
        )
        val err = form.validateStep(VehicleWizardStep.SERVICE)
        assertNotNull(err)
        assertTrue(err!!.contains("future"))
    }

    @Test
    fun `every catalogue company has verified non-empty models`() {
        assertTrue(VehicleCatalogue.ALL_BRANDS.isNotEmpty())
        VehicleCatalogue.ALL_BRANDS.forEach { brand ->
            val models = VehicleCatalogue.findModels(brand.name)
            assertTrue("Brand ${brand.name} must have models", models.isNotEmpty())
            models.forEach { m ->
                assertTrue(VehicleCatalogue.isValidBrandModel(brand.name, m.name))
            }
        }
    }
}
