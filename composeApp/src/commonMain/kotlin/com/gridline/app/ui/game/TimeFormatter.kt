package com.gridline.app.ui.game

/**
 * Formats an elapsed duration in seconds as `MM:SS` under 1 hour and `H:MM:SS` at or above 1 hour.
 * Negative values are clamped to `00:00`.
 */
fun formatElapsed(totalSeconds: Int): String {
    val safeSeconds = totalSeconds.coerceAtLeast(0)
    val hours = safeSeconds / 3600
    val minutes = (safeSeconds % 3600) / 60
    val seconds = safeSeconds % 60
    val mm = minutes.toString().padStart(2, '0')
    val ss = seconds.toString().padStart(2, '0')
    return if (hours > 0) {
        "$hours:$mm:$ss"
    } else {
        "$mm:$ss"
    }
}

/**
 * Formats a Unix epoch timestamp (milliseconds) as a concise UTC civil date like `Dec 22, 2026`.
 * Uses pure integer arithmetic so it remains identical across KMP targets.
 */
fun formatEpochDate(epochMs: Long): String {
    val daysSinceEpoch = floorDiv(epochMs, 86_400_000L)
    val z = daysSinceEpoch + 719_468L
    val era = (if (z >= 0) z else z - 146_096L) / 146_097L
    val doe = (z - era * 146_097L).toInt()
    val yoe = (doe - doe / 1_460 + doe / 36_524 - doe / 146_096) / 365
    var year = yoe + (era * 400L).toInt()
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val day = doy - (153 * mp + 2) / 5 + 1
    val month = mp + (if (mp < 10) 3 else -9)
    if (month <= 2) year += 1
    val monthName = MONTH_NAMES[(month - 1).coerceIn(0, 11)]
    return "$monthName $day, $year"
}

private val MONTH_NAMES = arrayOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)

private fun floorDiv(a: Long, b: Long): Long {
    val q = a / b
    return if ((a xor b) < 0L && q * b != a) q - 1L else q
}
