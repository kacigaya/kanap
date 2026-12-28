package app.kanap.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.core.layout.WindowSizeClass
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapPerson
import app.kanap.preview.dummyMovies
import app.kanap.preview.dummyPersonDetail
import app.kanap.ui.components.rememberSafePadding
import app.kanap.ui.theme.KanapTheme
import app.kanap.viewmodel.detail.PersonAction
import app.kanap.viewmodel.detail.PersonState
import app.kanap.viewmodel.detail.PersonViewModel
import app.kit.theme.Space
import app.kit.ui.Bone
import app.kit.ui.Skeleton
import coil3.compose.AsyncImage
import java.util.UUID

@Composable
fun PersonScreen(
    personId: UUID,
    navigateBack: () -> Unit,
    navigateHome: () -> Unit,
    navigateToItem: (item: KanapItem) -> Unit,
    viewModel: PersonViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { viewModel.loadPerson(personId) }

    PersonScreenLayout(
        state = state,
        onAction = { action ->
            when (action) {
                is PersonAction.NavigateBack -> navigateBack()
                is PersonAction.NavigateHome -> navigateHome()
                is PersonAction.NavigateToItem -> navigateToItem(action.item)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PersonScreenLayout(state: PersonState, onAction: (PersonAction) -> Unit) {
    val safePadding = rememberSafePadding()
    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass

    Box(modifier = Modifier.fillMaxSize()) {
        state.person?.let { person ->
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Spacer(Modifier.height(safePadding.top + Space.S24))
                if (
                    windowSizeClass.isWidthAtLeastBreakpoint(
                        WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(safePadding.sides),
                        horizontalArrangement = Arrangement.spacedBy(Space.S24),
                    ) {
                        PersonImage(person)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(Space.S16),
                        ) {
                            PersonText(person, maxOverviewLines = 12)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(safePadding.sides),
                        verticalArrangement = Arrangement.spacedBy(Space.S16),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        PersonImage(person)
                        PersonText(person, maxOverviewLines = 4)
                    }
                }

                Spacer(Modifier.height(Space.S24))

                Column(verticalArrangement = Arrangement.spacedBy(Space.S24)) {
                    ItemCardRow(
                        title = stringResource(CoreR.string.movies_label),
                        items = state.starredInMovies,
                        contentPadding = safePadding.sides,
                        onItemClick = { onAction(PersonAction.NavigateToItem(it)) },
                    )
                    ItemCardRow(
                        title = stringResource(CoreR.string.shows_label),
                        items = state.starredInShows,
                        contentPadding = safePadding.sides,
                        onItemClick = { onAction(PersonAction.NavigateToItem(it)) },
                    )
                }

                Spacer(Modifier.height(safePadding.bottom + Space.S24))
            }
        } ?: PersonSkeleton()

        ItemTopBar(
            onBackClick = { onAction(PersonAction.NavigateBack) },
            onHomeClick = { onAction(PersonAction.NavigateHome) },
        )
    }
}

@Composable
private fun PersonText(person: KanapPerson, maxOverviewLines: Int) {
    Text(
        text = person.name,
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.headlineMediumEmphasized,
    )
    if (person.overview.isNotBlank()) {
        OverviewText(text = person.overview, maxCollapsedLines = maxOverviewLines)
    }
}

private val PortraitSize = 280.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PersonSkeleton() {
    val safePadding = rememberSafePadding()
    Skeleton(label = stringResource(CoreR.string.loading)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.S24),
            verticalArrangement = Arrangement.spacedBy(Space.S16),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(safePadding.top + Space.S8))
            Bone(
                modifier = Modifier.size(PortraitSize),
                shape = MaterialShapes.Cookie9Sided.toShape(),
            )
            Bone(modifier = Modifier.width(200.dp).height(Space.S32))
            Bone(modifier = Modifier.fillMaxWidth().height(Space.S16))
            Bone(modifier = Modifier.fillMaxWidth().height(Space.S16))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PersonImage(person: KanapPerson) {
    AsyncImage(
        model = person.images.primary,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = Alignment.TopCenter,
        modifier =
            Modifier.size(PortraitSize)
                .clip(MaterialShapes.Cookie9Sided.toShape())
                .background(MaterialTheme.colorScheme.surfaceContainer),
    )
}

@PreviewScreenSizes
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PersonScreenLayoutPreview() {
    KanapTheme {
        PersonScreenLayout(
            state = PersonState(person = dummyPersonDetail, starredInMovies = dummyMovies),
            onAction = {},
        )
    }
}
