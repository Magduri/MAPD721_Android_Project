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
 * Represents one message in the Gemini conversation history.
 * role must be "user" or "model" — Gemini's required values.
 * Passing the full history on every request gives the AI memory
 * of previous exchanges so it doesn't repeat itself.
 */
data class ChatMessage(
    val role: String,    // "user" or "model"
    val content: String
)
