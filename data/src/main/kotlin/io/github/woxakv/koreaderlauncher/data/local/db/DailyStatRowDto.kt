package io.github.woxakv.koreaderlauncher.data.local.db

data class DailyStatRowDto(
    val day: String,
    val totalSeconds: Long,
    val pagesRead: Int,
)
