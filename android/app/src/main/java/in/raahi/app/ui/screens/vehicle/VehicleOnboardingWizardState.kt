package `in`.raahi.app.ui.screens.vehicle

import `in`.raahi.app.data.VehicleCatalogue
import `in`.raahi.app.data.VehicleCategory
import `in`.raahi.app.network.UpsertVehicleRequest
import `in`.raahi.app.network.VehicleDto

enum class VehicleWizardStep(val stepNumber: Int, val title: String, val subtitle: String) {
    COMPANY(1, "Select Company", "Choose your vehicle manufacturer"),
    MODEL(2, "Select Model", "Choose the exact model for your vehicle"),
    YEAR(3, "Manufacturing Year", "Select the year from your RC"),
    FUEL(4, "Fuel Type", "Choose what powers your vehicle"),
    ODOMETER(5, "Odometer & Number", "Current mileage and registration plate"),
    SERVICE(6, "Last Service & Parts", "Recent service history & replaced parts"),
    REVIEW(7, "Review & Confirm", "Verify your vehicle profile before saving");

    companion object {
        const val TOTAL_STEPS = 7
        fun fromStepNumber(n: Int): VehicleWizardStep =
            entries.firstOrNull { it.stepNumber == n } ?: COMPANY
    }
}

data class VehicleWizardForm(
    val currentStep: VehicleWizardStep = VehicleWizardStep.COMPANY,
    val selectedCategoryFilter: VehicleCategory? = null, // null = All
    val brand: String = "",
    val model: String = "",
    val variant: String = "",
    val modelYear: Int? = null,
    val fuelType: String = "PETROL",
    val odometerKm: String = "",
    val registrationNumber: String = "",
    val lastServiceDate: String = "",
    val lastServiceOdometerKm: String = "",
    val selectedServiceParts: Set<String> = emptySet(),
    val insuranceExpiry: String = "",
    val pucExpiry: String = "",
    val tyreReplacedDate: String = "",
    val tyreReplacedOdometerKm: String = "",
    val batteryReplacedDate: String = "",
    val batteryReplacedOdometerKm: String = "",
    val bluetoothDeviceName: String? = null,
    val bluetoothDeviceAddress: String? = null,
) {
    fun selectBrand(newBrand: String): VehicleWizardForm {
        if (newBrand.equals(brand, ignoreCase = true)) return this
        return copy(
            brand = newBrand,
            model = "",
            variant = "",
        )
    }

    fun selectModel(newModel: String): VehicleWizardForm {
        if (!VehicleCatalogue.isValidBrandModel(brand, newModel)) {
            return this
        }
        val modelObj = VehicleCatalogue.findModel(brand, newModel)
        val nextVariant = if (newModel.equals(model, ignoreCase = true)) variant else ""
        val nextFuel = modelObj?.defaultFuelType ?: fuelType
        return copy(
            model = modelObj?.name ?: newModel,
            variant = nextVariant,
            fuelType = nextFuel,
        )
    }

    fun toggleServicePart(part: String): VehicleWizardForm {
        val updated = if (part in selectedServiceParts) {
            selectedServiceParts - part
        } else {
            selectedServiceParts + part
        }
        return copy(selectedServiceParts = updated)
    }

    fun validateStep(step: VehicleWizardStep = currentStep): String? {
        return when (step) {
            VehicleWizardStep.COMPANY -> if (brand.isBlank()) "Please select your vehicle company" else null
            VehicleWizardStep.MODEL -> when {
                brand.isBlank() -> "Please select a vehicle company first"
                model.isBlank() -> "Please select your vehicle model"
                !VehicleCatalogue.isValidBrandModel(brand, model) -> "Selected model does not belong to $brand"
                else -> null
            }
            VehicleWizardStep.YEAR -> if (modelYear == null || modelYear < 1980 || modelYear > 2100) {
                "Please select the manufacturing year"
            } else null
            VehicleWizardStep.FUEL -> if (fuelType.isBlank()) "Please select a fuel type" else null
            VehicleWizardStep.ODOMETER -> {
                val odo = odometerKm.toIntOrNull()
                val cleanReg = registrationNumber.trim().replace(" ", "")
                when {
                    odo == null || odo < 0 || odo > 2_000_000 -> "Enter a valid current odometer reading (km)"
                    cleanReg.length < 4 || !cleanReg.matches(Regex("^[A-Za-z0-9-]+$")) ->
                        "Enter a valid registration number (e.g. DL01AB1234)"
                    else -> null
                }
            }
            VehicleWizardStep.SERVICE -> {
                val currentOdo = odometerKm.toIntOrNull()
                val serviceOdo = lastServiceOdometerKm.toIntOrNull()
                val parsedServiceDate = if (lastServiceDate.isNotBlank() && DATE_REGEX.matches(lastServiceDate)) {
                    runCatching { java.time.LocalDate.parse(lastServiceDate) }.getOrNull()
                } else null
                when {
                    lastServiceDate.isNotBlank() && parsedServiceDate == null ->
                        "Last service date must be YYYY-MM-DD"
                    parsedServiceDate != null && parsedServiceDate.isAfter(java.time.LocalDate.now()) ->
                        "Last service date cannot be in the future"
                    lastServiceOdometerKm.isNotBlank() && (serviceOdo == null || serviceOdo < 0) ->
                        "Enter a valid service odometer reading"
                    serviceOdo != null && currentOdo != null && serviceOdo > currentOdo ->
                        "Service odometer ($serviceOdo km) cannot exceed current odometer ($currentOdo km)"
                    else -> null
                }
            }
            VehicleWizardStep.REVIEW -> {
                validateStep(VehicleWizardStep.COMPANY)
                    ?: validateStep(VehicleWizardStep.MODEL)
                    ?: validateStep(VehicleWizardStep.YEAR)
                    ?: validateStep(VehicleWizardStep.FUEL)
                    ?: validateStep(VehicleWizardStep.ODOMETER)
                    ?: validateStep(VehicleWizardStep.SERVICE)
            }
        }
    }

    fun toUpsertRequest(): UpsertVehicleRequest {
        val partsStr = selectedServiceParts.takeIf { it.isNotEmpty() }?.joinToString(", ")
        val effectiveTyreDate = tyreReplacedDate.ifBlank {
            if ("Tyres Replaced" in selectedServiceParts && lastServiceDate.isNotBlank()) lastServiceDate else ""
        }
        val effectiveTyreOdo = tyreReplacedOdometerKm.toIntOrNull()
            ?: if ("Tyres Replaced" in selectedServiceParts) lastServiceOdometerKm.toIntOrNull() else null
        val effectiveBatteryDate = batteryReplacedDate.ifBlank {
            if ("Battery Replaced" in selectedServiceParts && lastServiceDate.isNotBlank()) lastServiceDate else ""
        }
        val effectiveBatteryOdo = batteryReplacedOdometerKm.toIntOrNull()
            ?: if ("Battery Replaced" in selectedServiceParts) lastServiceOdometerKm.toIntOrNull() else null

        return UpsertVehicleRequest(
            brand = brand.trim(),
            model = model.trim(),
            variant = variant.trim().ifBlank { null },
            modelYear = modelYear ?: 2024,
            fuelType = fuelType.trim().uppercase(),
            registrationNumber = registrationNumber.trim().uppercase(),
            odometerKm = odometerKm.toIntOrNull() ?: 0,
            lastServiceDate = lastServiceDate.ifBlank { null },
            lastServiceOdometerKm = lastServiceOdometerKm.toIntOrNull(),
            insuranceExpiry = insuranceExpiry.ifBlank { null },
            pucExpiry = pucExpiry.ifBlank { null },
            tyreReplacedDate = effectiveTyreDate.ifBlank { null },
            tyreReplacedOdometerKm = effectiveTyreOdo,
            batteryReplacedDate = effectiveBatteryDate.ifBlank { null },
            batteryReplacedOdometerKm = effectiveBatteryOdo,
            lastServiceParts = partsStr,
            bluetoothDeviceName = bluetoothDeviceName,
            bluetoothDeviceAddress = bluetoothDeviceAddress,
        )
    }

    companion object {
        private val DATE_REGEX = Regex("""\d{4}-\d{2}-\d{2}""")

        fun fromVehicleDto(v: VehicleDto): VehicleWizardForm {
            val parts = v.lastServiceParts
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: buildSet {
                    if (!v.tyreReplacedDate.isNullOrBlank()) add("Tyres Replaced")
                    if (!v.batteryReplacedDate.isNullOrBlank()) add("Battery Replaced")
                }
            return VehicleWizardForm(
                currentStep = VehicleWizardStep.COMPANY,
                brand = v.brand,
                model = v.model,
                variant = v.variant.orEmpty(),
                modelYear = v.modelYear,
                fuelType = v.fuelType,
                odometerKm = v.odometerKm.toString(),
                registrationNumber = v.registrationNumber,
                lastServiceDate = v.lastServiceDate.orEmpty(),
                lastServiceOdometerKm = v.lastServiceOdometerKm?.toString().orEmpty(),
                selectedServiceParts = parts,
                insuranceExpiry = v.insuranceExpiry.orEmpty(),
                pucExpiry = v.pucExpiry.orEmpty(),
                tyreReplacedDate = v.tyreReplacedDate.orEmpty(),
                tyreReplacedOdometerKm = v.tyreReplacedOdometerKm?.toString().orEmpty(),
                batteryReplacedDate = v.batteryReplacedDate.orEmpty(),
                batteryReplacedOdometerKm = v.batteryReplacedOdometerKm?.toString().orEmpty(),
                bluetoothDeviceName = v.bluetoothDeviceName,
                bluetoothDeviceAddress = v.bluetoothDeviceAddress,
            )
        }
    }
}
