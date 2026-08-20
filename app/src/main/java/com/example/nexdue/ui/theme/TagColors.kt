package com.example.nexdue.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

/**
 * Per-tag accent styling. Accents are Tailwind-700 style hues chosen for AA
 * contrast against light surfaces; dark-theme variants are the lighter
 * 300-series. Containers are soft tints used as the selected chip fill.
 */
data class TagStyle(
    val accentLight: Color,
    val accentDark: Color,
    val containerLight: Color
) {
    fun accent(isDark: Boolean): Color = if (isDark) accentDark else accentLight
    fun container(isDark: Boolean): Color =
        if (isDark) accentDark.copy(alpha = 0.28f) else containerLight
}

object NexdueTagColors {

    val PROG = TagStyle(Color(0xFF6D28D9), Color(0xFFC4B5FD), Color(0xFFEDE9FE))
    val CONE = TagStyle(Color(0xFF0F766E), Color(0xFF5EEAD4), Color(0xFFCCFBF1))
    val INSY = TagStyle(Color(0xFFB45309), Color(0xFFFCD34D), Color(0xFFFEF3C7))
    val BUIS = TagStyle(Color(0xFFBE123C), Color(0xFFFDA4AF), Color(0xFFFFE4E6))
    val MAPC = TagStyle(Color(0xFF047857), Color(0xFF6EE7B7), Color(0xFFD1FAE5))

    private val KNOWN: Map<String, TagStyle> = mapOf(
        "PROG" to PROG,
        "CONE" to CONE,
        "INSY" to INSY,
        "BUIS" to BUIS,
        "MAPC" to MAPC
    )

    /** Deterministic fallbacks for user-created tags (stable across runs). */
    private val FALLBACKS: List<TagStyle> = listOf(
        TagStyle(Color(0xFF0369A1), Color(0xFF7DD3FC), Color(0xFFE0F2FE)), // sky
        TagStyle(Color(0xFF7C3AED), Color(0xFFC4B5FD), Color(0xFFEDE9FE)), // violet
        TagStyle(Color(0xFFC2410C), Color(0xFFFDBA74), Color(0xFFFFEDD5)), // orange
        TagStyle(Color(0xFF0E7490), Color(0xFF67E8F9), Color(0xFFCFFAFE)), // cyan
        TagStyle(Color(0xFF9333EA), Color(0xFFE9D5FF), Color(0xFFF3E8FF)), // purple
        TagStyle(Color(0xFF15803D), Color(0xFF86EFAC), Color(0xFFDCFCE7)), // green
        TagStyle(Color(0xFFB91C1C), Color(0xFFFCA5A5), Color(0xFFFEE2E2)), // red
        TagStyle(Color(0xFF1D4ED8), Color(0xFF93C5FD), Color(0xFFDBEAFE))  // blue
    )

    fun styleFor(tag: String): TagStyle {
        val key = tag.trim().uppercase()
        KNOWN[key]?.let { return it }
        val idx = (key.hashCode() and Int.MAX_VALUE) % FALLBACKS.size
        return FALLBACKS[idx]
    }
}

@Composable
fun rememberTagStyle(tag: String): TagStyle = remember(tag) { NexdueTagColors.styleFor(tag) }