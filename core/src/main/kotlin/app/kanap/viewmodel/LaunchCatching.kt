package app.kanap.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import timber.log.Timber

internal fun ViewModel.launchCatching(
    context: CoroutineContext = EmptyCoroutineContext,
    onError: suspend (Exception) -> Unit = {},
    block: suspend () -> Unit,
): Job =
    viewModelScope.launch(context) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e)
            onError(e)
        }
    }
