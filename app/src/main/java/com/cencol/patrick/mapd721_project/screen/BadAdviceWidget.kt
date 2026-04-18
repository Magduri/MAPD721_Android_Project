/*
 * Course: MAPD721 – Samsung Advanced Android Development
 * Team Project - Winter 2026
 * Team Members:
 * - Yung Pak Hong Patrick
 * - Iffat Ara Magduri
 * - Deinma Iyalla
 */

package com.cencol.patrick.mapd721_project

import android.content.Context
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.*
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.color.ColorProvider
import androidx.glance.layout.*
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.*
import androidx.work.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

// ── Teammates' original key — kept as-is ─────────────────────────────────────
val adviceKey = stringPreferencesKey("saved_bad_advice")

// ── New keys for polish and auto-refresh ─────────────────────────────────────
private val lastUpdateKey = longPreferencesKey("widget_last_update")
private val isLoadingKey  = stringPreferencesKey("widget_is_loading")

// ── WorkManager constants ─────────────────────────────────────────────────────
internal const val WIDGET_WORK_NAME = "bad_advice_auto_refresh"
internal const val REFRESH_SECONDS  = 10L

// ── Groq constants ────────────────────────────────────────────────────────────
private const val GROQ_MODEL = "llama-3.1-8b-instant"
private const val GROQ_URL   = "https://api.groq.com/openai/v1/chat/completions"

// ── Polished dark colour palette ──────────────────────────────────────────────
private object WidgetColors {
    val background = ColorProvider(Color(0xFF1C1B2E), Color(0xFF0E0D1A))
    val surface    = ColorProvider(Color(0xFF2A2840), Color(0xFF1A1830))
    val accent     = ColorProvider(Color(0xFFBB86FC), Color(0xFFCF6679))
    val teal       = ColorProvider(Color(0xFF03DAC6), Color(0xFF00BFA5))
    val textMain   = ColorProvider(Color(0xFFF1F0F6), Color(0xFFEEECFC))
    val textMuted  = ColorProvider(Color(0xFF9E9DB8), Color(0xFF7E7D98))
}

// 2. The visual layout of the widget
class BadAdviceWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs         = currentState<Preferences>()
            val currentAdvice = prefs[adviceKey]    ?: "Need Terrible Advice?"
            val lastUpdate    = prefs[lastUpdateKey] ?: 0L
            val isLoading     = prefs[isLoadingKey] == "true"

            val timeAgo = when {
                lastUpdate <= 0 -> ""
                else -> {
                    val s = (System.currentTimeMillis() - lastUpdate) / 1000
                    when { s < 5 -> "just now"; s < 60 -> "${s}s ago"; else -> "${s / 60}m ago" }
                }
            }

            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(WidgetColors.background)
                    .cornerRadius(20.dp)
                    .clickable(actionRunCallback<GenerateAdviceCallback>()),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = GlanceModifier
                            .background(WidgetColors.surface)
                            .cornerRadius(20.dp)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "🤦  BAD ADVICE  ·  AI",
                            style = TextStyle(
                                color = WidgetColors.accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Spacer(GlanceModifier.height(10.dp))

                    if (isLoading) {
                        Text(
                            text = "✨ Generating terrible advice…",
                            style = TextStyle(
                                color = WidgetColors.textMuted,
                                fontSize = 13.sp,
                                fontStyle = FontStyle.Italic,
                                textAlign = TextAlign.Center
                            )
                        )
                    } else {
                        Text(
                            text = currentAdvice,
                            style = TextStyle(
                                color = WidgetColors.textMain,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            ),
                            maxLines = 5
                        )
                    }

                    Spacer(GlanceModifier.height(12.dp))

                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "⟳ Tap to refresh",
                            style = TextStyle(color = WidgetColors.teal, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        )
                        if (timeAgo.isNotEmpty()) {
                            Text(
                                text = "  ·  $timeAgo",
                                style = TextStyle(color = WidgetColors.textMuted, fontSize = 10.sp)
                            )
                        }
                    }

                    Spacer(GlanceModifier.height(3.dp))
                    Text(
                        text = "Auto-refreshes every ${REFRESH_SECONDS}s",
                        style = TextStyle(color = WidgetColors.textMuted, fontSize = 9.sp)
                    )
                }
            }
        }
    }
}

// 3. The Broadcast Receiver
class BadAdviceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BadAdviceWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleWidgetRefresh(context, delaySeconds = 0L)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WorkManager.getInstance(context).cancelUniqueWork(WIDGET_WORK_NAME)
    }
}

// 4. Tap callback
class GenerateAdviceCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[isLoadingKey] = "true"
        }
        BadAdviceWidget().update(context, glanceId)
        fetchAndUpdateAllWidgets(context)
        forceWidgetRefresh(context)
    }
}

// ── WorkManager scheduling ────────────────────────────────────────────────────

internal fun scheduleWidgetRefresh(context: Context, delaySeconds: Long = REFRESH_SECONDS) {
    val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
        .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
        .setConstraints(
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
        )
        .build()
    WorkManager.getInstance(context)
        .enqueueUniqueWork(WIDGET_WORK_NAME, ExistingWorkPolicy.KEEP, request)
}

internal fun forceWidgetRefresh(context: Context, delaySeconds: Long = 0L) {
    val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
        .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
        .setConstraints(
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
        )
        .build()
    WorkManager.getInstance(context)
        .enqueueUniqueWork(WIDGET_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
}

// ── Shared fetch + update ─────────────────────────────────────────────────────

suspend fun fetchAndUpdateAllWidgets(context: Context) {
    val manager = GlanceAppWidgetManager(context)
    val ids     = manager.getGlanceIds(BadAdviceWidget::class.java)
    if (ids.isEmpty()) return

    val advice = fetchAdviceFromGroq()

    ids.forEach { id ->
        updateAppWidgetState(context, id) { prefs ->
            if (advice != null) {
                prefs[adviceKey]     = advice
                prefs[lastUpdateKey] = System.currentTimeMillis()
            }
            prefs[isLoadingKey] = "false"
        }
        BadAdviceWidget().update(context, id)
    }
}

/** Direct Groq API call for the widget — free, fast, no quota issues. */
private suspend fun fetchAdviceFromGroq(): String? = withContext(Dispatchers.IO) {
    try {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        val messages = JSONArray().apply {
            put(JSONObject().apply {
                put("role", "system")
                put("content", "You are a terrible advice generator. Give ONE short, funny, obviously bad piece of advice under 100 characters. Plain text only.")
            })
            put(JSONObject().apply {
                put("role", "user")
                put("content", "Give me one piece of terrible advice.")
            })
        }

        val body = JSONObject().apply {
            put("model", GROQ_MODEL)
            put("max_tokens", 100)
            put("temperature", 1.1)
            put("messages", messages)
        }

        val request = Request.Builder()
            .url(GROQ_URL)
            .addHeader("Authorization", "Bearer ${ApiKeys.GROQ_API_KEY}")
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                Log.e("Widget", "Groq ${response.code}")
                return@withContext null
            }
            val responseBody = response.body?.string() ?: return@withContext null
            JSONObject(responseBody)
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
                .trim()
        }

    } catch (e: Exception) {
        Log.e("Widget", "fetchAdviceFromGroq failed", e)
        null
    }
}