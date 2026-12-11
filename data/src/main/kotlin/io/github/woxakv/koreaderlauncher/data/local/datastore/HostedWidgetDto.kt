package io.github.woxakv.koreaderlauncher.data.local.datastore

import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The stored shape of a [HostedWidget]. */
@Serializable
@SerialName("hosted")
internal data class HostedWidgetDto(
    val appWidgetId: Int,
    val packageName: String,
    val className: String,
    val userSerial: Long = 0,
) : WidgetDto

internal fun HostedWidgetDto.toDomain() =
    HostedWidget(appWidgetId, WidgetProvider(packageName, className, userSerial))

internal fun HostedWidget.toDto() =
    HostedWidgetDto(appWidgetId, provider.packageName, provider.className, provider.userSerial)
