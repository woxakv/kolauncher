package io.github.woxakv.koreaderlauncher.domain.model

data class Book(
    val title: String,
    val author: String?,
    val filePath: String?,
    val totalPages: Int,
)
