package io.github.woxakv.koreaderlauncher.presentation.hostedwidget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.woxakv.koreaderlauncher.domain.apps.ProfileType
import io.github.woxakv.koreaderlauncher.domain.apps.UserProfile
import io.github.woxakv.koreaderlauncher.domain.apps.UserProfilesRepository
import io.github.woxakv.koreaderlauncher.domain.page.GridPosition
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetGroup
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetHost
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetProviderInfo
import io.github.woxakv.koreaderlauncher.domain.widgets.groupWidgetsByApp
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** A system screen the Page has to open for the widget being added. */
sealed interface WidgetHostRequest {
    /** The system's "allow this app to create widgets" screen (ACTION_APPWIDGET_BIND). */
    data class AskBindPermission(val appWidgetId: Int, val provider: WidgetProvider) : WidgetHostRequest

    /** The widget's own configuration screen. */
    data class Configure(val appWidgetId: Int) : WidgetHostRequest
}

/** A bound, configured widget ready to go on the current Page, at [at] if there is room. */
data class WidgetPlacement(
    val widget: HostedWidget,
    val minWidthDp: Int,
    val minHeightDp: Int,
    val at: GridPosition?,
)

data class WidgetPickerState(
    val visible: Boolean = false,
    val query: String = "",
    val groups: List<WidgetGroup> = emptyList(),
    /** One tab per existing profile, only when there is more than one; empty otherwise. */
    val tabs: List<ProfileType> = emptyList(),
    val selectedTab: ProfileType = ProfileType.PERSONAL,
    /** A query looks in every profile at once; the tabs only browse the empty search. */
    val searchesAllProfiles: Boolean = false,
    /** Set until the screen has launched it; see [WidgetPickerViewModel.onRequestLaunched]. */
    val request: WidgetHostRequest? = null,
)

/**
 * The widget picker and the steps between choosing a widget and placing it: allocate a widget
 * id, bind it (asking the user when Android requires it), run the widget's configuration screen if
 * it has one, then hand a [WidgetPlacement] to the Page. Any step that fails or is cancelled frees
 * the id.
 */
@HiltViewModel
class WidgetPickerViewModel @Inject constructor(
    private val widgetHost: WidgetHost,
    @OwnPackageName private val ownPackage: String,
    userProfiles: UserProfilesRepository,
) : ViewModel() {

    private data class Pending(val appWidgetId: Int, val info: WidgetProviderInfo, val at: GridPosition?)

    private val visible = MutableStateFlow(false)
    private val query = MutableStateFlow("")
    private val providers = MutableStateFlow<List<WidgetProviderInfo>>(emptyList())
    private val request = MutableStateFlow<WidgetHostRequest?>(null)
    private val requestedTab = MutableStateFlow(ProfileType.PERSONAL)
    private val placementChannel = Channel<WidgetPlacement>(Channel.BUFFERED)
    private var openedAt: GridPosition? = null
    private var pending: Pending? = null

    private val pickerInputs = combine(visible, query, providers, request, userProfiles.profiles()) { visible, query, providers, request, profiles ->
        PickerInputs(visible, query, providers, request, profiles)
    }

    val state: StateFlow<WidgetPickerState> = combine(pickerInputs, requestedTab) { inputs, requested ->
        val tabs = ProfileType.entries
            .filter { type -> type == ProfileType.PERSONAL || inputs.profiles.any { it.type == type } }
            .takeIf { it.size > 1 }
            .orEmpty()
        val selected = requested.takeIf { it in tabs } ?: ProfileType.PERSONAL
        val searchesAll = tabs.isNotEmpty() && inputs.query.isNotBlank()
        val groups = if (inputs.visible) {
            groupWidgetsByApp(inputs.providers, ownPackage, inputs.query, inputs.profiles)
                .filter { tabs.isEmpty() || searchesAll || it.profile == selected }
        } else {
            emptyList()
        }
        WidgetPickerState(
            visible = inputs.visible,
            query = inputs.query,
            groups = groups,
            tabs = tabs,
            selectedTab = selected,
            searchesAllProfiles = searchesAll,
            request = inputs.request,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WidgetPickerState())

    private data class PickerInputs(
        val visible: Boolean,
        val query: String,
        val providers: List<WidgetProviderInfo>,
        val request: WidgetHostRequest?,
        val profiles: List<UserProfile>,
    )

    /** Widgets ready to place. Buffered, so one finished while the Page was away is not lost. */
    val placements: Flow<WidgetPlacement> = placementChannel.receiveAsFlow()

    /** Opens the picker; the widget chosen goes at [at] if it fits there. */
    fun onOpen(at: GridPosition?) {
        openedAt = at
        query.value = ""
        requestedTab.value = ProfileType.PERSONAL
        providers.value = widgetHost.installedProviders()
        visible.value = true
    }

    fun onDismiss() {
        visible.value = false
    }

    fun onTabSelected(tab: ProfileType) {
        requestedTab.value = tab
    }

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onWidgetChosen(info: WidgetProviderInfo) {
        visible.value = false
        abandonPending()
        val appWidgetId = widgetHost.allocateId()
        val chosen = Pending(appWidgetId, info, openedAt)
        pending = chosen
        if (widgetHost.bindIfAllowed(appWidgetId, info.provider)) {
            afterBind(chosen)
        } else {
            request.value = WidgetHostRequest.AskBindPermission(appWidgetId, info.provider)
        }
    }

    /** The screen has started [WidgetPickerState.request]; its result comes back through onXResult. */
    fun onRequestLaunched() {
        request.value = null
    }

    /**
     * The bind-permission screen closed. Whether the id is now bound is asked of the host rather
     * than read from the result code, which some systems don't set reliably.
     */
    fun onBindResult() {
        val current = pending ?: return
        if (widgetHost.isBound(current.appWidgetId)) afterBind(current) else abandonPending()
    }

    /** Whether the placed widget at [appWidgetId] is to be offered "Configure". */
    fun canReconfigure(appWidgetId: Int): Boolean = widgetHost.canConfigure(appWidgetId)

    /**
     * Opens a placed widget's configuration screen again. Nothing is pending for it, so its result
     * changes nothing here: cancelling keeps the widget.
     */
    fun onReconfigure(appWidgetId: Int) {
        abandonPending()
        request.value = WidgetHostRequest.Configure(appWidgetId)
    }

    /** The configuration screen closed; [configured] is false when it was cancelled or failed to open. */
    fun onConfigureResult(configured: Boolean) {
        val current = pending ?: return
        if (configured) place(current) else abandonPending()
    }

    private fun afterBind(current: Pending) {
        if (current.info.needsConfiguration) {
            request.value = WidgetHostRequest.Configure(current.appWidgetId)
        } else {
            place(current)
        }
    }

    private fun place(current: Pending) {
        pending = null
        request.value = null
        val placement = WidgetPlacement(
            widget = HostedWidget(current.appWidgetId, current.info.provider),
            minWidthDp = current.info.minWidthDp,
            minHeightDp = current.info.minHeightDp,
            at = current.at,
        )
        viewModelScope.launch { placementChannel.send(placement) }
    }

    private fun abandonPending() {
        pending?.let { widgetHost.deleteId(it.appWidgetId) }
        pending = null
        request.value = null
    }
}
