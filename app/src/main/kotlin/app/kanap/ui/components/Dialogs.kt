package app.kanap.ui.components

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import app.kanap.core.R as CoreR
import app.kanap.ui.theme.KanapTheme
import app.kit.theme.Space

@Composable
fun BaseDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(contentPadding: PaddingValues) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().heightIn(max = 540.dp),
            shape = RoundedCornerShape(28.dp),
        ) {
            Column(modifier = Modifier.padding(top = Space.S24)) {
                Text(
                    text = title,
                    modifier = Modifier.padding(horizontal = Space.S24).fillMaxWidth(),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(modifier = Modifier.height(Space.S16))
                content(PaddingValues(horizontal = Space.S24))
            }
        }
    }
}

@Composable
fun BaseDialog(
    title: String,
    onDismiss: () -> Unit,
    negativeButton: @Composable () -> Unit,
    positiveButton: @Composable () -> Unit,
    content: @Composable ColumnScope.(contentPadding: PaddingValues) -> Unit,
) {
    BaseDialog(title = title, onDismiss = onDismiss) { contentPadding ->
        content(contentPadding)
        Spacer(modifier = Modifier.height(Space.S24))
        Row(
            modifier = Modifier.padding(horizontal = Space.S24).fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            negativeButton()
            positiveButton()
        }
        Spacer(modifier = Modifier.height(Space.S24))
    }
}

@Preview
@Composable
private fun BaseDialogPreview() {
    KanapTheme {
        BaseDialog(title = "Dialog Title", onDismiss = {}) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Red))
        }
    }
}

@Preview
@Composable
private fun BaseDialogButtonsPreview() {
    KanapTheme {
        BaseDialog(
            title = "Dialog Title",
            negativeButton = { TextButton(onClick = {}) { Text(text = "Negative") } },
            positiveButton = { TextButton(onClick = {}) { Text(text = "Positive") } },
            onDismiss = {},
        ) {
            Box(modifier = Modifier.fillMaxSize().weight(1f, fill = false).background(Color.Red))
        }
    }
}

@Composable
fun ErrorDialog(exception: Throwable, onDismissRequest: () -> Unit) {
    val context = LocalContext.current

    Dialog(onDismissRequest = { onDismissRequest() }) {
        Card(
            modifier = Modifier.fillMaxWidth().heightIn(200.dp, max = 540.dp),
            shape = RoundedCornerShape(28.dp),
        ) {
            Column {
                Spacer(modifier = Modifier.height(Space.S24))
                Text(
                    text = exception.message ?: stringResource(CoreR.string.unknown_error),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Space.S24),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(modifier = Modifier.height(Space.S16))
                HorizontalDivider()
                Column(
                    modifier =
                        Modifier.weight(1f)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .verticalScroll(rememberScrollState()),
                ) {
                    Spacer(modifier = Modifier.height(Space.S8))
                    Text(
                        text = exception.stackTraceToString(),
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                HorizontalDivider()
                Spacer(modifier = Modifier.height(Space.S8))
                Row(
                    modifier =
                        Modifier.fillMaxWidth()
                            .padding(
                                start = Space.S16,
                                top = Space.S4,
                                end = Space.S16,
                                bottom = Space.S8,
                            ),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = {
                            val sendIntent =
                                Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${exception.message}\n ${exception.stackTraceToString()}",
                                    )
                                    type = "text/plain"
                                }
                            val shareIntent = Intent.createChooser(sendIntent, null)
                            context.startActivity(shareIntent)
                        },
                    ) {
                        Text(stringResource(CoreR.string.share))
                    }
                    TextButton(onClick = { onDismissRequest() }) {
                        Text(stringResource(CoreR.string.close))
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun ErrorDialogPreview() {
    KanapTheme {
        ErrorDialog(exception = Exception("Error loading data"), onDismissRequest = {})
    }
}
