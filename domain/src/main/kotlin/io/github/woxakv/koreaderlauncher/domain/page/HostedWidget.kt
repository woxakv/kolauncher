package io.github.woxakv.koreaderlauncher.domain.page

import kotlin.math.ceil

/**
 * A Hosted widget: another app's home-screen widget (or one of this app's own Reading widgets),
 * drawn by that app and hosted on a Page.
 *
 * [appWidgetId] is the id the system allocated to this launcher's widget host for it; the item owns
 * it, so removing the item frees the id. [provider] is kept so a widget whose app went away can
 * still be named.
 */
data class HostedWidget(
    val appWidgetId: Int,
    val provider: WidgetProvider,
) : PageWidget

/** The app widget provider (the receiver that supplies a widget) in the profile [userSerial]. */
data class WidgetProvider(
    val packageName: String,
    val className: String,
    val userSerial: Long,
)

/** Cells needed to cover [dp], at least one. */
fun spanForMinDimension(dp: Int, cellSizeDp: Int): Int =
    if (cellSizeDp <= 0) 1 else ceil(dp.toDouble() / cellSizeDp).toInt().coerceAtLeast(1)
