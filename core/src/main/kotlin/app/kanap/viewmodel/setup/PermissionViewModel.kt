package app.kanap.viewmodel.setup

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kanap.data.Preference
import app.kanap.data.model.Permission
import app.kanap.data.model.PermissionDefinitions
import app.kanap.kanap
import app.kanap.util.isPermissionGranted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update

/** A runtime permission the app asks the user to grant. */
data class PermissionRequest(
    val permission: Permission,
    val decidedPreference: Preference<Boolean>,
)

sealed interface PermissionAction {
    /** Re-reads the current permission state, e.g. when returning from the system settings. */
    data object Check : PermissionAction

    /** The user explicitly skipped the permission. Records the decision. */
    data object OnSkipClick : PermissionAction

    data class OnPermissionResult(val granted: Boolean) : PermissionAction

    /** The system permission dialog was suppressed ("don't ask again"). */
    data object OnPermanentlyDenied : PermissionAction

    /** Dismisses the interstitial for the current session without recording a decision. */
    data object OnDismiss : PermissionAction
}

data class PermissionState(
    val currentRequest: PermissionRequest? = null,
    val permanentlyDenied: Boolean = false,
    val dismissedThisSession: Boolean = false,
) {
    /** Whether the upgrader interstitial should be shown before the home screen. */
    val showInterstitial: Boolean
        get() = currentRequest != null && !dismissedThisSession
}

class PermissionViewModel(private val application: Application) : AndroidViewModel(application) {
    private val appPreferences = application.kanap.preferences
    private val requests =
        listOf(
            PermissionRequest(
                permission = PermissionDefinitions.localNetwork,
                decidedPreference = appPreferences.localNetworkPermissionDecided,
            ),
        )
    private val _state = MutableStateFlow(PermissionState())
    val state = _state.asStateFlow()

    init {
        selectCurrentRequest()

        // Re-select when a decided flag changes, including writes from outside this VM.
        requests.forEach { request ->
            appPreferences
                .observe(request.decidedPreference)
                .onEach { selectCurrentRequest() }
                .launchIn(viewModelScope)
        }
    }

    fun onAction(action: PermissionAction) {
        when (action) {
            is PermissionAction.Check -> selectCurrentRequest()
            is PermissionAction.OnSkipClick -> decideCurrent()
            is PermissionAction.OnPermissionResult -> onPermissionResult(action.granted)
            is PermissionAction.OnPermanentlyDenied ->
                _state.update { it.copy(permanentlyDenied = true) }
            is PermissionAction.OnDismiss -> _state.update { it.copy(dismissedThisSession = true) }
        }
    }

    /**
     * Selects the first request needing a prompt: one that applies on this OS version, is not
     * granted, and has not been decided. Only an explicit grant or skip persists the decided flag,
     * so implicit system grants don't suppress the prompt.
     */
    private fun selectCurrentRequest() {
        val current = requests.firstOrNull { request ->
            Build.VERSION.SDK_INT >= request.permission.minSdk &&
                !isPermissionGranted(application, request.permission) &&
                !appPreferences.getValue(request.decidedPreference)
        }

        _state.update { state ->
            if (state.currentRequest == current) {
                state
            } else {
                // Reset the denial state for the next request.
                state.copy(currentRequest = current, permanentlyDenied = false)
            }
        }
    }

    private fun onPermissionResult(granted: Boolean) {
        if (granted) {
            decideCurrent()
        }
    }

    private fun decideCurrent() {
        _state.value.currentRequest?.let { request ->
            appPreferences.setValue(request.decidedPreference, true)
        }
        selectCurrentRequest()
    }
}
