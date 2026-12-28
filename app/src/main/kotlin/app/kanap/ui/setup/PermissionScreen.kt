package app.kanap.ui.setup

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kanap.core.R as CoreR
import app.kanap.ui.theme.KanapTheme
import app.kanap.util.openAppSettings
import app.kanap.util.shouldShowPermissionRationale
import app.kanap.viewmodel.setup.PermissionAction
import app.kanap.viewmodel.setup.PermissionViewModel

@Composable
fun PermissionScreen(
    viewModel: PermissionViewModel,
    onDecided: () -> Unit,
    onBackPressed: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Re-check when returning to the screen, e.g. after visiting the system settings.
    LifecycleResumeEffect(Unit) {
        viewModel.onAction(PermissionAction.Check)
        onPauseOrDispose {}
    }

    // Only set for the upgrader interstitial: back dismisses it for the session without
    // recording a decision.
    onBackPressed?.let { BackHandler(onBack = it) }

    // Advance when the queue is exhausted, or nothing applies on this OS version.
    LaunchedEffect(state.currentRequest) {
        if (state.currentRequest == null) {
            onDecided()
        }
    }

    val request = state.currentRequest ?: return

    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                viewModel.onAction(PermissionAction.OnPermissionResult(granted = true))
            } else {
                val activity = context as? Activity
                if (
                    activity != null && !shouldShowPermissionRationale(activity, request.permission)
                ) {
                    // The system dialog is suppressed ("don't ask again").
                    viewModel.onAction(PermissionAction.OnPermanentlyDenied)
                }
            }
        }

    PermissionScreenLayout(
        title = request.permission.nameStringResource,
        rationale = request.permission.rationaleStringRes,
        icon = request.permission.iconDrawableId,
        permanentlyDenied = state.permanentlyDenied,
        onGrantClick = { launcher.launch(request.permission.id) },
        onOpenSettingsClick = { openAppSettings(context) },
        onSkipClick = { viewModel.onAction(PermissionAction.OnSkipClick) },
    )
}

@Composable
private fun PermissionScreenLayout(
    @StringRes title: Int,
    @StringRes rationale: Int,
    @DrawableRes icon: Int,
    permanentlyDenied: Boolean,
    onGrantClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onSkipClick: () -> Unit,
) {
    SetupMessage(
        title = stringResource(title),
        text = stringResource(rationale),
        secondaryLabel = stringResource(CoreR.string.permission_btn_not_now),
        onSecondaryClick = onSkipClick,
        primaryLabel =
            stringResource(
                if (permanentlyDenied) {
                    CoreR.string.permission_btn_open_settings
                } else {
                    CoreR.string.permission_btn_grant
                },
            ),
        onPrimaryClick = if (permanentlyDenied) onOpenSettingsClick else onGrantClick,
        notice =
            if (permanentlyDenied) {
                stringResource(CoreR.string.permission_permanently_denied, stringResource(title))
            } else {
                null
            },
    ) {
        Icon(
            painter = painterResource(id = icon),
            contentDescription = null,
            modifier = Modifier.size(48.dp),
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@PreviewScreenSizes
@Composable
private fun PermissionScreenLayoutPreview() {
    KanapTheme {
        PermissionScreenLayout(
            title = CoreR.string.permission_local_network,
            rationale = CoreR.string.permission_local_network_rationale,
            icon = CoreR.drawable.ic_network,
            permanentlyDenied = false,
            onGrantClick = {},
            onOpenSettingsClick = {},
            onSkipClick = {},
        )
    }
}
