package app.kanap.viewmodel.setup

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kanap.data.model.User
import app.kanap.kanap
import java.util.UUID
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed interface UsersAction {
    data class OnUserClick(val userId: UUID) : UsersAction

    data class OnPublicUserClick(val username: String) : UsersAction

    data class OnDeleteUser(val userId: UUID) : UsersAction

    data object OnChangeServerClick : UsersAction

    data object OnAddClick : UsersAction

    data object OnBackClick : UsersAction
}

sealed interface UsersEvent {
    data object NavigateToHome : UsersEvent
}

data class UsersState(
    val users: List<User> = emptyList(),
    val publicUsers: List<User> = emptyList(),
    val images: Map<UUID, String> = emptyMap(),
    val serverName: String? = null,
)

class UsersViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = application.kanap.setup
    private val _state = MutableStateFlow(UsersState())
    val state = _state.asStateFlow()

    private val eventsChannel = Channel<UsersEvent>()
    val events = eventsChannel.receiveAsFlow()

    fun loadUsers() {
        viewModelScope.launch {
            val server = repository.getCurrentServer() ?: return@launch
            val users = repository.getUsers(server.id)
            val userIds = users.map { it.id }

            _state.emit(
                UsersState(
                    users = users,
                    images = users.images(),
                    serverName = server.name,
                ),
            )

            try {
                val publicUsers =
                    repository.getPublicUsers(server.id).filterNot { userIds.contains(it.id) }
                _state.emit(
                    _state.value.copy(
                        publicUsers = publicUsers,
                        images = _state.value.images + publicUsers.images(),
                    ),
                )
            } catch (_: Exception) {}
        }
    }

    private fun List<User>.images() = associate { it.id to repository.getUserImageUrl(it.id) }

    /**
     * Delete user from database
     *
     * @param userId The id of the user
     */
    private fun deleteUser(userId: UUID) {
        viewModelScope.launch {
            repository.deleteUser(userId)
            loadUsers()
        }
    }

    private fun loginAsUser(userId: UUID) {
        viewModelScope.launch {
            repository.setCurrentUser(userId)

            eventsChannel.send(UsersEvent.NavigateToHome)
        }
    }

    fun onAction(action: UsersAction) {
        when (action) {
            is UsersAction.OnUserClick -> {
                loginAsUser(action.userId)
            }
            is UsersAction.OnDeleteUser -> {
                deleteUser(action.userId)
            }
            else -> Unit
        }
    }
}
