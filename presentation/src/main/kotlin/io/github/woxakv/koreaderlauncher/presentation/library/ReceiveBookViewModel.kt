package io.github.woxakv.koreaderlauncher.presentation.library

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.receive.BookReceiveServer
import io.github.woxakv.koreaderlauncher.domain.receive.ReceiveBookUseCase
import io.github.woxakv.koreaderlauncher.domain.receive.ReceiveResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/** A file another device offered, and what became of it. */
data class ReceivedLine(val offered: String, val result: ReceiveResult)

/** What the receive screen shows. [address] is null until the server runs or when there is no local network. */
data class ReceiveState(
    val address: String? = null,
    /** Other addresses of this device, in case the first is not the one the other device can reach. */
    val otherAddresses: List<String> = emptyList(),
    val started: Boolean = false,
    /** Connections the page has had, and where the last came from: tells a blocked network from a broken page. */
    val requests: Int = 0,
    val lastFrom: String = "",
    /** The Books folder is missing or read-only, so nothing can be saved until it is chosen again. */
    val needsFolder: Boolean = false,
    /** What arrived since it opened, newest last: the saved name, or why a file was refused. */
    val log: List<ReceivedLine> = emptyList(),
)

/** Runs the local web page that lets another device send a book, for as long as the receive screen is open. */
@HiltViewModel
class ReceiveBookViewModel @Inject constructor(
    private val server: BookReceiveServer,
    private val receiveBook: ReceiveBookUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ReceiveState())
    val state: StateFlow<ReceiveState> = _state.asStateFlow()

    fun start() {
        val endpoint = server.start(
            onRequest = { from -> _state.update { it.copy(requests = it.requests + 1, lastFrom = from) } },
        ) { name, open ->
            receiveBook(name, open).also { result ->
                _state.update {
                    it.copy(log = it.log + ReceivedLine(name, result), needsFolder = result.needsFolder() || (it.needsFolder && result !is ReceiveResult.Saved))
                }
            }
        }
        _state.update { it.copy(address = endpoint?.url, otherAddresses = endpoint?.others.orEmpty(), started = true) }
    }

    fun stop() {
        server.stop()
        _state.value = ReceiveState()
    }

    override fun onCleared() = server.stop()
}

private fun ReceiveResult.needsFolder() = this == ReceiveResult.NoBooksFolder || this == ReceiveResult.NeedsWriteAccess
