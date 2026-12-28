package app.kanap.viewmodel.setup

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kanap.data.jellyfin.JellyfinApi
import app.kanap.data.model.ServerAddress
import app.kanap.kanap
import app.kanap.viewmodel.launchCatching
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber

sealed interface ServerAddressesAction {
    data class OnServerClick(val addressId: UUID) : ServerAddressesAction

    data class AddAddress(val address: String) : ServerAddressesAction

    data class DeleteAddress(val addressId: UUID) : ServerAddressesAction

    data object OnBackClick : ServerAddressesAction
}

data class ServerAddressesState(val addresses: List<ServerAddress> = emptyList())

class ServerAddressesViewModel(private val application: Application) :
    AndroidViewModel(application) {
    private val database = application.kanap.database
    private val _state = MutableStateFlow(ServerAddressesState())
    val state = _state.asStateFlow()

    private var currentServerId: String = ""

    fun loadAddresses(serverId: String) {
        currentServerId = serverId
        launchCatching {
            val serverWithAddresses = database.getServerWithAddresses(serverId)
            _state.emit(ServerAddressesState(addresses = serverWithAddresses.addresses))
        }
    }

    fun deleteAddress(addressId: UUID) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentAddress = database.getServerCurrentAddress(currentServerId)
            if (addressId == currentAddress?.id) {
                Timber.e("You cannot delete the current address")
                return@launch
            }
            database.deleteServerAddress(addressId)
            loadAddresses(currentServerId)
        }
    }

    fun addAddress(address: String) {
        launchCatching(Dispatchers.IO) {
            val jellyfinApi = JellyfinApi(application.applicationContext)
            jellyfinApi.api.update(baseUrl = address)
            val systemInfo by jellyfinApi.systemApi.getPublicSystemInfo()
            if (systemInfo.id != currentServerId) {
                return@launchCatching
            }
            val serverAddress = ServerAddress(UUID.randomUUID(), currentServerId, address)
            database.insertServerAddress(serverAddress)
            loadAddresses(currentServerId)
        }
    }

    fun onAction(action: ServerAddressesAction) {
        when (action) {
            is ServerAddressesAction.AddAddress -> addAddress(action.address)
            is ServerAddressesAction.DeleteAddress -> deleteAddress(action.addressId)
            else -> Unit
        }
    }
}
