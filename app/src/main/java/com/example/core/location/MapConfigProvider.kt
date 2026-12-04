package com.example.core.location

import com.example.BuildConfig

class DefaultMapConfiguration(
    private val rawApiKey: String = BuildConfig.MAPS_API_KEY
) : MapConfiguration {

    override val isLiveMapConfigured: Boolean
        get() = isValidConfiguredApiKey(rawApiKey)

    override val statusSummary: String
        get() = if (isLiveMapConfigured) {
            "Google Maps SDK key configured via BuildConfig."
        } else {
            "MAPS_API_KEY is not configured in AI Studio Secrets. Displaying honest offline coordinate fallback."
        }

    companion object {
        private val placeholderTokens = setOf(
            "MY_MAPS_API_KEY",
            "YOUR_MAPS_API_KEY",
            "YOUR_API_KEY",
            "REPLACE_ME",
            "MAPS_API_KEY",
            "\${MAPS_API_KEY}",
            "NULL"
        )

        fun isValidConfiguredApiKey(key: String?): Boolean {
            val trimmed = key?.trim().orEmpty()
            if (trimmed.length < 10) return false
            val upper = trimmed.uppercase()
            return placeholderTokens.none { upper == it || upper.startsWith("MY_") || upper.startsWith("YOUR_") }
        }
    }
}
