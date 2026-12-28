package app.kanap.viewmodel.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SettingsFileEditState(val initialText: String = "")

class SettingsFileEditViewModel(private val application: Application) :
    AndroidViewModel(application) {
    private val _state = MutableStateFlow(SettingsFileEditState())
    val state = _state.asStateFlow()

    private var filePath = ""

    fun loadFile(filePath: String) {
        this.filePath = filePath

        val file = File(application.filesDir, filePath)
        val text = if (file.exists()) file.readText() else ""
        _state.update { it.copy(initialText = text) }
    }

    fun save(text: String) {
        val file = File(application.filesDir, filePath)
        file.parentFile?.mkdirs()
        file.writeText(text)
        _state.update { it.copy(initialText = text) }
    }
}
