package `in`.raahi.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import `in`.raahi.app.network.ApiEnvelope
import `in`.raahi.app.network.AvailabilityRequest
import `in`.raahi.app.network.DocumentPreviewDto
import `in`.raahi.app.network.HelperApplicationDto
import `in`.raahi.app.network.HelperCommissionDto
import `in`.raahi.app.network.HelperEarningsDto
import `in`.raahi.app.network.HelperJobHistoryDto
import `in`.raahi.app.network.HelperRatingDto
import `in`.raahi.app.network.HelperStatusDto
import `in`.raahi.app.network.RaahiApi
import `in`.raahi.app.network.apiCall
import `in`.raahi.app.network.apiCallOrNullOn404
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.HttpException
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** Everything the user typed/picked in the helper onboarding wizard. */
data class HelperApplicationForm(
    val email: String = "",
    val experienceYears: String = "",
    val serviceArea: String = "",
    val supportedVehicleClasses: Set<String> = setOf("BIKE", "CAR"),
    val services: Set<String> = emptySet(),
    val equipment: Set<String> = emptySet(),
    val aadhaarFront: Uri? = null,
    val aadhaarBack: Uri? = null,
    val selfie: Uri? = null,
    val aadhaarFrontToken: String? = null,
    val aadhaarBackToken: String? = null,
    val selfieToken: String? = null,
    val vehicleType: String = "",
    val vehicleBrand: String = "",
    val vehicleModel: String = "",
    val vehicleVariant: String = "",
    val vehicleReg: String = "",
    val radiusKm: String = "15",
    val payoutUpi: String = "",
    val payoutHolder: String = "",
    val payoutBankAcct: String = "",
    val payoutIfsc: String = "",
)

