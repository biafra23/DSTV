package com.dreamingspanish.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme as TvMaterialTheme
import androidx.tv.material3.NavigationDrawer
import androidx.tv.material3.NavigationDrawerItem
import androidx.tv.material3.NavigationDrawerItemDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.dreamingspanish.tv.navigation.HistoryRoute
import com.dreamingspanish.tv.navigation.HomeRoute
import com.dreamingspanish.tv.navigation.MyListRoute
import com.dreamingspanish.tv.navigation.PlayerRoute
import com.dreamingspanish.tv.navigation.ProgressRoute
import com.dreamingspanish.tv.navigation.QueueRoute
import com.dreamingspanish.tv.navigation.SearchRoute
import com.dreamingspanish.tv.navigation.SeriesDetailRoute
import com.dreamingspanish.tv.navigation.SeriesRoute
import com.dreamingspanish.tv.navigation.SettingsRoute
import com.dreamingspanish.tv.navigation.VideoDetailRoute
import com.dreamingspanish.tv.ui.HistoryScreen
import com.dreamingspanish.tv.ui.MyListScreen
import com.dreamingspanish.tv.ui.ProgressScreen
import com.dreamingspanish.tv.ui.QueueScreen
import com.dreamingspanish.tv.ui.SearchScreen
import com.dreamingspanish.tv.ui.SeriesDetailScreen
import com.dreamingspanish.tv.ui.SeriesScreen
import com.dreamingspanish.tv.ui.SettingsScreen
import com.dreamingspanish.tv.ui.TvHomeScreen
import com.dreamingspanish.tv.ui.VideoDetailScreen
import com.dreamingspanish.tv.ui.theme.dreamingTvColorScheme

class TvActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TvMaterialTheme(colorScheme = dreamingTvColorScheme()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RectangleShape
                ) {
                    TvNavHost()
                }
            }
        }
    }
}

@Composable
fun TvNavHost() {
    val backStack = remember { mutableStateListOf<NavKey>(HomeRoute) }
    val currentRoute by remember { derivedStateOf { backStack.lastOrNull() } }

    val isTopLevel = when (currentRoute) {
        HomeRoute,
        SearchRoute,
        SeriesRoute,
        MyListRoute,
        HistoryRoute,
        QueueRoute,
        ProgressRoute,
        SettingsRoute,
        is SeriesDetailRoute -> true
        else -> false
    }

    fun navigateTopLevel(target: NavKey) {
        if (currentRoute != target) {
            backStack.clear()
            backStack.add(HomeRoute)
            if (target != HomeRoute) {
                backStack.add(target)
            }
        }
    }

    if (isTopLevel) {
        NavigationDrawer(
            drawerContent = {
                val drawerItemColors = NavigationDrawerItemDefaults.colors(
                    contentColor = TvMaterialTheme.colorScheme.onSurface,
                    inactiveContentColor = TvMaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                    selectedContentColor = TvMaterialTheme.colorScheme.primary,
                    focusedContentColor = TvMaterialTheme.colorScheme.inverseOnSurface,
                    pressedContentColor = TvMaterialTheme.colorScheme.inverseOnSurface
                )

                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(12.dp)
                ) {
                    NavigationDrawerItem(
                        selected = currentRoute == HomeRoute,
                        onClick = { navigateTopLevel(HomeRoute) },
                        leadingContent = { Icon(Icons.Default.Home, contentDescription = null) },
                        colors = drawerItemColors
                    ) {
                        Text(stringResource(R.string.nav_home))
                    }

                    NavigationDrawerItem(
                        selected = currentRoute == SearchRoute,
                        onClick = { navigateTopLevel(SearchRoute) },
                        leadingContent = { Icon(Icons.Default.Search, contentDescription = null) },
                        colors = drawerItemColors
                    ) {
                        Text(stringResource(R.string.nav_search))
                    }

                    NavigationDrawerItem(
                        selected = currentRoute == SeriesRoute || currentRoute is SeriesDetailRoute,
                        onClick = { navigateTopLevel(SeriesRoute) },
                        leadingContent = { Icon(Icons.Default.VideoLibrary, contentDescription = null) },
                        colors = drawerItemColors
                    ) {
                        Text(stringResource(R.string.nav_series))
                    }

                    NavigationDrawerItem(
                        selected = currentRoute == MyListRoute,
                        onClick = { navigateTopLevel(MyListRoute) },
                        leadingContent = { Icon(Icons.Default.Bookmark, contentDescription = null) },
                        colors = drawerItemColors
                    ) {
                        Text(stringResource(R.string.nav_my_list))
                    }

                    NavigationDrawerItem(
                        selected = currentRoute == HistoryRoute,
                        onClick = { navigateTopLevel(HistoryRoute) },
                        leadingContent = { Icon(Icons.Default.History, contentDescription = null) },
                        colors = drawerItemColors
                    ) {
                        Text(stringResource(R.string.nav_history))
                    }

                    NavigationDrawerItem(
                        selected = currentRoute == QueueRoute,
                        onClick = { navigateTopLevel(QueueRoute) },
                        leadingContent = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                        colors = drawerItemColors
                    ) {
                        Text(stringResource(R.string.nav_queue))
                    }

                    NavigationDrawerItem(
                        selected = currentRoute == ProgressRoute,
                        onClick = { navigateTopLevel(ProgressRoute) },
                        leadingContent = { Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null) },
                        colors = drawerItemColors
                    ) {
                        Text(stringResource(R.string.nav_progress))
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    NavigationDrawerItem(
                        selected = currentRoute == SettingsRoute,
                        onClick = { navigateTopLevel(SettingsRoute) },
                        leadingContent = { Icon(Icons.Default.Settings, contentDescription = null) },
                        colors = drawerItemColors
                    ) {
                        Text(stringResource(R.string.nav_settings))
                    }
                }
            }
        ) {
            TvNavDisplay(
                backStack = backStack,
                onNavigateTopLevel = ::navigateTopLevel
            )
        }
    } else {
        TvNavDisplay(
            backStack = backStack,
            onNavigateTopLevel = ::navigateTopLevel
        )
    }
}

