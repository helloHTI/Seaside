package com.seaside.showcase.util

/** "21° · 9 kn" – the only number formatting the app needs. */
fun metricLine(temperature: Int, windKnots: Int): String = "$temperature° · $windKnots kn"

/** "Share target: Messages" */
fun shareConfirmation(target: String): String = "Share target: $target"

/** "2 shores" – the count popup under a long-pressed filter chip. */
fun shoreCount(count: Int): String = if (count == 1) "1 shore" else "$count shores"

/** "100%" for the motion slider label. */
fun percentLabel(value: Int): String = "$value%"
