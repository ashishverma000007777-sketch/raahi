package `in`.raahi.app.push

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import androidx.annotation.RawRes
import `in`.raahi.app.R

/**
 * Resolves and plays Raahi's distinct notification tones for Odometer Sync,
 * Roadside Help, and Intercity Ride alerts.
 */
object RaahiNotificationSounds {
    private const val TAG = "RaahiSounds"

    @RawRes
    fun rawResForOdometerSync(): Int = R.raw.tone_odometer_sync

    @RawRes
    fun rawResForRoadsideHelp(): Int = R.raw.tone_roadside_help

    @RawRes
    fun rawResForIntercityRide(): Int = R.raw.tone_intercity_ride

    fun uriFor(context: Context, @RawRes rawRes: Int): Uri =
        Uri.parse("android.resource://${context.packageName}/$rawRes")

    fun odometerSyncUri(context: Context): Uri = uriFor(context, R.raw.tone_odometer_sync)
    fun roadsideHelpUri(context: Context): Uri = uriFor(context, R.raw.tone_roadside_help)
    fun intercityRideUri(context: Context): Uri = uriFor(context, R.raw.tone_intercity_ride)

    fun createLoopingPlayer(context: Context, @RawRes rawRes: Int, alarmUsage: Boolean = true): MediaPlayer? {
        return runCatching {
            val uri = uriFor(context, rawRes)
            MediaPlayer().apply {
                setDataSource(context, uri)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(if (alarmUsage) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                isLooping = true
                prepare()
                start()
            }
        }.onFailure { e ->
            Log.w(TAG, "Failed to start looping tone $rawRes: ${e.message}")
        }.getOrNull()
    }

    fun playOnce(context: Context, @RawRes rawRes: Int) {
        runCatching {
            val uri = uriFor(context, rawRes)
            val player = MediaPlayer().apply {
                setDataSource(context, uri)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                }
                setOnErrorListener { mp, _, _ ->
                    runCatching { mp.release() }
                    true
                }
                prepare()
                start()
            }
            player.isLooping = false
        }.onFailure { e ->
            Log.w(TAG, "Failed to play one-shot tone $rawRes: ${e.message}")
        }
    }
}
