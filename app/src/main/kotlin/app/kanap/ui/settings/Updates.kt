package app.kanap.ui.settings

import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kanap.BuildConfig
import app.kanap.PhoneApp
import app.kanap.core.R as CoreR
import app.kanap.ui.components.LocalOfflineMode
import app.kit.ui.SettingsGroup
import app.kit.update.LastCheck
import app.kit.update.UpdateCheckRow
import app.kit.update.UpdateController
import app.kit.update.UpdateSheet
import app.kit.update.UpdateState
import app.kit.update.UpdateStrings

@Composable
private fun updateController(): UpdateController =
    (LocalContext.current.applicationContext as PhoneApp).updates

@Composable
private fun updateStrings(): UpdateStrings {
    val resources = LocalResources.current
    return UpdateStrings(
        title = { resources.getString(CoreR.string.update_title, it) },
        message = stringResource(CoreR.string.update_message, BuildConfig.VERSION_NAME),
        update = stringResource(CoreR.string.update),
        install = stringResource(CoreR.string.update_install),
        tryAgain = stringResource(CoreR.string.retry),
        later = stringResource(CoreR.string.update_later),
        cancel = stringResource(CoreR.string.cancel_download),
        downloading = { resources.getString(CoreR.string.update_downloading, it) },
        failed = stringResource(CoreR.string.update_failed),
        downloadingUnknown = stringResource(CoreR.string.update_downloading_unknown),
        verifying = stringResource(CoreR.string.update_verifying),
        hide = stringResource(CoreR.string.update_hide),
    )
}

@Composable
private fun updateStatus(state: UpdateState, check: LastCheck): String =
    when (state) {
        is UpdateState.Available ->
            stringResource(CoreR.string.update_available, state.update.version)
        is UpdateState.Downloading -> {
            val progress = state.progress
            when {
                state.verifying -> stringResource(CoreR.string.update_verifying)
                progress == null -> stringResource(CoreR.string.update_downloading_unknown)
                else -> stringResource(CoreR.string.update_downloading, (progress * 100).toInt())
            }
        }
        is UpdateState.Ready -> stringResource(CoreR.string.update_ready, state.update.version)
        is UpdateState.Failed -> stringResource(CoreR.string.update_failed)
        UpdateState.None ->
            when (check) {
                LastCheck.Never -> stringResource(CoreR.string.update_never)
                LastCheck.Checking -> stringResource(CoreR.string.update_checking)
                is LastCheck.Done ->
                    stringResource(
                        CoreR.string.update_checked,
                        DateUtils.getRelativeTimeSpanString(
                            check.time,
                            System.currentTimeMillis(),
                            DateUtils.MINUTE_IN_MILLIS,
                        ),
                    )
                LastCheck.Failed -> stringResource(CoreR.string.update_check_failed)
            }
    }

@Composable
fun UpdateOffer() {
    val updates = updateController()
    val isOfflineMode = LocalOfflineMode.current
    val state by updates.state.collectAsStateWithLifecycle()
    val visible by updates.visible.collectAsStateWithLifecycle()

    LifecycleStartEffect(isOfflineMode) {
        if (!isOfflineMode) updates.check()
        onStopOrDispose {}
    }

    UpdateSheet(
        state = state,
        visible = visible,
        strings = updateStrings(),
        icon = painterResource(CoreR.drawable.ic_download),
        onUpdate = updates::install,
        onCancel = updates::cancel,
        onHide = updates::hide,
    )
}

@Composable
fun UpdateSettings() {
    val updates = updateController()
    val state by updates.state.collectAsStateWithLifecycle()
    val lastCheck by updates.lastCheck.collectAsStateWithLifecycle()

    UpdateSettingsLayout(
        state = state,
        lastCheck = lastCheck,
        onCheck = { updates.check(force = true) },
        onShow = updates::show,
    )
}

@Composable
internal fun UpdateSettingsLayout(
    state: UpdateState,
    lastCheck: LastCheck,
    onCheck: () -> Unit,
    onShow: () -> Unit,
    versionName: String = BuildConfig.VERSION_NAME,
) {
    SettingsGroup(title = stringResource(CoreR.string.updates)) {
        UpdateCheckRow(
            title = stringResource(CoreR.string.update_app_version, versionName),
            status = updateStatus(state, lastCheck),
            checking = lastCheck == LastCheck.Checking,
            checkLabel = stringResource(CoreR.string.update_check),
            checkDescription = stringResource(CoreR.string.update_check_description),
            checkIcon = painterResource(CoreR.drawable.ic_rotate_ccw),
            onCheck = onCheck,
            state = state,
            strings = updateStrings(),
            onShow = onShow,
            icon = painterResource(CoreR.drawable.ic_smartphone),
        )
    }
}
