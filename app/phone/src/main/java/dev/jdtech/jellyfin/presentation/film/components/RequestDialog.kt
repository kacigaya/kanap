package dev.jdtech.jellyfin.presentation.film.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.jdtech.jellyfin.core.R as CoreR
import dev.jdtech.jellyfin.film.presentation.requests.RequestDialogState
import dev.jdtech.jellyfin.presentation.theme.FindroidTheme
import dev.jdtech.jellyfin.presentation.theme.spacings
import dev.jdtech.jellyfin.seerr.SeerrMedia
import dev.jdtech.jellyfin.seerr.SeerrMediaType
import dev.jdtech.jellyfin.seerr.SeerrSeason
import dev.jdtech.jellyfin.seerr.SeerrStatus

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RequestDialog(
    state: RequestDialogState,
    onRequest: (seasons: List<Int>) -> Unit,
    onDismiss: () -> Unit,
) {
    val media = state.media
    var selectedSeasons by rememberSaveable(media.id) { mutableStateOf(emptyList<Int>()) }
    val canRequest =
        if (media.type == SeerrMediaType.TV) {
            media.status != SeerrStatus.BLOCKLISTED &&
                state.seasons.orEmpty().any { it.status.canRequest }
        } else {
            media.status.canRequest
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = media.title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacings.small),
            ) {
                media.status.labelRes?.let { labelRes ->
                    Text(
                        text = stringResource(labelRes),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLargeEmphasized,
                    )
                }
                media.overview?.let { overview ->
                    Text(text = overview, maxLines = 6, overflow = TextOverflow.Ellipsis)
                }
                state.seasons?.forEach { season ->
                    SeasonRow(
                        season = season,
                        checked = season.number in selectedSeasons,
                        enabled =
                            season.status.canRequest &&
                                media.status != SeerrStatus.BLOCKLISTED &&
                                !state.isLoading,
                        onCheckedChange = { checked ->
                            selectedSeasons =
                                if (checked) selectedSeasons + season.number
                                else selectedSeasons - season.number
                        },
                    )
                }
                if (state.isLoading) {
                    LoadingIndicator(
                        modifier = Modifier.size(48.dp).align(Alignment.CenterHorizontally),
                    )
                }
                state.error?.let { error ->
                    Text(text = error.asString(), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            if (canRequest) {
                Button(
                    onClick = { onRequest(selectedSeasons.sorted()) },
                    shapes = ButtonDefaults.shapes(),
                    enabled =
                        !state.isLoading &&
                            (media.type == SeerrMediaType.MOVIE || selectedSeasons.isNotEmpty()),
                ) {
                    Text(text = stringResource(CoreR.string.seerr_request))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                Text(text = stringResource(CoreR.string.close))
            }
        },
    )
}

@Composable
private fun SeasonRow(
    season: SeerrSeason,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Checkbox,
                    onValueChange = onCheckedChange,
                ),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacings.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        Column {
            Text(
                text = season.name ?: stringResource(CoreR.string.season_number, season.number),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyLarge,
            )
            season.status.labelRes?.let { labelRes ->
                Text(text = stringResource(labelRes), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Preview
@Composable
private fun RequestDialogPreview() {
    FindroidTheme {
        RequestDialog(
            state =
                RequestDialogState(
                    media =
                        SeerrMedia(
                            id = 1,
                            type = SeerrMediaType.TV,
                            title = "Severance",
                            year = "2022",
                            overview = "Mark leads a team of office workers.",
                            posterUrl = null,
                            status = SeerrStatus.PARTIALLY_AVAILABLE,
                        ),
                    seasons =
                        listOf(
                            SeerrSeason(1, "Season 1", SeerrStatus.AVAILABLE),
                            SeerrSeason(2, "Season 2", SeerrStatus.NONE),
                        ),
                ),
            onRequest = {},
            onDismiss = {},
        )
    }
}
