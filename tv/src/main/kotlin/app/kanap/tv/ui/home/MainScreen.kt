package app.kanap.tv.ui.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Tab
import androidx.tv.material3.TabDefaults
import androidx.tv.material3.TabRow
import androidx.tv.material3.TabRowDefaults
import androidx.tv.material3.Text
import app.kanap.core.R as CoreR
import app.kanap.data.model.CollectionType
import app.kanap.data.model.User
import app.kanap.kanap
import app.kanap.preview.dummyUser
import app.kanap.tv.ui.components.DecorativeIcon
import app.kanap.tv.ui.components.KanapTheme
import app.kanap.tv.ui.components.LoadingIndicator
import app.kanap.tv.ui.components.UserAvatar
import app.kanap.tv.ui.library.MediaScreen
import app.kanap.viewmodel.MainViewModel
import app.kit.theme.Space
import java.util.UUID
import org.jellyfin.sdk.model.api.BaseItemKind

@Composable
fun MainScreen(
    navigateToSettings: () -> Unit,
    navigateToLibrary: (libraryId: UUID, libraryName: String, libraryType: CollectionType) -> Unit,
    navigateToMovie: (itemId: UUID) -> Unit,
    navigateToShow: (itemId: UUID) -> Unit,
    navigateToPlayer: (itemId: UUID, itemKind: BaseItemKind) -> Unit,
    mainViewModel: MainViewModel = viewModel(),
) {
    val user by mainViewModel.user.collectAsState()

    LaunchedEffect(true) { mainViewModel.loadUser() }

    MainScreenLayout(
        user = user,
        navigateToSettings = navigateToSettings,
        navigateToLibrary = navigateToLibrary,
        navigateToMovie = navigateToMovie,
        navigateToShow = navigateToShow,
        navigateToPlayer = navigateToPlayer,
    )
}

enum class TabDestination(@param:DrawableRes val icon: Int, @param:StringRes val label: Int) {
    Search(CoreR.drawable.ic_search, CoreR.string.search),
    Home(CoreR.drawable.ic_home, CoreR.string.title_home),
    Libraries(CoreR.drawable.ic_library, CoreR.string.libraries),
}

@Composable
private fun MainScreenLayout(
    user: User?,
    navigateToSettings: () -> Unit,
    navigateToLibrary: (libraryId: UUID, libraryName: String, libraryType: CollectionType) -> Unit,
    navigateToMovie: (itemId: UUID) -> Unit,
    navigateToShow: (itemId: UUID) -> Unit,
    navigateToPlayer: (itemId: UUID, itemKind: BaseItemKind) -> Unit,
) {
    var focusedTabIndex by rememberSaveable { mutableIntStateOf(1) }
    var activeTabIndex by rememberSaveable { mutableIntStateOf(focusedTabIndex) }

    var isLoading by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxWidth().height(80.dp).padding(horizontal = Space.S24),
        ) {
            DecorativeIcon(
                icon = CoreR.drawable.ic_logo,
                tint = Color.Unspecified,
                modifier = Modifier.size(32.dp).align(Alignment.CenterStart),
            )
            TabRow(
                selectedTabIndex = focusedTabIndex,
                indicator = { tabPositions, isActivated ->
                    // FocusedTab's indicator
                    PillBorderIndicator(
                        currentTabPosition = tabPositions[focusedTabIndex],
                        doesTabRowHaveFocus = isActivated,
                    )

                    // SelectedTab's indicator
                    TabRowDefaults.PillIndicator(
                        currentTabPosition = tabPositions[activeTabIndex],
                        activeColor = Color.White,
                        inactiveColor = Color.White,
                        doesTabRowHaveFocus = isActivated,
                    )
                },
                modifier = Modifier.align(Alignment.Center),
            ) {
                TabDestination.entries.forEachIndexed { index, tab ->
                    Tab(
                        selected = activeTabIndex == index,
                        onFocus = { focusedTabIndex = index },
                        colors =
                            TabDefaults.pillIndicatorTabColors(
                                contentColor =
                                    MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                                selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                                focusedContentColor =
                                    MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                                focusedSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        onClick = {
                            focusedTabIndex = index
                            activeTabIndex = index
                        },
                        modifier =
                            Modifier.padding(horizontal = Space.S24 / 2, vertical = Space.S8),
                    ) {
                        DecorativeIcon(icon = tab.icon, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(Space.S4))
                        Text(
                            text = stringResource(id = tab.label),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(Space.S16),
                modifier = Modifier.align(Alignment.CenterEnd),
            ) {
                if (isLoading) {
                    LoadingIndicator()
                }
                ProfileButton(user = user, onClick = navigateToSettings)
            }
        }
        when (activeTabIndex) {
            1 -> {
                HomeScreen(
                    navigateToMovie = navigateToMovie,
                    navigateToShow = navigateToShow,
                    navigateToPlayer = navigateToPlayer,
                    isLoading = { isLoading = it },
                )
            }
            2 -> {
                MediaScreen(navigateToLibrary = navigateToLibrary, isLoading = { isLoading = it })
            }
        }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun MainScreenLayoutPreview() {
    KanapTheme {
        MainScreenLayout(
            user = dummyUser,
            navigateToSettings = {},
            navigateToLibrary = { _, _, _ -> },
            navigateToMovie = {},
            navigateToShow = {},
            navigateToPlayer = { _, _ -> },
        )
    }
}

/**
 * Adds a pill shaped border indicator behind the tab
 *
 * @param currentTabPosition position of the current selected tab
 * @param doesTabRowHaveFocus whether any tab in TabRow is focused
 *
 * This component is adapted from androidx.tv.material3.TabRowDefaults.PillIndicator
 */
@Composable
fun PillBorderIndicator(currentTabPosition: DpRect, doesTabRowHaveFocus: Boolean) {
    val width by
        animateDpAsState(targetValue = currentTabPosition.width, label = "PillIndicator.width")
    val height = currentTabPosition.height
    val leftOffset by
        animateDpAsState(targetValue = currentTabPosition.left, label = "PillIndicator.leftOffset")
    val topOffset = currentTabPosition.top

    val borderColor by
        animateColorAsState(
            targetValue = if (doesTabRowHaveFocus) Color.White else Color.Transparent,
            label = "PillIndicator.pillColor",
        )

    Box(
        Modifier.fillMaxWidth()
            .wrapContentSize(Alignment.BottomStart)
            .offset(x = leftOffset, y = topOffset)
            .width(width)
            .height(height)
            .border(width = 4.dp, color = borderColor, shape = RoundedCornerShape(50))
            .zIndex(-1f),
    )
}

@Composable
fun ProfileButton(user: User?, onClick: () -> Unit) {
    UserAvatar(
        user = user,
        baseUrl =
            if (LocalInspectionMode.current) null else LocalContext.current.kanap.api.api.baseUrl,
        iconSize = 16.dp,
        onClick = onClick,
        modifier = Modifier.width(32.dp),
    )
}

@Preview
@Composable
private fun ProfileButtonPreview() {
    KanapTheme { ProfileButton(user = dummyUser, onClick = {}) }
}
