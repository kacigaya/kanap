package app.kanap.viewmodel.setup

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kanap.core.R
import app.kanap.data.model.DiscoveredServer
import app.kanap.data.model.ExceptionUiText
import app.kanap.data.model.ExceptionUiTexts
import app.kanap.data.model.UiText
import app.kanap.kanap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.launch
import org.jellyfin.sdk.model.api.ServerDiscoveryInfo

sealed interface AddServerAction {
    data class OnConnectClick(val address: String) : AddServerAction

    data object OnBackClick : AddServerAction
}

sealed interface AddServerEvent {
    data object Success : AddServerEvent
}

data class AddServerState(
    val isLoading: Boolean = false,
    val discoveredServers: List<DiscoveredServer> = emptyList(),
    val error: Collection<UiText>? = null,
)

class AddServerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = application.kanap.setup
    private val appPreferences = application.kanap.preferences
    private val _state = MutableStateFlow(AddServerState())
    val state = _state.asStateFlow()

    private val eventsChannel = Channel<AddServerEvent>()
    val events = eventsChannel.receiveAsFlow()

    private var discoveryJob: Job? = null

    fun discoverServers() {
        discoveryJob?.cancel()
        discoveryJob = viewModelScope.launch {
            repository.discoverServers().toServers().collect { servers ->
                _state.emit(_state.value.copy(discoveredServers = servers))
            }
        }
    }

    private fun connectToServer(address: String) {
        viewModelScope.launch {
            _state.emit(_state.value.copy(isLoading = true, error = null))

            try {
                val server = repository.addServer(address)
                appPreferences.setValue(appPreferences.currentServer, server.id)
                _state.emit(_state.value.copy(isLoading = false, error = null))
                eventsChannel.send(AddServerEvent.Success)
            } catch (_: CancellationException) {} catch (e: Exception) {
                val error =
                    when (e) {
                        is ExceptionUiText -> listOf(e.uiText)
                        is ExceptionUiTexts -> e.uiTexts
                        else ->
                            listOf(
                                e.message?.let(UiText::DynamicString)
                                    ?: UiText.StringResource(R.string.unknown_error),
                            )
                    }
                _state.emit(_state.value.copy(isLoading = false, error = error))
            }
        }
    }

    fun onAction(action: AddServerAction) {
        when (action) {
            is AddServerAction.OnConnectClick -> connectToServer(action.address)
            else -> Unit
        }
    }
}

internal fun Flow<ServerDiscoveryInfo>.toServers() =
    runningFold(emptyList<DiscoveredServer>()) { servers, info ->
            servers + DiscoveredServer(info.id, info.name, info.address)
        }
        .drop(1)
