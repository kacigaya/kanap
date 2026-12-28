package app.kanap.ui.components

import android.app.DownloadManager
import android.text.format.Formatter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import app.kanap.core.R as CoreR
import app.kanap.data.model.UiText
import app.kanap.download.DownloadProgress
import app.kanap.ui.theme.KanapTheme
import app.kanap.viewmodel.downloads.DownloaderState
import app.kit.theme.Space
import app.kit.ui.ConfirmDialog

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DownloadStatus(progress: DownloadProgress?, onArtwork: Boolean = false) {
    val context = LocalContext.current
    val failed = progress?.status == DownloadManager.STATUS_FAILED
    if (!failed) {
        val barModifier = Modifier.fillMaxWidth().padding(vertical = Space.S8)
        val color = if (onArtwork) Color.White else ProgressIndicatorDefaults.linearColor
        val trackColor =
            if (onArtwork) Color.White.copy(alpha = 0.4f)
            else ProgressIndicatorDefaults.linearTrackColor
        if (progress == null || progress.totalBytes <= 0) {
            LinearWavyProgressIndicator(
                modifier = barModifier,
                color = color,
                trackColor = trackColor,
            )
        } else {
            val fraction by
                animateFloatAsState(
                    targetValue = progress.fraction,
                    animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
                    label = "download",
                )
            LinearWavyProgressIndicator(
                progress = { fraction },
                modifier = barModifier,
                color = color,
                trackColor = trackColor,
            )
        }
    }
    val status =
        when {
            failed -> stringResource(CoreR.string.download_failed)
            progress?.status == DownloadManager.STATUS_PAUSED ->
                stringResource(CoreR.string.download_paused)
            progress == null || progress.totalBytes <= 0 ->
                stringResource(CoreR.string.download_pending)
            else ->
                stringResource(
                    CoreR.string.download_progress,
                    (progress.fraction * 100).toInt(),
                    Formatter.formatShortFileSize(context, progress.downloadedBytes),
                    Formatter.formatShortFileSize(context, progress.totalBytes),
                )
        }
    Text(
        text = status,
        color =
            when {
                onArtwork -> Color.White
                failed -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        style = MaterialTheme.typography.bodyMedium,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DownloadError(
    state: DownloaderState,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = Space.S8),
        horizontalArrangement = Arrangement.spacedBy(Space.S12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = state.errorText?.asString() ?: stringResource(CoreR.string.download_failed),
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onClick = onRetryClick, shapes = ButtonDefaults.shapes()) {
            Text(stringResource(CoreR.string.retry))
        }
    }
}

@Composable
@Preview
private fun DownloadErrorPreview() {
    KanapTheme {
        DownloadError(
            state =
                DownloaderState(
                    status = DownloadManager.STATUS_FAILED,
                    errorText = UiText.DynamicString("Not enough storage space"),
                ),
            onRetryClick = {},
        )
    }
}

@Composable
fun CancelDownloadDialog(onCancel: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(CoreR.string.cancel_download),
        text = stringResource(CoreR.string.cancel_download_message),
        confirmLabel = stringResource(CoreR.string.stop_download),
        cancelLabel = stringResource(CoreR.string.cancel),
        onConfirm = onCancel,
        onDismiss = onDismiss,
    )
}

@Composable
@Preview
private fun CancelDownloadDialogPreview() {
    KanapTheme { CancelDownloadDialog(onCancel = {}, onDismiss = {}) }
}

@Composable
fun DeleteDownloadDialog(onDelete: () -> Unit, onDismiss: () -> Unit, count: Int = 1) {
    ConfirmDialog(
        title =
            if (count == 1) stringResource(CoreR.string.delete_download)
            else pluralStringResource(CoreR.plurals.delete_downloads, count, count),
        text = stringResource(CoreR.string.delete_download_message),
        confirmLabel = stringResource(CoreR.string.remove),
        cancelLabel = stringResource(CoreR.string.cancel),
        onConfirm = onDelete,
        onDismiss = onDismiss,
    )
}

@Composable
@Preview
private fun DeleteDownloadDialogPreview() {
    KanapTheme { DeleteDownloadDialog(onDelete = {}, onDismiss = {}) }
}
