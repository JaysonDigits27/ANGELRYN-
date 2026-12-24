package com.example.data

import androidx.compose.ui.graphics.Color
import kotlin.math.abs

data class AvatarColorOption(
    val key: String,
    val label: String,
    val startColor: Color,
    val endColor: Color
)

data class AvatarAnimalOption(
    val key: String,
    val label: String,
    val emoji: String
)

data class ResolvedAvatarStyle(
    val colorKey: String,
    val startColor: Color,
    val endColor: Color,
    val animalKey: String?,
    val emoji: String?
)

val AVATAR_COLOR_OPTIONS: List<AvatarColorOption> = listOf(
    AvatarColorOption("red", "Red", Color(0xFFEF4444), Color(0xFF991B1B)),
    AvatarColorOption("orange", "Orange", Color(0xFFF97316), Color(0xFF9A3412)),
    AvatarColorOption("yellow", "Yellow", Color(0xFFEAB308), Color(0xFFA16207)),
    AvatarColorOption("green", "Green", Color(0xFF22C55E), Color(0xFF15803D)),
    AvatarColorOption("teal", "Teal", Color(0xFF14B8A6), Color(0xFF0F766E)),
    AvatarColorOption("blue", "Blue", Color(0xFF3B82F6), Color(0xFF1D4ED8)),
    AvatarColorOption("indigo", "Indigo", Color(0xFF6366F1), Color(0xFF3730A3)),
    AvatarColorOption("purple", "Purple", Color(0xFFA855F7), Color(0xFF6B21A8)),
    AvatarColorOption("pink", "Pink", Color(0xFFEC4899), Color(0xFF9D174D)),
    AvatarColorOption("rose", "Rose", Color(0xFFF43F5E), Color(0xFF9F1239)),
    AvatarColorOption("emerald", "Emerald", Color(0xFF10B981), Color(0xFF047857)),
    AvatarColorOption("sky", "Sky", Color(0xFF0EA5E9), Color(0xFF0369A1)),
    AvatarColorOption("gold", "Gold", Color(0xFFD97706), Color(0xFF78350F)),
    AvatarColorOption("navy", "Navy", Color(0xFF1E3A8A), Color(0xFF0F1E3D))
)

val AVATAR_ANIMAL_OPTIONS: List<AvatarAnimalOption> = listOf(
    AvatarAnimalOption("cat", "Cat", "🐱"),
    AvatarAnimalOption("dog", "Dog", "🐶"),
    AvatarAnimalOption("fox", "Fox", "🦊"),
    AvatarAnimalOption("owl", "Owl", "🦉"),
    AvatarAnimalOption("bunny", "Bunny", "🐰"),
    AvatarAnimalOption("panda", "Panda", "🐼"),
    AvatarAnimalOption("lion", "Lion", "🦁"),
    AvatarAnimalOption("tiger", "Tiger", "🐯"),
    AvatarAnimalOption("wolf", "Wolf", "🐺"),
    AvatarAnimalOption("bear", "Bear", "🐻"),
    AvatarAnimalOption("koala", "Koala", "🐨"),
    AvatarAnimalOption("penguin", "Penguin", "🐧"),
    AvatarAnimalOption("butterfly", "Butterfly", "🦋"),
    AvatarAnimalOption("dove", "Dove", "🕊️"),
    AvatarAnimalOption("dolphin", "Dolphin", "🐬"),
    AvatarAnimalOption("deer", "Deer", "🦌"),
    AvatarAnimalOption("frog", "Frog", "🐸"),
    AvatarAnimalOption("dragon", "Dragon", "🐉")
)

private val LEGACY_AVATAR_COLOR_MAP: Map<String, Pair<Color, Color>> = mapOf(
    "crescent_lavender" to (Color(0xFF7C6CE0) to Color(0xFF4D3B9E)),
    "sampaguita_gold" to (Color(0xFFD4AF37) to Color(0xFF8C641B)),
    "scroll_ivory" to (Color(0xFF3E4E78) to Color(0xFF16213E)),
    "starlight_ink" to (Color(0xFF282052) to Color(0xFF0F1E3D))
)

fun encodeAvatarKey(colorKey: String, animalKey: String? = null): String {
    val cleanColor = colorKey.trim().lowercase().ifBlank { "blue" }
    val cleanAnimal = animalKey?.trim()?.lowercase()?.takeIf { it.isNotBlank() && it != "none" }
    return if (cleanAnimal != null) {
        "animal:$cleanAnimal:$cleanColor".take(60)
    } else {
        "color:$cleanColor".take(60)
    }
}

