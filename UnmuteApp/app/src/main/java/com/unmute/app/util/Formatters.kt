package com.unmute.app.util

/** Mengambil inisial dari nama. */
fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts[0].first()}${parts[1].first()}".uppercase()
    }
}

/** Mengubah waktu menjadi teks seperti "2 menit lalu". */
fun relativeTime(createdAtMillis: Long?, nowMillis: Long): String {
    if (createdAtMillis == null) return "baru saja"
    val minutes = ((nowMillis - createdAtMillis) / 60_000L).coerceAtLeast(0)
    return when {
        minutes < 1 -> "baru saja"
        minutes < 60 -> "$minutes menit lalu"
        minutes < 24 * 60 -> "${minutes / 60} jam lalu"
        else -> "${minutes / (24 * 60)} hari lalu"
    }
}
