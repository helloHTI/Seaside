package com.seaside.showcase.data

import com.seaside.showcase.R

/** The whole "collection": six hard-coded photographs, no backend, no storage. */
val SHORES: List<Shore> = listOf(
    Shore(
        id = "shore_01",
        title = "Low Tide, 06:12",
        place = "Praia da Luz",
        caption = "Water pulls back to leave a mirror of the sky on the sand, and the day has not started yet.",
        mood = Mood.CALM,
        temperature = 18,
        windKnots = 7,
        imageRes = R.drawable.shore_01
    ),
    Shore(
        id = "shore_02",
        title = "Fog Bank, 17:48",
        place = "Hellnar",
        caption = "Basalt cliffs go one shade of blue and then disappear, one after another, into the sea fog.",
        mood = Mood.CALM,
        temperature = 12,
        windKnots = 5,
        imageRes = R.drawable.shore_02
    ),
    Shore(
        id = "shore_03",
        title = "Heavy Surf, 14:20",
        place = "Land's End",
        caption = "A grey sea arrives in whole walls of water, and the rocks take every one of them without flinching.",
        mood = Mood.WILD,
        temperature = 14,
        windKnots = 26,
        imageRes = R.drawable.shore_03
    ),
    Shore(
        id = "shore_04",
        title = "Golden Hour, 19:05",
        place = "Nazaré",
        caption = "The sun sits on the horizon line and lays one warm road of light straight down the wet sand.",
        mood = Mood.GOLDEN,
        temperature = 24,
        windKnots = 9,
        imageRes = R.drawable.shore_04
    ),
    Shore(
        id = "shore_05",
        title = "Foam Study, 08:40",
        place = "Fuerteventura",
        caption = "A retreating tide leaves lace on dark sand, drawn once and never again in quite the same way.",
        mood = Mood.WILD,
        temperature = 20,
        windKnots = 22,
        imageRes = R.drawable.shore_05
    ),
    Shore(
        id = "shore_06",
        title = "Blue Hour, 21:12",
        place = "Cape Cod",
        caption = "One lamp comes on above a long-exposure sea, and the last band of orange gives up on the sky.",
        mood = Mood.GOLDEN,
        temperature = 15,
        windKnots = 4,
        imageRes = R.drawable.shore_06
    )
)