@Composable
fun TvNavDisplay(
    backStack: MutableList<NavKey>,
    onNavigateTopLevel: (NavKey) -> Unit
) {
    val versionString = "${BuildConfig.APPLICATION_ID} ${BuildConfig.VERSION_NAME}"

    NavDisplay(
        backStack = backStack,
        entryProvider = entryProvider {
            entry<HomeRoute> {
                TvHomeScreen(
                    onVideoClick = { videoId ->
                        backStack.add(VideoDetailRoute(videoId))
                    },
                    onSeriesClick = { series ->
                        backStack.add(SeriesDetailRoute(series.id))
                    },
                    onOpenSettings = { onNavigateTopLevel(SettingsRoute) },
                    onOpenProgress = { onNavigateTopLevel(ProgressRoute) }
                )
            }

            entry<SearchRoute> {
                SearchScreen(
                    onVideoClick = { videoId ->
                        backStack.add(VideoDetailRoute(videoId))
                    }
                )
            }

            entry<SeriesRoute> {
                SeriesScreen(
                    onSeriesClick = { series ->
                        backStack.add(SeriesDetailRoute(series.id))
                    }
                )
            }

            entry<MyListRoute> {
                MyListScreen(
                    onVideoClick = { videoId ->
                        backStack.add(VideoDetailRoute(videoId))
                    },
                    onSeriesClick = { series ->
                        backStack.add(SeriesDetailRoute(series.id))
                    }
                )
            }

            entry<HistoryRoute> {
                HistoryScreen(
                    onVideoClick = { videoId ->
                        backStack.add(VideoDetailRoute(videoId))
                    }
                )
            }

            entry<QueueRoute> {
                QueueScreen(
                    onVideoClick = { videoId ->
                        backStack.add(VideoDetailRoute(videoId))
                    }
                )
            }

            entry<ProgressRoute> {
                ProgressScreen(
                    onOpenSettings = { onNavigateTopLevel(SettingsRoute) }
                )
            }

            entry<SettingsRoute> {
                SettingsScreen(versionString = versionString)
            }

            entry<SeriesDetailRoute> { route ->
                SeriesDetailScreen(
                    seriesId = route.seriesId,
                    onVideoClick = { videoId ->
                        backStack.add(VideoDetailRoute(videoId))
                    },
                    onBackClick = {
                        if (backStack.size > 1) {
                            backStack.removeAt(backStack.lastIndex)
                        }
                    }
                )
            }

            entry<VideoDetailRoute> { route ->
                VideoDetailScreen(
                    videoId = route.videoId,
                    onPlayClick = { videoId, videoUrl, title, guides, level, durationSeconds, endCutoutSeconds ->
                        backStack.add(
                            PlayerRoute(
                                videoId = videoId,
                                videoUrl = videoUrl,
                                title = title,
                                guides = guides,
                                level = level,
                                durationSeconds = durationSeconds,
                                endCutoutSeconds = endCutoutSeconds
                            )
                        )
                    },
                    onOpenSettings = { onNavigateTopLevel(SettingsRoute) },
                    onBackClick = {
                        if (backStack.size > 1) {
                            backStack.removeAt(backStack.lastIndex)
                        }
                    }
                )
            }

            entry<PlayerRoute> { route ->
                AndroidTVPlayer(
                    videoId = route.videoId,
                    videoUrl = route.videoUrl,
                    title = route.title,
                    guides = route.guides,
                    level = route.level,
                    durationSeconds = route.durationSeconds,
                    endCutoutSeconds = route.endCutoutSeconds
                )
            }
        }
    )
}
