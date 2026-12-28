package app.kanap.tv.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.data.model.CollectionType
import app.kanap.preview.dummyCollections
import app.kanap.tv.ui.components.Direction
import app.kanap.tv.ui.components.ItemCard
import app.kanap.tv.ui.components.KanapTheme
import app.kanap.viewmodel.library.MediaAction
import app.kanap.viewmodel.library.MediaState
import app.kanap.viewmodel.library.MediaViewModel
import app.kit.theme.Space
import java.util.UUID

@Composable
fun MediaScreen(
    navigateToLibrary: (libraryId: UUID, libraryName: String, libraryType: CollectionType) -> Unit,
    isLoading: (Boolean) -> Unit,
    viewModel: MediaViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(true) { viewModel.loadData() }

    LaunchedEffect(state.isLoading) { isLoading(state.isLoading) }

    LibrariesScreenLayout(
        state = state,
        onAction = { action ->
            when (action) {
                is MediaAction.OnItemClick -> {
                    navigateToLibrary(action.item.id, action.item.name, action.item.type)
                }
                else -> Unit
            }
            viewModel.onAction(action)
        },
    )
}

@Composable
private fun LibrariesScreenLayout(state: MediaState, onAction: (MediaAction) -> Unit) {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(state.libraries) { focusRequester.requestFocus() }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        horizontalArrangement = Arrangement.spacedBy(Space.S32),
        verticalArrangement = Arrangement.spacedBy(Space.S32),
        contentPadding =
            PaddingValues(
                start = Space.S32,
                top = Space.S8,
                end = Space.S32,
                bottom = Space.S32,
            ),
        modifier = Modifier.focusRequester(focusRequester),
    ) {
        items(state.libraries, key = { it.id }) { library ->
            ItemCard(
                item = library,
                direction = Direction.HORIZONTAL,
                onClick = { onAction(MediaAction.OnItemClick(library)) },
            )
        }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun LibrariesScreenLayoutPreview() {
    KanapTheme {
        LibrariesScreenLayout(state = MediaState(libraries = dummyCollections), onAction = {})
    }
}
