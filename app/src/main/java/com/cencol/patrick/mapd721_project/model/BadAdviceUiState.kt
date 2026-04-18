/*
 * Course: MAPD721 – Samsung Advanced Android Development
 * Team Project - Winter 2026
 * Team Members:
 * - Yung Pak Hong Patrick
 * - Iffat Ara Magduri
 * - Deinma Iyalla
 */

package com.cencol.patrick.mapd721_project.model

/**
 * Sealed class representing every possible UI state for the Bad Advice screen.
 *
 * Using a sealed class instead of multiple boolean flags (isLoading, errorMessage, etc.)
 * means the compiler guarantees every state is handled — no impossible combinations.
 *
 * Flow: Idle → Streaming → ShowingAdvice → LoadingOrigin → ShowingOrigin
 *                      ↘ Error (falls back to local advice)
 */
sealed class BadAdviceUiState {

    /** Initial state — situation input field is visible. */
    object Idle : BadAdviceUiState()

    /**
     * AI is streaming a response word-by-word.
     * [partialText] grows with each SSE chunk for the live typing effect.
     */
    data class Streaming(val partialText: String) : BadAdviceUiState()

    /** Full advice received and displayed. [isFavorite] tracks the heart button. */
    data class ShowingAdvice(
        val advice: String,
        val situation: String = "",
        val isFavorite: Boolean = false
    ) : BadAdviceUiState()

    /** "Explain Origin" tapped — waiting for AI origin story. Advice stays visible. */
    data class LoadingOrigin(
        val advice: String,
        val situation: String = "",
        val isFavorite: Boolean = false
    ) : BadAdviceUiState()

    /** Both advice and AI-generated origin story are ready. */
    data class ShowingOrigin(
        val advice: String,
        val situation: String = "",
        val origin: String,
        val isFavorite: Boolean = false
    ) : BadAdviceUiState()

    /** API call failed. [message] shown to user. App falls back to local advice. */
    data class Error(val message: String) : BadAdviceUiState()
}