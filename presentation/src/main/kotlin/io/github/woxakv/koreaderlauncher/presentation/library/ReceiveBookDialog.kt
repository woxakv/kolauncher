package io.github.woxakv.koreaderlauncher.presentation.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDialog
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
import io.github.woxakv.koreaderlauncher.domain.qr.QrCode

/**
 * Receive a book from another device on the same network: shows an address and its QR code. The other
 * device opens it in a browser and picks a file. It listens only while this is open.
 */
@Composable
fun ReceiveBookDialog(viewModel: ReceiveBookViewModel, onDismiss: () -> Unit, onOpenSources: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DisposableEffect(viewModel) {
        viewModel.start()
        onDispose { viewModel.stop() }
    }
    KoDialog(
        onDismissRequest = onDismiss,
        title = { Text("Receive a Book") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(KoSpacing.S), horizontalAlignment = Alignment.CenterHorizontally) {
                val address = state.address
                when {
                    address != null -> {
                        Text("On another device on this network, scan the code or open the address, then pick a book.")
                        QrImage(address)
                        Text(address, style = MaterialTheme.typography.styleFor(KoTextRole.Body))
                        if (state.otherAddresses.isNotEmpty()) {
                            Text("Other addresses of this device:", style = MaterialTheme.typography.styleFor(KoTextRole.Caption))
                            state.otherAddresses.forEach { Text(it, style = MaterialTheme.typography.styleFor(KoTextRole.Caption)) }
                        }
                        Text(
                            if (state.requests == 0) "No device has connected yet." else "${state.requests} connection(s), the last from ${state.lastFrom}.",
                            style = MaterialTheme.typography.styleFor(KoTextRole.Caption),
                        )
                        Text(
                            "Anyone who has this address can send a book while this is open.",
                            style = MaterialTheme.typography.styleFor(KoTextRole.Caption),
                        )
                    }
                    state.started -> Text("Connect this device to Wi-Fi (or a hotspot) first: there is no local network address.")
                }
                if (state.needsFolder) {
                    Text("Choose the Books folder again (Revoke, then Choose) and allow changes to it.")
                    KoButton(
                        onClick = { onDismiss(); onOpenSources() },
                        label = "Books Folder Settings",
                        variant = KoButtonVariant.Secondary,
                    )
                }
                state.log.takeLast(3).forEach { Text(it, modifier = Modifier.fillMaxWidth()) }
            }
        },
        confirmButton = { KoButton(onClick = onDismiss, label = "Done", variant = KoButtonVariant.Primary) },
    )
}

/** [text] as a QR code in the theme's ink on its paper, with the quiet zone a scanner needs. */
@Composable
private fun QrImage(text: String) {
    val qr = QrCode.encode(text) ?: return
    val ink = MaterialTheme.colorScheme.onBackground
    val paper = MaterialTheme.colorScheme.background
    val quiet = 2
    Canvas(Modifier.size(220.dp)) {
        val cells = qr.size + 2 * quiet
        val cell = size.width / cells
        drawRect(paper)
        for (y in 0 until qr.size) for (x in 0 until qr.size) {
            if (qr.isDark(x, y)) drawRect(ink, Offset((x + quiet) * cell, (y + quiet) * cell), Size(cell + 0.5f, cell + 0.5f))
        }
    }
}
