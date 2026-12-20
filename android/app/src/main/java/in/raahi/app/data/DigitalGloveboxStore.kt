package `in`.raahi.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.gson.Gson
import `in`.raahi.app.network.VehicleDto
import `in`.raahi.app.widget.RaahiWidgetUpdater
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class GloveboxDocType(
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val warningDays: Long,
) {
    RC("Registration Certificate (RC)", "RC", "Vehicle ownership proof", 30L),
    INSURANCE("Motor Insurance", "Insurance", "Active policy & cover", 30L),
    PUC("Pollution Certificate (PUC)", "PUC", "Emission compliance", 15L),
    DRIVING_LICENSE("Driving License (DL)", "DL", "Valid driver license", 30L),
}

enum class DocExpiryStatus {
    MISSING,
    VALID,
    EXPIRING_SOON,
    EXPIRED,
}

data class GloveboxDocument(
    val type: GloveboxDocType,
    val docNumber: String = "",
    val expiryDate: String = "",
    val photoPath: String? = null,
    val updatedAtMs: Long = 0L,
) {
    val isAdded: Boolean
        get() = docNumber.isNotBlank() || expiryDate.isNotBlank() || !photoPath.isNullOrBlank()
}

/**
 * Offline-first Digital Glovebox store. Photos are copied into private app storage so they
 * remain readable offline at highway checkpoints even after gallery picker URI permissions expire.
 */
object DigitalGloveboxStore {
    private const val PREFS = "raahi_digital_glovebox"
    private const val DIR_NAME = "glovebox"
    private val gson = Gson()
    private val DATE_REGEX = Regex("""\d{4}-\d{2}-\d{2}""")

    fun isValidIsoDate(raw: String): Boolean {
        if (raw.isBlank()) return true
        if (!DATE_REGEX.matches(raw.trim())) return false
        return runCatching { LocalDate.parse(raw.trim()) }.isSuccess
    }

    fun computeExpiryStatus(
        expiryDate: String?,
        warningDays: Long,
        today: LocalDate = LocalDate.now(),
    ): Pair<DocExpiryStatus, Long?> {
        val clean = expiryDate?.trim().orEmpty()
        if (clean.isEmpty()) return DocExpiryStatus.MISSING to null
        val parsed = runCatching { LocalDate.parse(clean) }.getOrNull()
            ?: return DocExpiryStatus.MISSING to null
        val daysLeft = ChronoUnit.DAYS.between(today, parsed)
        return when {
            daysLeft < 0 -> DocExpiryStatus.EXPIRED to daysLeft
            daysLeft <= warningDays -> DocExpiryStatus.EXPIRING_SOON to daysLeft
            else -> DocExpiryStatus.VALID to daysLeft
        }
    }

    fun load(context: Context, type: GloveboxDocType): GloveboxDocument {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString("doc_${type.name}", null)
        if (!raw.isNullOrBlank()) {
            val parsed = runCatching { gson.fromJson(raw, GloveboxDocument::class.java) }.getOrNull()
            if (parsed != null) {
                val safePhoto = parsed.photoPath?.takeIf { File(it).exists() }
                return parsed.copy(type = type, photoPath = safePhoto)
            }
        }
        return GloveboxDocument(type = type)
    }

    fun loadAll(context: Context): List<GloveboxDocument> =
        GloveboxDocType.entries.map { load(context, it) }

    fun save(context: Context, doc: GloveboxDocument) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("doc_${doc.type.name}", gson.toJson(doc.copy(updatedAtMs = System.currentTimeMillis())))
            .apply()
        RaahiWidgetUpdater.refreshAll(context)
    }

    /** Seeds blank Insurance/PUC expiry dates or RC number from the user's synced vehicle record. */
    fun syncFromVehicle(context: Context, vehicle: VehicleDto?) {
        if (vehicle == null) return
        val rc = load(context, GloveboxDocType.RC)
        if (rc.docNumber.isBlank() && vehicle.registrationNumber.isNotBlank()) {
            save(context, rc.copy(docNumber = vehicle.registrationNumber))
        }
        val ins = load(context, GloveboxDocType.INSURANCE)
        if (ins.expiryDate.isBlank() && !vehicle.insuranceExpiry.isNullOrBlank()) {
            save(context, ins.copy(expiryDate = vehicle.insuranceExpiry))
        }
        val puc = load(context, GloveboxDocType.PUC)
        if (puc.expiryDate.isBlank() && !vehicle.pucExpiry.isNullOrBlank()) {
            save(context, puc.copy(expiryDate = vehicle.pucExpiry))
        }
    }

    fun copyPhotoFromUri(context: Context, type: GloveboxDocType, uri: Uri): String? {
        return runCatching {
            val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
            val dest = File(dir, "${type.name.lowercase()}.jpg")
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 1600)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bmp = context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            }
            if (bmp != null) {
                saveScaledBitmap(bmp, dest)
                bmp.recycle()
            } else {
                context.contentResolver.openInputStream(uri)?.use { raw ->
                    FileOutputStream(dest).use { out -> raw.copyTo(out) }
                } ?: return null
            }
            if (dest.exists() && dest.length() > 0L) dest.absolutePath else null
        }.getOrNull()
    }

    /** Downsampled off-thread decode helper so Glovebox previews never stall the UI thread or OOM. */
    fun decodeSampledBitmap(path: String, maxSide: Int = 900): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSide)
        }
        return runCatching { BitmapFactory.decodeFile(path, opts) }.getOrNull()
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxSide: Int): Int {
        var sample = 1
        val largest = maxOf(width, height)
        if (largest > maxSide && maxSide > 0) {
            while ((largest / (sample * 2)) >= maxSide) {
                sample *= 2
            }
        }
        return sample
    }

    fun saveBitmapPhoto(context: Context, type: GloveboxDocType, bitmap: Bitmap): String? {
        return runCatching {
            val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
            val dest = File(dir, "${type.name.lowercase()}.jpg")
            saveScaledBitmap(bitmap, dest)
            if (dest.exists() && dest.length() > 0L) dest.absolutePath else null
        }.getOrNull()
    }

    private fun saveScaledBitmap(bitmap: Bitmap, dest: File) {
        val maxSide = 1600
        val w = bitmap.width
        val h = bitmap.height
        val scaled = if (w > maxSide || h > maxSide) {
            val ratio = maxSide.toFloat() / maxOf(w, h).toFloat()
            Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
        } else {
            bitmap
        }
        FileOutputStream(dest).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
        }
        if (scaled !== bitmap) scaled.recycle()
    }

    fun deletePhoto(context: Context, type: GloveboxDocType) {
        val doc = load(context, type)
        doc.photoPath?.let { runCatching { File(it).delete() } }
        save(context, doc.copy(photoPath = null))
    }

    fun summaryCounts(context: Context): GloveboxSummary {
        val docs = loadAll(context)
        var saved = 0
        var attention = 0
        for (doc in docs) {
            if (doc.isAdded) saved++
            val (status, _) = computeExpiryStatus(doc.expiryDate, doc.type.warningDays)
            if (status == DocExpiryStatus.EXPIRING_SOON || status == DocExpiryStatus.EXPIRED) {
                attention++
            }
        }
        return GloveboxSummary(savedCount = saved, totalCount = docs.size, attentionCount = attention)
    }

    data class GloveboxSummary(
        val savedCount: Int,
        val totalCount: Int,
        val attentionCount: Int,
    )
}
