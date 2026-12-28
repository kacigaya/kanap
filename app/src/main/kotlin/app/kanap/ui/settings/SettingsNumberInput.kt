package app.kanap.ui.settings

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
import androidx.compose.ui.util.fastFilterNotNull
import app.kanap.core.R as CoreR
import app.kanap.data.Preference as PreferenceBackend
import app.kanap.ui.components.BaseDialog
import app.kanap.ui.theme.KanapTheme
import app.kanap.viewmodel.settings.PreferenceIntInput
import app.kanap.viewmodel.settings.PreferenceItem
import app.kanap.viewmodel.settings.PreferenceLongInput
import app.kit.theme.Space

@Composable
fun SettingsIntInputCard(
    preference: PreferenceIntInput,
    onUpdate: (value: Int) -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
) {
    var showDialog by remember { mutableStateOf(false) }

    val prefix = preference.prefixRes?.let { stringResource(it) }

    val suffix = preference.suffixRes?.let { stringResource(it) }

    SettingsNumberInputCard(
        preference = preference,
        text = listOf(prefix, preference.value, suffix).fastFilterNotNull().joinToString(" "),
        onClick = { showDialog = true },
        modifier = modifier,
        index = index,
        count = count,
    )

    if (showDialog) {
        SettingsIntInputDialog(
            preference = preference,
            onUpdate = { value ->
                showDialog = false
                onUpdate(value)
            },
            onDismissRequest = { showDialog = false },
        )
    }
}

@Composable
fun SettingsLongInputCard(
    preference: PreferenceLongInput,
    onUpdate: (value: Long) -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
) {
    var showDialog by remember { mutableStateOf(false) }

    val prefix = preference.prefixRes?.let { stringResource(it) }

    val suffix = preference.suffixRes?.let { stringResource(it) }

    SettingsNumberInputCard(
        preference = preference,
        text = listOf(prefix, preference.value, suffix).fastFilterNotNull().joinToString(" "),
        onClick = { showDialog = true },
        modifier = modifier,
        index = index,
        count = count,
    )

    if (showDialog) {
        SettingsLongInputDialog(
            preference = preference,
            onUpdate = { value ->
                showDialog = false
                onUpdate(value)
            },
            onDismissRequest = { showDialog = false },
        )
    }
}

@Composable
fun SettingsNumberInputCard(
    preference: PreferenceItem,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
) {
    PreferenceRow(preference, index, count, modifier, summary = text, onClick = onClick)
}

@Preview
@Composable
private fun SettingsIntInputCardPreview() {
    KanapTheme {
        SettingsIntInputCard(
            preference =
                PreferenceIntInput(
                    nameStringResource = CoreR.string.settings_cache_size,
                    backendPreference = PreferenceBackend("", 0),
                    suffixRes = CoreR.string.mb,
                    value = 25,
                ),
            onUpdate = {},
        )
    }
}

@Preview
@Composable
private fun SettingsLongInputCardPreview() {
    KanapTheme {
        SettingsLongInputCard(
            preference =
                PreferenceLongInput(
                    nameStringResource = CoreR.string.settings_cache_size,
                    backendPreference = PreferenceBackend("", 0L),
                    suffixRes = CoreR.string.mb,
                    value = 25,
                ),
            onUpdate = {},
        )
    }
}

@Composable
fun SettingsIntInputDialog(
    preference: PreferenceIntInput,
    onUpdate: (value: Int) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val suffix = preference.suffixRes?.let { stringResource(it) }

    SettingsNumberInputDialog(
        preference = preference,
        initialValue = preference.value.toString(),
        onUpdate = { value -> value.toIntOrNull()?.let { value -> onUpdate(value) } },
        onDismissRequest = onDismissRequest,
        suffix = suffix,
    )
}

@Composable
fun SettingsLongInputDialog(
    preference: PreferenceLongInput,
    onUpdate: (value: Long) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val suffix = preference.suffixRes?.let { stringResource(it) }

    SettingsNumberInputDialog(
        preference = preference,
        initialValue = preference.value.toString(),
        onUpdate = { value -> value.toLongOrNull()?.let { value -> onUpdate(value) } },
        onDismissRequest = onDismissRequest,
        suffix = suffix,
    )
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

    // Only digits pattern
    val pattern = remember { Regex("^\\d+\$") }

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
                    if (it.text.isEmpty() || it.text.matches(pattern)) {
                        textFieldValue = it
                    }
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
