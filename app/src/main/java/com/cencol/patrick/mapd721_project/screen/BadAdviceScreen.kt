/*
 * Course: MAPD721 – Samsung Advanced Android Development
 * Team Project - Winter 2026
 * Team Members:
 * - Yung Pak Hong Patrick
 * - Iffat Ara Magduri
 * - Deinma Iyalla
 */

package com.cencol.patrick.mapd721_project

import android.util.Log
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.cencol.patrick.mapd721_project.model.WidgetState
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.pow
import kotlinx.coroutines.delay

@Composable
fun BadAdviceScreen() {
    var currentState by remember { mutableStateOf(WidgetState.START) }
    var currentQuote by remember { mutableStateOf("") }
    var currentOrigin by remember { mutableStateOf("") }
    var isFavorite by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "🤦 Terrible Advice Generator",
            fontSize = 24.sp,
            modifier = Modifier.padding(bottom = 32.dp),
            color = MaterialTheme.colorScheme.primary
        )

        // Loading indicator
        if (isLoading) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Error message
        if (errorMessage != null) {
            Text(
                text = "⚠️ $errorMessage",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        // --- ADVICE CARD ---
        if (currentState != WidgetState.START) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
                    .animateContentSize(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = currentQuote,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = {
                            // Share via Bluetooth - Partner to implement
                            // For now, show a toast or snackbar
                        }) {
                            Icon(Icons.Filled.Share, contentDescription = "Share via Bluetooth")
                        }
                        IconButton(onClick = {
                            isFavorite = !isFavorite
                            // Save to Room Database - Partner to implement
                        }) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "Save to Favorites",
                                tint = if (isFavorite) Color.Red else LocalContentColor.current
                            )
                        }
                    }

                    // The Origin Story Animation
                    AnimatedVisibility(
                        visible = currentState == WidgetState.ORIGIN_SHOWING,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column {
                            Divider(modifier = Modifier.padding(vertical = 12.dp))
                            Text(
                                text = "Origin Story:",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            Text(
                                text = currentOrigin,
                                fontSize = 16.sp,
                                fontStyle = FontStyle.Italic
                            )
                        }
                    }
                }
            }
        }

        // --- BUTTONS BASED ON STATE ---
        when (currentState) {
            WidgetState.START -> {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            isLoading = true
                            errorMessage = null
                            val result = generateBadAdviceWithAI()
                            if (result.isNotEmpty()) {
                                currentQuote = result
                                currentState = WidgetState.QUOTE_SHOWING
                                isFavorite = false
                            } else {
                                errorMessage = "Failed to generate advice. Try again."
                            }
                            isLoading = false
                        }
                    },
                    enabled = !isLoading
                ) {
                    Text("🤖 Generate AI Bad Advice")
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        currentQuote = getRandomBadAdvice()
                        currentState = WidgetState.QUOTE_SHOWING
                        isFavorite = false
                        errorMessage = null
                    },
                    enabled = !isLoading
                ) {
                    Text("📱 Use Local Advice (Offline)")
                }
            }

            WidgetState.QUOTE_SHOWING -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                isLoading = true
                                errorMessage = null
                                val result = generateBadAdviceWithAI()
                                if (result.isNotEmpty()) {
                                    currentQuote = result
                                    currentState = WidgetState.QUOTE_SHOWING
                                    isFavorite = false
                                    currentOrigin = ""
                                } else {
                                    errorMessage = "Failed to generate advice. Try local instead."
                                    currentQuote = getRandomBadAdvice()
                                }
                                isLoading = false
                            }
                        },
                        enabled = !isLoading
                    ) {
                        Text("🤖 AI Quote")
                    }

                    Button(
                        onClick = {
                            // Generate origin story
                            currentOrigin = getRandomOriginStory()
                            currentState = WidgetState.ORIGIN_SHOWING
                        },
                        enabled = !isLoading
                    ) {
                        Text("📖 Explain Origin")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Local quote button as secondary option
                TextButton(
                    onClick = {
                        currentQuote = getRandomBadAdvice()
                        currentState = WidgetState.QUOTE_SHOWING
                        isFavorite = false
                        currentOrigin = ""
                    },
                    enabled = !isLoading
                ) {
                    Text("📱 Random Local Quote", fontSize = 12.sp)
                }
            }

            WidgetState.ORIGIN_SHOWING -> {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            isLoading = true
                            errorMessage = null
                            val result = generateBadAdviceWithAI()
                            if (result.isNotEmpty()) {
                                currentQuote = result
                                currentState = WidgetState.QUOTE_SHOWING
                                isFavorite = false
                                currentOrigin = ""
                            } else {
                                errorMessage = "Failed to generate advice. Try local instead."
                                currentQuote = getRandomBadAdvice()
                                currentState = WidgetState.QUOTE_SHOWING
                            }
                            isLoading = false
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("✨ Generate New AI Bad Quote")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Warning text
        Text(
            text = "⚠️ Warning: This advice is intentionally terrible! Don't follow it!",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center
        )
    }
}

