package `in`.raahi.app.data

import com.google.gson.Gson
import com.google.gson.JsonObject
import `in`.raahi.app.BuildConfig
import `in`.raahi.app.network.AiMessageDto
import `in`.raahi.app.network.AiSessionDto
import `in`.raahi.app.network.RaahiApi
import `in`.raahi.app.network.SendAiMessageRequest
import `in`.raahi.app.network.apiCall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

sealed class AiStreamEvent {
    data class Delta(val text: String) : AiStreamEvent()
    data class Done(val message: AiMessageDto) : AiStreamEvent()
    data class Error(val message: String) : AiStreamEvent()
}

@Singleton
class AiMechanicRepository @Inject constructor(
    private val api: RaahiApi,
    okHttpClient: OkHttpClient,
) {
    private val gson = Gson()
    // Strip BODY logging interceptor on the streaming client so debug builds never buffer SSE chunks.
    private val streamClient: OkHttpClient = okHttpClient.newBuilder()
        .apply { interceptors().removeAll { it is HttpLoggingInterceptor } }
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun createSession(): AiSessionDto = apiCall { api.createAiSession() }

    suspend fun mySessions(): List<AiSessionDto> = apiCall { api.myAiSessions() }

    suspend fun messages(sessionId: String): List<AiMessageDto> = apiCall { api.aiSessionMessages(sessionId) }

    suspend fun sendMessage(sessionId: String, content: String): AiMessageDto =
        apiCall { api.sendAiMessage(sessionId, SendAiMessageRequest(content)) }

    fun streamMessage(sessionId: String, content: String): Flow<AiStreamEvent> = flow {
        val url = "${BuildConfig.BASE_URL}ai/sessions/$sessionId/messages/stream"
        val bodyJson = gson.toJson(SendAiMessageRequest(content))
        val request = Request.Builder()
            .url(url)
            .header("Accept", "text/event-stream")
            .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        val response = streamClient.newCall(request).execute()
        response.use { resp ->
            // Graceful fallback if the server hasn't deployed the streaming endpoint yet
            if (resp.code == 404 || resp.code == 405) {
                val fallback = sendMessage(sessionId, content)
                emit(AiStreamEvent.Done(fallback))
                return@flow
            }
            if (!resp.isSuccessful) {
                val rawErr = runCatching { resp.body?.string().orEmpty() }.getOrDefault("")
                val friendly = runCatching {
                    val obj = gson.fromJson(rawErr, JsonObject::class.java)
                    obj.getAsJsonObject("error")?.get("message")?.asString
                        ?: obj.get("message")?.asString
                }.getOrNull()?.takeIf { it.isNotBlank() }
                    ?: "AI Mechanic is temporarily busy. Please try again."
                emit(AiStreamEvent.Error(friendly))
                return@flow
            }

            val source = resp.body?.source() ?: throw IOException("Empty streaming response")
            var currentEvent = "message"
            val dataBuilder = StringBuilder()

            suspend fun dispatchEvent(event: String, data: String) {
                if (data.isBlank()) return
                when (event) {
                    "delta", "message" -> {
                        val delta = runCatching {
                            gson.fromJson(data, JsonObject::class.java)?.get("delta")?.asString
                        }.getOrNull()
                        if (!delta.isNullOrEmpty()) {
                            emit(AiStreamEvent.Delta(delta))
                        }
                    }
                    "done" -> {
                        val msg = runCatching {
                            gson.fromJson(data, AiMessageDto::class.java)
                        }.getOrNull()
                        if (msg != null) {
                            emit(AiStreamEvent.Done(msg))
                        }
                    }
                    "error" -> {
                        val errMsg = runCatching {
                            gson.fromJson(data, JsonObject::class.java)?.get("message")?.asString
                        }.getOrNull() ?: "AI Mechanic is temporarily busy. Please try again."
                        emit(AiStreamEvent.Error(errMsg))
                    }
                }
            }

            while (!source.exhausted()) {
                val line = source.readUtf8Line() ?: break
                when {
                    line.startsWith("event:") -> currentEvent = line.substring(6).trim()
                    line.startsWith("data:") -> {
                        if (dataBuilder.isNotEmpty()) dataBuilder.append('\n')
                        dataBuilder.append(line.substring(5).trim())
                    }
                    line.isEmpty() -> {
                        dispatchEvent(currentEvent, dataBuilder.toString())
                        dataBuilder.clear()
                        currentEvent = "message"
                    }
                }
            }
            if (dataBuilder.isNotEmpty()) {
                dispatchEvent(currentEvent, dataBuilder.toString())
            }
        }
    }.flowOn(Dispatchers.IO)
}
