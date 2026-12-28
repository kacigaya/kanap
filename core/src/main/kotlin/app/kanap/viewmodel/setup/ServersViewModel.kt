package app.kanap.viewmodel.setup

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kanap.data.model.ServerWithAddresses
import app.kanap.kanap
import java.util.UUID
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed interface ServersAction {
    data class OnServerClick(val serverId: String) : ServersAction

    data class OnAddressClick(val addressId: UUID) : ServersAction

    data class NavigateToAddresses(val serverId: String) : ServersAction

    data class DeleteServer(val serverId: String) : ServersAction

    data object OnAddClick : ServersAction

    data object OnBackClick : ServersAction
}

sealed interface ServersEvent {
    data object ServerChanged : ServersEvent

    data object AddressChanged : ServersEvent
}

data class ServersState(val servers: List<ServerWithAddresses> = emptyList())

class ServersViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = application.kanap.setup
    private val appPreferences = application.kanap.preferences
    private val _state = MutableStateFlow(ServersState())
    val state = _state.asStateFlow()

    private val eventsChannel = Channel<ServersEvent>()
    val events = eventsChannel.receiveAsFlow()

    fun loadServers() {
        viewModelScope.launch {
            val servers = repository.getServers()
            _state.emit(ServersState(servers = servers))
        }
    }

    private fun setCurrentServer(serverId: String) {
        viewModelScope.launch {
            repository.setCurrentServer(serverId)

            appPreferences.setValue(appPreferences.currentServer, serverId)

            eventsChannel.send(ServersEvent.ServerChanged)
        }
    }

    private fun setCurrentAddress(addressId: UUID) {
        viewModelScope.launch {
            repository.setCurrentAddress(addressId)

            eventsChannel.send(ServersEvent.AddressChanged)
        }
    }

    private fun deleteServer(serverId: String) {
        viewModelScope.launch {
            repository.deleteServer(serverId)
            loadServers()
        }
    }

    fun onAction(action: ServersAction) {
        when (action) {
            is ServersAction.OnServerClick -> {
                setCurrentServer(action.serverId)
            }
            is ServersAction.OnAddressClick -> {
                setCurrentAddress(action.addressId)
            }
            is ServersAction.DeleteServer -> {
                deleteServer(action.serverId)
            }
            else -> Unit
        }
    }
}