fun parseAvatarColorKey(avatarKey: String, seed: String = ""): String {
    val trimmed = avatarKey.trim().lowercase()
    return when {
        trimmed.startsWith("animal:") -> {
            val parts = trimmed.split(":")
            parts.getOrNull(2)?.takeIf { key -> AVATAR_COLOR_OPTIONS.any { it.key == key } }
                ?: deterministicAvatarColor(seed).key
        }
        trimmed.startsWith("color:") -> {
            val key = trimmed.removePrefix("color:")
            if (AVATAR_COLOR_OPTIONS.any { it.key == key }) key else deterministicAvatarColor(seed).key
        }
        trimmed == "crescent_lavender" -> "purple"
        trimmed == "sampaguita_gold" -> "gold"
        trimmed == "scroll_ivory" -> "indigo"
        trimmed == "starlight_ink" -> "navy"
        AVATAR_COLOR_OPTIONS.any { it.key == trimmed } -> trimmed
        else -> deterministicAvatarColor(seed).key
    }
}

fun parseAvatarAnimalKey(avatarKey: String): String? {
    val trimmed = avatarKey.trim().lowercase()
    if (!trimmed.startsWith("animal:")) return null
    val animalKey = trimmed.split(":").getOrNull(1) ?: return null
    return animalKey.takeIf { key -> AVATAR_ANIMAL_OPTIONS.any { it.key == key } }
}

fun deterministicAvatarColor(seed: String): AvatarColorOption {
    val nonNeutral = AVATAR_COLOR_OPTIONS
    if (seed.isBlank()) return nonNeutral.first()
    val idx = abs(seed.hashCode()) % nonNeutral.size
    return nonNeutral[idx]
}

fun resolveAvatarStyle(avatarKey: String, seed: String = ""): ResolvedAvatarStyle {
    val trimmed = avatarKey.trim().lowercase()
    val animalKey = parseAvatarAnimalKey(trimmed)
    val animalEmoji = animalKey?.let { key -> AVATAR_ANIMAL_OPTIONS.firstOrNull { it.key == key }?.emoji }

    LEGACY_AVATAR_COLOR_MAP[trimmed]?.let { (start, end) ->
        return ResolvedAvatarStyle(
            colorKey = parseAvatarColorKey(trimmed, seed),
            startColor = start,
            endColor = end,
            animalKey = null,
            emoji = null
        )
    }

    val colorOption = when {
        trimmed.startsWith("animal:") -> {
            val cKey = trimmed.split(":").getOrNull(2).orEmpty()
            AVATAR_COLOR_OPTIONS.firstOrNull { it.key == cKey } ?: deterministicAvatarColor(seed)
        }
        trimmed.startsWith("color:") -> {
            val cKey = trimmed.removePrefix("color:")
            AVATAR_COLOR_OPTIONS.firstOrNull { it.key == cKey } ?: deterministicAvatarColor(seed)
        }
        trimmed.isBlank() || trimmed == "quill_navy" -> deterministicAvatarColor(seed)
        else -> AVATAR_COLOR_OPTIONS.firstOrNull { it.key == trimmed } ?: deterministicAvatarColor(seed)
    }

    return ResolvedAvatarStyle(
        colorKey = colorOption.key,
        startColor = colorOption.startColor,
        endColor = colorOption.endColor,
        animalKey = animalKey,
        emoji = animalEmoji
    )
}

/**
 * Prefers the live profile's avatarKey so changing a color/animal avatar immediately
 * replaces stale snapshots stored on past posts, comments, messages, or notifications.
 */
fun resolveLiveAvatarKey(
    liveAvatarKey: String?,
    snapshotAvatarKey: String?,
    fallback: String = "quill_navy"
): String {
    return liveAvatarKey?.takeIf { it.isNotBlank() }
        ?: snapshotAvatarKey?.takeIf { it.isNotBlank() }
        ?: fallback
}

/**
 * Prefers the live profile's avatarData (including empty string when a user explicitly
 * switches from a photo back to a color/animal avatar) whenever a live profile exists.
 */
fun resolveLiveAvatarData(
    hasLiveProfile: Boolean,
    liveAvatarData: String?,
    snapshotAvatarData: String?
): String? {
    return if (hasLiveProfile) {
        liveAvatarData?.takeIf { it.isNotBlank() }
    } else {
        snapshotAvatarData?.takeIf { it.isNotBlank() }
    }
}

