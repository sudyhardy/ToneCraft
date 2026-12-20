package com.example.tonecraft.data

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

enum class Tone(val displayName: String, val promptKeyword: String) {
    PROFESSIONAL("Professional", "professional and polished"),
    FRIENDLY("Friendly", "warm and friendly"),
    CONCISE("Concise", "concise and direct"),
    POLITE_DECLINE("Polite Decline", "polite decline")
}

enum class LengthLevel(val displayName: String, val promptKeyword: String, val sliderValue: Float) {
    SHORTER("Shorter", "shorter and tighter", 0f),
    BALANCED("Balanced", "balanced length", 1f),
    DETAILED("Detailed", "more detailed and complete", 2f);

    companion object {
        fun fromSlider(value: Float): LengthLevel = when {
            value < 0.5f -> SHORTER
            value < 1.5f -> BALANCED
            else -> DETAILED
        }
    }
}

@Parcelize
data class RewriteRequest(
    val originalText: String,
    val tone: Tone,
    val lengthLevel: LengthLevel
) : Parcelable

@Parcelize
data class RewriteResult(
    val id: String,
    val originalText: String,
    val rewrittenText: String,
    val tone: Tone,
    val lengthLevel: LengthLevel,
    val createdAtMillis: Long
) : Parcelable

sealed class RewriteOutcome {
    data class Success(val result: RewriteResult) : RewriteOutcome()
    data class Error(val message: String, val isRetryable: Boolean = true) : RewriteOutcome()
}
