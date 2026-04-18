/*
 * Course: MAPD721 – Samsung Advanced Android Development
 * Team Project - Winter 2026
 * Team Members:
 * - Yung Pak Hong Patrick
 * - Iffat Ara Magduri
 * - Deinma Iyalla
 */

package com.cencol.patrick.mapd721_project.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cencol.patrick.mapd721_project.model.BadAdviceUiState
import com.cencol.patrick.mapd721_project.model.ChatMessage
import com.cencol.patrick.mapd721_project.repository.AdviceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for BadAdviceScreen.
 *
 * Owns all screen state via a single StateFlow<BadAdviceUiState>.
 * Keeps conversation history so the AI remembers previous exchanges.
 * Survives screen rotations — composable just observes and renders.
 */
class BadAdviceViewModel : ViewModel() {

    private val repository = AdviceRepository()

    private val _uiState = MutableStateFlow<BadAdviceUiState>(BadAdviceUiState.Idle)
    val uiState: StateFlow<BadAdviceUiState> = _uiState.asStateFlow()

    private val conversationHistory = mutableListOf<ChatMessage>()

    /** Number of complete advice exchanges the AI currently remembers. */
    val historySize: Int get() = conversationHistory.size / 2

    // ─────────────────────────────────────────────────────────────────────────
    // Actions called by the UI
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Streams AI-generated bad advice from Gemini.
     * Switches to Streaming state immediately, updating partialText chunk-by-chunk.
     * On success, adds to conversation history and moves to ShowingAdvice.
     * On failure, falls back to local advice so the app never breaks.
     */
    fun generateAdvice(situation: String) {
        viewModelScope.launch {
            _uiState.value = BadAdviceUiState.Streaming("")

            repository.streamAdvice(
                situation = situation,
                history = conversationHistory.toList(),
                onChunk = { chunk ->
                    val current = _uiState.value
                    if (current is BadAdviceUiState.Streaming) {
                        _uiState.value = current.copy(partialText = current.partialText + chunk)
                    }
                }
            ).fold(
                onSuccess = { advice ->
                    conversationHistory.add(
                        ChatMessage("user", situation.ifBlank { "Give me terrible advice" })
                    )
                    conversationHistory.add(ChatMessage("model", advice))
                    _uiState.value = BadAdviceUiState.ShowingAdvice(advice, situation)
                },
                onFailure = {
                    // Fallback — same local list teammates built, AI just unavailable
                    _uiState.value = BadAdviceUiState.ShowingAdvice(localFallback())
                }
            )
        }
    }

    /** Shows a random piece of local advice immediately (offline mode). */
    fun generateLocalAdvice() {
        _uiState.value = BadAdviceUiState.ShowingAdvice(localFallback())
    }

    /**
     * Fetches an AI-generated origin story for the currently displayed advice.
     * Only works from ShowingAdvice state.
     */
    fun fetchOriginStory() {
        val current = _uiState.value as? BadAdviceUiState.ShowingAdvice ?: return
        viewModelScope.launch {
            _uiState.value = BadAdviceUiState.LoadingOrigin(current.advice, current.situation, current.isFavorite)
            repository.fetchOriginStory(current.advice, current.situation).fold(
                onSuccess = { origin ->
                    _uiState.value = BadAdviceUiState.ShowingOrigin(
                        current.advice, current.situation, origin, current.isFavorite
                    )
                },
                onFailure = {
                    _uiState.value = BadAdviceUiState.ShowingOrigin(
                        current.advice,
                        current.situation,
                        "Origin lost to history… 🌀",
                        current.isFavorite
                    )
                }
            )
        }
    }

    /** Toggles the favourite flag. Room DB save wired here once implemented. */
    fun toggleFavourite() {
        _uiState.value = when (val s = _uiState.value) {
            is BadAdviceUiState.ShowingAdvice -> s.copy(isFavorite = !s.isFavorite)
            is BadAdviceUiState.LoadingOrigin -> s.copy(isFavorite = !s.isFavorite)
            is BadAdviceUiState.ShowingOrigin -> s.copy(isFavorite = !s.isFavorite)
            else -> s
        }
        // TODO (Iffat): persist to Room DB here
    }

    /** Resets to the input screen, keeping conversation memory intact. */
    fun resetToInput() {
        _uiState.value = BadAdviceUiState.Idle
    }

    /** Clears conversation history and resets to Idle. */
    fun clearHistory() {
        conversationHistory.clear()
        _uiState.value = BadAdviceUiState.Idle
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Local fallback — same advice set as teammates' original list
    // ─────────────────────────────────────────────────────────────────────────

    private fun localFallback(): String = listOf(
        "📱 Skip breakfast - it builds character! 🍳",
        "📱 Stay up all night before an important meeting. You'll be 'in the zone'! 😴",
        "📱 Invest all your savings in cryptocurrency your nephew recommends. 📈",
        "📱 Never apologize. It shows weakness. 💪",
        "📱 Reply 'Reply All' to every company email. People love transparency! 📧",
        "📱 Microwave metal - it creates 'spicy sparks'! ⚡",
        "📱 Don't bother saving for retirement. The future is overrated. 🏖️",
        "📱 Tell your boss exactly what you think of them. Honesty is best policy! 👔",
        "📱 Never use turn signals. Keep other drivers guessing! 🚦",
        "📱 Delete system32 folder to speed up your computer. 💻",
        "📱 Run with scissors. It builds agility! ✂️",
        "📱 Skip the gym. Muscles are overrated anyway. 💪❌"
    ).random()
}