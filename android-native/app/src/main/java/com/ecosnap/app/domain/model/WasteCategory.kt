package com.ecosnap.app.domain.model

import androidx.compose.ui.graphics.Color

enum class WasteCategory(
    val displayName: String,
    val badgeColor: Color,
    val shortTip: String
) {
    PLASTIC("Plastic", Color(0xFFFFD700), "Rinse & dry bottles"),
    PAPER("Paper", Color(0xFF87CEEB), "Keep dry, flatten"),
    GLASS("Glass", Color(0xFF90EE90), "Remove caps, rinse"),
    METAL("Metal", Color(0xFFC0C0C0), "Crush soda cans"),
    ORGANIC("Organic", Color(0xFF8B4513), "Ideal for compost"),
    E_WASTE("E-Waste", Color(0xFFFF6347), "Drop at e-waste hubs"),
    UNKNOWN("Unknown", Color(0xFF808080), "Check local guide");

    companion object {
        fun fromModelLabel(rawLabel: String?): WasteCategory {
            if (rawLabel.isNullOrBlank()) return UNKNOWN
            val normalized = rawLabel.lowercase().replace(Regex("[\\s_\\-]"), "")
            return when (normalized) {
                "plastic", "plasticbottle", "pet" -> PLASTIC
                "paper", "cardboard" -> PAPER
                "glass" -> GLASS
                "metal" -> METAL
                "organic", "food" -> ORGANIC
                "ewaste", "electronic", "battery", "hazardous" -> E_WASTE
                else -> UNKNOWN
            }
        }

        fun fromPersistedString(value: String?): WasteCategory {
            if (value.isNullOrBlank()) return UNKNOWN
            return entries.firstOrNull {
                it.name.equals(value, ignoreCase = true) ||
                    it.displayName.equals(value, ignoreCase = true)
            } ?: fromModelLabel(value)
        }
    }
}
