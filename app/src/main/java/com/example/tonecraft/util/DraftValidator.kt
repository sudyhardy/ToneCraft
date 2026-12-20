package com.example.tonecraft.util

/**
 * Validation rules & char/word limits. Pure Kotlin — JUnit target.
 */
object DraftValidator {

    const val MIN_CHARS = 3
    const val SOFT_WARN_CHARS = 500
    const val MAX_CHARS = 1000

    data class ValidationResult(
        val isValid: Boolean,
        val trimmedText: String,
        val errorMessage: String? = null,
        val isNearLimit: Boolean = false
    )

    fun validate(raw: String?): ValidationResult {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) {
            return ValidationResult(
                isValid = false,
                trimmedText = "",
                errorMessage = "Write at least a few words to rewrite"
            )
        }
        if (trimmed.length < MIN_CHARS) {
            return ValidationResult(
                isValid = false,
                trimmedText = trimmed,
                errorMessage = "Write at least a few words to rewrite"
            )
        }
        if (trimmed.length > MAX_CHARS) {
            return ValidationResult(
                isValid = false,
                trimmedText = trimmed,
                errorMessage = "Keep your draft under $MAX_CHARS characters"
            )
        }
        return ValidationResult(
            isValid = true,
            trimmedText = trimmed,
            isNearLimit = trimmed.length >= SOFT_WARN_CHARS
        )
    }

    fun characterCount(raw: String?): Int = raw?.length ?: 0
}
