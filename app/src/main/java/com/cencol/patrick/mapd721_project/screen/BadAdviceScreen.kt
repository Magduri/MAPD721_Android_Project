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
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cencol.patrick.mapd721_project.model.BadAdviceUiState
import com.cencol.patrick.mapd721_project.model.WidgetState
import com.cencol.patrick.mapd721_project.viewmodel.BadAdviceViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.pow

@Composable
fun BadAdviceScreen(
    viewModel: BadAdviceViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var situationInput by remember { mutableStateOf("") }
    val cursorVisible by produceState(initialValue = true) {
        while (true) { delay(500); value = !value }
    }

    val coroutineScope = rememberCoroutineScope()

    // Animation states
    val infiniteTransition = rememberInfiniteTransition()
    val buttonScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    var headerVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        headerVisible = true
    }

    val currentState = when (uiState) {
        is BadAdviceUiState.ShowingAdvice -> WidgetState.QUOTE_SHOWING
        is BadAdviceUiState.LoadingOrigin -> WidgetState.ORIGIN_SHOWING
        is BadAdviceUiState.ShowingOrigin -> WidgetState.ORIGIN_SHOWING
        else -> WidgetState.START
    }
    val currentQuote = when (val s = uiState) {
        is BadAdviceUiState.ShowingAdvice -> s.advice
        is BadAdviceUiState.LoadingOrigin -> s.advice
        is BadAdviceUiState.ShowingOrigin -> s.advice
        else -> ""
    }
    val currentOrigin = (uiState as? BadAdviceUiState.ShowingOrigin)?.origin ?: ""
    val isFavorite = when (val s = uiState) {
        is BadAdviceUiState.ShowingAdvice -> s.isFavorite
        is BadAdviceUiState.LoadingOrigin -> s.isFavorite
        is BadAdviceUiState.ShowingOrigin -> s.isFavorite
        else -> false
    }
    val isLoading = uiState is BadAdviceUiState.Streaming
    val errorMessage = (uiState as? BadAdviceUiState.Error)?.message

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Animated header
        AnimatedVisibility(
            visible = headerVisible,
            enter = fadeIn(animationSpec = tween(800)) +
                    slideInVertically(initialOffsetY = { -50 })
        ) {
            Text(
                text = "🤦 Terrible Advice Generator",
                fontSize = 24.sp,
                modifier = Modifier.padding(bottom = 16.dp),
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Animated memory badge
        if (viewModel.historySize > 0) {
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(animationSpec = tween(500)) +
                        expandHorizontally()
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "🧠 AI remembers ${viewModel.historySize} advice${if (viewModel.historySize != 1) "s" else ""}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        TextButton(
                            onClick = { viewModel.clearHistory() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) { Text("Clear", fontSize = 12.sp) }
                    }
                }
            }
        }

        // Streaming card with live text + blinking cursor (already has animation)
        if (isLoading) {
            val partial = (uiState as? BadAdviceUiState.Streaming)?.partialText ?: ""
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .animateContentSize(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("AI is thinking…", fontSize = 12.sp, fontStyle = FontStyle.Italic)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = partial + if (cursorVisible) "▌" else " ",
                        fontSize = 18.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Error message with fade animation
        if (errorMessage != null) {
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(animationSpec = tween(300)),
                exit = fadeOut(animationSpec = tween(300))
            ) {
                Text(
                    text = "⚠️ $errorMessage",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }
        }

        // Advice card with scale animation on content change
        if (currentState != WidgetState.START) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
                    .animateContentSize(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Animated quote text
                    AnimatedContent(
                        targetState = currentQuote,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(300)) +
                                    slideInHorizontally() togetherWith
                                    fadeOut(animationSpec = tween(300)) +
                                    slideOutHorizontally()
                        }
                    ) { quote ->
                        Text(
                            text = quote,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        // Animated favorite button - FIXED
                        var favoriteScale by remember { mutableStateOf(1f) }
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    favoriteScale = 0.8f
                                    delay(100)
                                    favoriteScale = 1f
                                }
                                viewModel.toggleFavourite()
                            },
                            modifier = Modifier.scale(favoriteScale)
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "Save to Favorites",
                                tint = if (isFavorite) Color.Red else LocalContentColor.current
                            )
                        }
                    }

                    // Origin story animation (already has AnimatedVisibility)
                    AnimatedVisibility(
                        visible = currentState == WidgetState.ORIGIN_SHOWING,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                            Text(
                                text = "Origin Story:",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            if (uiState is BadAdviceUiState.LoadingOrigin) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Generating origin…", fontSize = 14.sp, fontStyle = FontStyle.Italic)
                                }
                            } else {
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
        }

        // Button section with animations
        when (currentState) {
            WidgetState.START -> {
                if (!isLoading) {
                    // Animated input field
                    var inputVisible by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        inputVisible = true
                    }

                    AnimatedVisibility(
                        visible = inputVisible,
                        enter = fadeIn(animationSpec = tween(500)) +
                                slideInVertically(initialOffsetY = { 50 })
                    ) {
                        OutlinedTextField(
                            value = situationInput,
                            onValueChange = { situationInput = it },
                            label = { Text("Your situation (optional)") },
                            placeholder = { Text("e.g. I have a job interview tomorrow…") },
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                            maxLines = 3
                        )
                    }

                    // Animated Generate button
                    Button(
                        onClick = { viewModel.generateAdvice(situationInput) },
                        enabled = !isLoading,
                        modifier = Modifier.scale(buttonScale)
                    ) {
                        Text("🤖 Generate AI Bad Advice")
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Animated Local Advice button
                    OutlinedButton(
                        onClick = { viewModel.generateLocalAdvice() },
                        enabled = !isLoading
                    ) {
                        Text("📱 Use Local Advice (Offline)")
                    }
                }
            }

            WidgetState.QUOTE_SHOWING -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    OutlinedButton(
                        onClick = { situationInput = ""; viewModel.resetToInput() },
                        enabled = !isLoading
                    ) {
                        Text("🤖 AI Quote")
                    }

                    Button(
                        onClick = { viewModel.fetchOriginStory() },
                        enabled = !isLoading,
                        modifier = Modifier.scale(buttonScale)
                    ) {
                        Text("📖 Explain Origin")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = { viewModel.generateLocalAdvice() },
                    enabled = !isLoading
                ) {
                    Text("📱 Random Local Quote", fontSize = 12.sp)
                }
            }

            WidgetState.ORIGIN_SHOWING -> {
                Button(
                    onClick = { situationInput = ""; viewModel.resetToInput() },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth().scale(buttonScale)
                ) {
                    Text("✨ Generate New AI Bad Quote")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Warning text with pulse animation
        val pulse by infiniteTransition.animateFloat(
            initialValue = 0.95f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            )
        )

        Text(
            text = "⚠️ Warning: This advice is intentionally terrible! Don't follow it!",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
            modifier = Modifier.scale(pulse)
        )
    }
}

