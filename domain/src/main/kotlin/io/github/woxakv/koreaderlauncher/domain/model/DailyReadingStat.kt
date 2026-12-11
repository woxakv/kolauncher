package io.github.woxakv.koreaderlauncher.domain.model

data class DailyReadingStat(
    val date: java.time.LocalDate,
    val pagesRead: Int,
    val minutesRead: Int,
)
