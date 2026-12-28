package app.kanap.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import app.kanap.core.R as CoreR
import app.kanap.data.Preference as PreferenceBackend
import app.kanap.ui.components.BaseDialog
import app.kanap.ui.theme.KanapTheme
import app.kanap.viewmodel.settings.PreferenceIntInput
import app.kanap.viewmodel.settings.PreferenceItem
import app.kanap.viewmodel.settings.PreferenceLongInput
import app.kit.theme.Space

@Composable
fun <T : Any> SettingsNumberInputCard(
    preference: PreferenceItem,
    value: T,
    @StringRes suffixRes: Int?,
    parse: (String) -> T?,
    onUpdate: (T) -> Unit,
    index: Int = 0,
    count: Int = 1,
) {
    var showDialog by remember { mutableStateOf(false) }
    val suffix = suffixRes?.let { stringResource(it) }

    PreferenceRow(
        preference,
        index,
        count,
        summary = listOfNotNull(value, suffix).joinToString(" "),
    ) {
        showDialog = true
    }

    if (showDialog) {
        SettingsNumberInputDialog(
            preference = preference,
            initialValue = value.toString(),
            onUpdate = { text ->
                parse(text)?.let {
                    showDialog = false
                    onUpdate(it)
                }
            },
            onDismissRequest = { showDialog = false },
            suffix = suffix,
        )
    }
}

@Preview
@Composable
private fun SettingsIntInputCardPreview() {
    KanapTheme {
        SettingsNumberInputCard(
            preference =
                PreferenceIntInput(
                    nameStringResource = CoreR.string.settings_cache_size,
                    backendPreference = PreferenceBackend("", 0),
                ),
            value = 25,
            suffixRes = CoreR.string.mb,
            parse = { it.toIntOrNull() },
            onUpdate = {},
        )
    }
}

@Preview
@Composable
private fun SettingsLongInputCardPreview() {
    KanapTheme {
        SettingsNumberInputCard(
            preference =
                PreferenceLongInput(
                    nameStringResource = CoreR.string.settings_cache_size,
                    backendPreference = PreferenceBackend("", 0L),
                ),
            value = 25L,
            suffixRes = CoreR.string.mb,
            parse = { it.toLongOrNull() },
            onUpdate = {},
        )
    }
}

@Composable
fun SettingsNumberInputDialog(
    preference: PreferenceItem,
    initialValue: String,
    onUpdate: (String) -> Unit,
    onDismissRequest: () -> Unit,
    suffix: String? = null,
) {
    var textFieldValue by remember {
        mutableStateOf(
            TextFieldValue(text = initialValue, selection = TextRange(initialValue.length)),
        )
    }

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(true) { focusRequester.requestFocus() }

    BaseDialog(
        title = stringResource(preference.nameStringResource),
        onDismiss = onDismissRequest,
        negativeButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(CoreR.string.cancel))
            }
        },
        positiveButton = {
            TextButton(onClick = { onUpdate(textFieldValue.text) }) {
                Text(text = stringResource(CoreR.string.save))
            }
        },
    ) { contentPadding ->
        Column(modifier = Modifier.padding(contentPadding)) {
            preference.descriptionStringRes?.let {
                Text(
                    text = stringResource(it),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(Space.S16))
            }
            TextField(
                value = textFieldValue,
                onValueChange = {
                    if (it.text.all(Char::isDigit)) textFieldValue = it
                },
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                suffix = { suffix?.let { Text(text = it) } },
                keyboardOptions =
                    KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onUpdate(textFieldValue.text) }),
                singleLine = true,
                shape = TextFieldDefaults.roundedShape,
                colors = TextFieldDefaults.tonalColors(),
            )
        }
    }
}

@Preview
@Composable
private fun SettingsNumberInputDialogPreview() {
    KanapTheme {
        SettingsNumberInputDialog(
            preference =
                PreferenceIntInput(
                    nameStringResource = CoreR.string.settings_cache_size,
                    descriptionStringRes = CoreR.string.settings_cache_size_message,
                    backendPreference = PreferenceBackend("", 0),
                    suffixRes = CoreR.string.mb,
                ),
            initialValue = "20",
            onUpdate = {},
            onDismissRequest = {},
        )
    }
}