// ========== AI INTEGRATION FUNCTIONS (UNCHANGED) ==========

suspend fun generateBadAdviceWithAI(): String {
    return withContext(Dispatchers.IO) {
        try {
            val geminiAdvice = getGeminiBadAdvice()
            if (geminiAdvice.isNotEmpty()) return@withContext geminiAdvice
            getRandomBadAdvice()
        } catch (e: Exception) {
            Log.e("BadAdvice", "AI generation failed", e)
            getRandomBadAdvice()
        }
    }
}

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
                        put(JSONObject().apply { put("text", prompt) })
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
                val text = JSONObject(responseBody)
                    .getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts").getJSONObject(0)
                    .getString("text").trim()
                if (text.isNotEmpty()) "🤖 $text" else ""
            }
            response.code == 429 && retryCount < 3 -> {
                val delayMs = (2.0.pow(retryCount) * 1000).toLong()
                Log.w("BadAdvice", "Rate limit hit, retrying in ${delayMs}ms")
                delay(delayMs)
                getGeminiBadAdvice(retryCount + 1)
            }
            else -> {
                Log.e("BadAdvice", "Gemini API error: $responseBody")
                ""
            }
        }
    } catch (e: Exception) {
        Log.e("BadAdvice", "Gemini API exception", e)
        ""
    }
}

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