// ========== AI INTEGRATION FUNCTIONS ==========

// Main function to generate bad advice using AI
suspend fun generateBadAdviceWithAI(): String {
    return withContext(Dispatchers.IO) {
        try {
            // Try Google Gemini AI first
            val geminiAdvice = getGeminiBadAdvice()
            if (geminiAdvice.isNotEmpty()) {
                return@withContext geminiAdvice
            }

            // Fallback to local database
            getRandomBadAdvice()
        } catch (e: Exception) {
            Log.e("BadAdvice", "AI generation failed", e)
            getRandomBadAdvice()
        }
    }
}

// Google Gemini AI Integration
private suspend fun getGeminiBadAdvice(retryCount: Int = 0): String {
    return try {
        val apiKey = ApiKeys.GEMINI_API_KEY

        if (apiKey == "YOUR_GEMINI_API_KEY_HERE" || apiKey.isEmpty()) {
            Log.w("BadAdvice", "Gemini API key not configured")
            return ""
        }

        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash-lite:generateContent?key=$apiKey"

        val prompt = """Generate ONE short, funny, intentionally terrible piece of advice. 
            Make it humorous but obviously bad advice that no one should actually follow.
            Keep it under 150 characters. Be creative and witty.
            Now generate a unique one:"""

        val jsonBody = JSONObject().apply {
            put("contents", org.json.JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", org.json.JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.9)
                put("maxOutputTokens", 50)
            })
        }

        val request = Request.Builder()
            .url(url)
            .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
            .build()

        val response = client.newCall(request).execute()
        val responseBody = response.body?.string()

        when {
            response.isSuccessful && responseBody != null -> {
                val jsonResponse = JSONObject(responseBody)
                val text = jsonResponse.getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                    .trim()

                return if (text.isNotEmpty()) {
                    "🤖 $text"
                } else {
                    ""
                }
            }
            response.code == 429 && retryCount < 3 -> {
                val delayMs = (2.0.pow(retryCount) * 1000).toLong()
                Log.w("BadAdvice", "Rate limit hit, retrying in ${delayMs}ms")
                delay(delayMs)
                return getGeminiBadAdvice(retryCount + 1)
            }
            else -> {
                Log.e("BadAdvice", "Gemini API error: $responseBody")
                return ""
            }
        }
    } catch (e: Exception) {
        Log.e("BadAdvice", "Gemini API exception", e)
        return ""
    }
}

// Local database of intentionally bad advice (fallback)
private fun getRandomBadAdvice(): String {
    val badAdviceList = listOf(
        "Skip breakfast - it builds character! 🍳",
        "Stay up all night before an important meeting. You'll be 'in the zone'! 😴",
        "Invest all your savings in cryptocurrency your nephew recommends. 📈",
        "Never apologize. It shows weakness. 💪",
        "If someone cuts you off in traffic, follow them home to discuss it. 🚗",
        "Microwave metal - it creates 'spicy sparks'! ⚡",
        "Use your roommate's toothbrush to clean the toilet. They won't notice. 🪥",
        "Reply 'Reply All' to every company email. People love transparency! 📧",
        "Don't bother saving for retirement. The future is overrated. 🏖️",
        "Use your emergency fund to buy a boat. YOLO! 🚤",
        "Tell your boss exactly what you think of them. Honesty is best policy! 👔",
        "Never use turn signals. Keep other drivers guessing! 🚦",
        "Eat fast food for every meal. You're saving time for things that matter! 🍔",
        "Delete system32 folder to speed up your computer. 💻",
        "If you're late, just blame someone else. It works every time! ⏰",
        "Always interrupt people mid-sentence. Your thoughts are more important! 🗣️",
        "Put metal in the microwave. What's the worst that could happen? 🔥",
        "Never read terms and conditions. Who has time for that? 📜",
        "Run with scissors. It builds agility! ✂️",
        "Skip the gym. Muscles are overrated anyway. 💪❌"
    )

    return "📱 ${badAdviceList.random()}"
}

// Random origin stories for the advice
private fun getRandomOriginStory(): String {
    val originStories = listOf(
        "Originally whispered by a sleep-deprived raccoon in an alley behind a 7-Eleven.",
        "Found scribbled on a napkin at 3 AM inside a Waffle House.",
        "Once told by a 'life coach' who was later arrested for fraud.",
        "Originally posted on a Reddit thread titled 'What's the worst advice you've ever received?'",
        "Handed down through generations of terrible decision-makers.",
        "Reportedly said by a CEO moments before his company went bankrupt.",
        "Originally tweeted by an anonymous account that was suspended shortly after.",
        "Found in a fortune cookie that was clearly manufactured on a Monday.",
        "Once used as a pickup line that miraculously worked (the results were disastrous).",
        "Allegedly spoken by a gambling addict who 'had a feeling about this one'."
    )
    return originStories.random()
}