@Singleton
class HelperRepository @Inject constructor(
    private val api: RaahiApi,
    @ApplicationContext private val context: Context,
) {
    private val preparedImages = ConcurrentHashMap<String, File>()

    suspend fun verifyDocumentPreview(docType: String, uri: Uri): DocumentPreviewDto {
        val (typePart, filePart) = withContext(Dispatchers.IO) {
            val typeP = MultipartBody.Part.createFormData("docType", docType)
            val fileP = uriToPart("file", uri)
            typeP to fileP
        }
        return apiCall { api.verifyHelperDocumentPreview(typePart, filePart) }
    }

    /** Same Raahi account: name + verified phone come from the signed-in user, nothing is re-entered. */
    suspend fun apply(form: HelperApplicationForm, email: String? = null): HelperApplicationDto {
        val parts = withContext(Dispatchers.IO) {
            val list = mutableListOf<MultipartBody.Part>()
            fun text(name: String, value: String?) {
                if (!value.isNullOrBlank()) list += MultipartBody.Part.createFormData(name, value.trim())
            }
            val effectiveEmail = if (form.email.isNotBlank()) form.email else email
            text("email", effectiveEmail)
            text("experienceYears", form.experienceYears)
            text("serviceArea", form.serviceArea)
            val vehicleTags = form.supportedVehicleClasses.sorted().joinToString(", ") {
                when (it) {
                    "BIKE" -> "Bikes & Scooters"
                    "CAR" -> "Cars & SUVs"
                    "VAN" -> "Vans & Commercial"
                    else -> it
                }
            }
            val combinedEquipment = buildList {
                if (vehicleTags.isNotBlank()) add("Vehicles: $vehicleTags")
                addAll(form.equipment)
            }.joinToString(", ")
            text("services", form.services.joinToString(","))
            text("equipment", combinedEquipment)
            text("vehicleType", form.vehicleType)
            text("vehicleBrand", form.vehicleBrand)
            text("vehicleModel", form.vehicleModel)
            text("vehicleVariant", form.vehicleVariant)
            text("vehicleReg", form.vehicleReg.replace(" ", "").uppercase())
            text("serviceRadiusKm", form.radiusKm)
            text("payoutUpi", form.payoutUpi)
            text("payoutHolder", form.payoutHolder)
            text("payoutBankAcct", form.payoutBankAcct)
            text("payoutIfsc", form.payoutIfsc)
            text("aadhaarFrontToken", form.aadhaarFrontToken)
            text("aadhaarBackToken", form.aadhaarBackToken)
            text("selfieToken", form.selfieToken)
            list += uriToPart("aadhaarFront", requireNotNull(form.aadhaarFront))
            list += uriToPart("aadhaarBack", requireNotNull(form.aadhaarBack))
            list += uriToPart("selfie", requireNotNull(form.selfie))
            list
        }
        return apiCall { api.applyAsHelper(parts) }
    }

    suspend fun myApplication(): HelperApplicationDto? {
        return try {
            apiCallOrNullOn404 { api.myHelperApplication() }
        } catch (e: Exception) {
            val isNotFound = (e as? `in`.raahi.app.network.NetworkError.ClientError)?.statusCode == 404 ||
                (e.cause as? HttpException)?.code() == 404
            if (isNotFound) null else throw e
        }
    }

    suspend fun status(): HelperStatusDto = apiCall { api.helperStatus() }

    suspend fun setOnline(online: Boolean, lat: Double?, lng: Double?) {
        apiCall { api.setHelperAvailability(AvailabilityRequest(online, lat, lng)) }
    }

    suspend fun commission(): HelperCommissionDto = apiCall { api.helperCommission() }
    suspend fun earnings(): HelperEarningsDto = apiCall { api.helperEarnings() }
    suspend fun ratings(): List<HelperRatingDto> = apiCall { api.helperRatings() }
    suspend fun history(): List<HelperJobHistoryDto> = apiCall { api.helperJobHistory() }

    // Copies and scales down large camera/gallery photos (max 800px, JPEG 72%) on Dispatchers.IO,
    // caching the prepared file by URI so preview and final submit send identical bytes without re-encoding.
    private fun uriToPart(fieldName: String, uri: Uri): MultipartBody.Part {
        val rawContentType = context.contentResolver.getType(uri) ?: "image/jpeg"
        val key = uri.toString()
        val cached = preparedImages[key]
        if (cached != null && cached.exists() && cached.length() > 100) {
            val body = cached.asRequestBody("image/jpeg".toMediaTypeOrNull())
            return MultipartBody.Part.createFormData(fieldName, "$fieldName.jpg", body)
        }

        val cacheFile = File.createTempFile("kyc_prep_", ".jpg", context.cacheDir)
        val compressed = if (!rawContentType.equals("application/pdf", ignoreCase = true)) {
            runCatching { compressImageToFile(uri, cacheFile, maxDimension = 800) }.getOrDefault(false)
        } else {
            false
        }

        if (!compressed) {
            context.contentResolver.openInputStream(uri)?.use { input ->
                cacheFile.outputStream().use { output -> input.copyTo(output) }
            }
        } else {
            preparedImages[key] = cacheFile
        }
        val finalType = if (compressed) "image/jpeg" else rawContentType
        val body = cacheFile.asRequestBody(finalType.toMediaTypeOrNull())
        return MultipartBody.Part.createFormData(fieldName, "$fieldName.jpg", body)
    }

    private fun compressImageToFile(uri: Uri, outFile: File, maxDimension: Int): Boolean {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

        var sampleSize = 1
        var halfW = bounds.outWidth / 2
        var halfH = bounds.outHeight / 2
        while (halfW / sampleSize >= maxDimension && halfH / sampleSize >= maxDimension) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, decodeOpts)
        } ?: return false

        val longest = maxOf(decoded.width, decoded.height)
        val finalBitmap = if (longest > maxDimension) {
            val scale = maxDimension.toFloat() / longest.toFloat()
            val w = (decoded.width * scale).toInt().coerceAtLeast(1)
            val h = (decoded.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, w, h, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        return try {
            outFile.outputStream().use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 72, out)
            }
            true
        } finally {
            finalBitmap.recycle()
        }
    }
}
