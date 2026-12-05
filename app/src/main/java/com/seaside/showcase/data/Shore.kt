package com.seaside.showcase.data

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable

/** Three moods drive the filter chips and the metric copy. Purely decorative. */
enum class Mood { CALM, WILD, GOLDEN }

@Immutable
data class Shore(
    val id: String,
    val title: String,
    val place: String,
    val caption: String,
    val mood: Mood,
    val temperature: Int,
    val windKnots: Int,
    @DrawableRes val imageRes: Int
) {
    /** "Low Tide, 06:12" -> "LOW TIDE · 06:12" for the hero pill. */
    val pill: String get() = title.uppercase().replace(",", " ·")

    /** "Low Tide, 06:12" -> "06:12" for the third metric. */
    val timeOfDay: String get() = title.substringAfter(", ").trim()

    val moodLabel: String
        get() = when (mood) {
            Mood.CALM -> "Calm water"
            Mood.WILD -> "Heavy surf"
            Mood.GOLDEN -> "Golden hour"
        }

    val windLabel: String
        get() = when (mood) {
            Mood.CALM -> "Offshore"
            Mood.WILD -> "Onshore"
            Mood.GOLDEN -> "Light air"
        }

    val tideLabel: String
        get() = if (title.startsWith("Low")) "Low tide" else "Tide turning"
}
