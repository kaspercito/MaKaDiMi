package com.kaspercito.makadimi.ui.screen.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import com.kaspercito.makadimi.ui.icon.KeyboardArrowDown
import com.kaspercito.makadimi.ui.icon.Tune
import com.kaspercito.makadimi.ui.icon.Check
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import com.kaspercito.makadimi.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import makadimi.composeapp.generated.resources.playlist_all_folders
import makadimi.composeapp.generated.resources.playlist_smart_title
import makadimi.composeapp.generated.resources.collection_recent_downloads
import makadimi.composeapp.generated.resources.playlist_offline_favorites
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.kaspercito.makadimi.ui.component.MusicTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.kaspercito.common.LibraryChipType
import com.kaspercito.domain.data.entities.SongEntity
import com.kaspercito.domain.data.model.taste.TasteProfile
import com.kaspercito.domain.utils.LocalResource
import com.kaspercito.logger.Logger
import com.kaspercito.makadimi.Platform
import com.kaspercito.makadimi.extension.copy
import com.kaspercito.makadimi.extension.isScrollingUp
import com.kaspercito.makadimi.extension.ultraThinBarStyle
import com.kaspercito.makadimi.getPlatform
import com.kaspercito.makadimi.ui.component.AddToPlaylistModalBottomSheet
import com.kaspercito.makadimi.ui.component.EndOfPage
import com.kaspercito.makadimi.ui.component.GridLibraryPlaylist
import com.kaspercito.makadimi.ui.component.LibraryItem
import com.kaspercito.makadimi.ui.component.LibraryItemState
import com.kaspercito.makadimi.ui.component.LibraryItemType
import com.kaspercito.makadimi.ui.component.LibraryTilingBox
import com.kaspercito.makadimi.ui.component.taste.ShareTasteSheet
import com.kaspercito.makadimi.ui.component.taste.TasteCard
import com.kaspercito.makadimi.ui.component.ListenTogetherIconButton
import com.kaspercito.makadimi.ui.component.RippleIconButton
import com.kaspercito.makadimi.ui.component.selection.SelectedSongsBottomSheet
import com.kaspercito.makadimi.ui.component.selection.SongSelectionTopAppBar
import com.kaspercito.makadimi.ui.component.selection.rememberSongSelectionState
import com.kaspercito.makadimi.ui.icon.Add
import com.kaspercito.makadimi.ui.icon.Groups
import com.kaspercito.makadimi.ui.icon.PeopleAlt
import com.kaspercito.makadimi.ui.icon.MaKaDiMiIcons
import com.kaspercito.makadimi.ui.navigation.destination.home.ListenTogetherDestination
import com.kaspercito.makadimi.ui.navigation.destination.home.SettingsDestination
import com.kaspercito.makadimi.ui.theme.typo
import com.kaspercito.makadimi.viewModel.LibraryViewModel
import com.kaspercito.makadimi.viewModel.SharedViewModel
import com.kaspercito.makadimi.viewModel.SongSelectionViewModel
import com.kaspercito.makadimi.viewModel.TasteUiState
import com.kaspercito.makadimi.viewModel.TasteViewModel
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import makadimi.composeapp.generated.resources.Res
import makadimi.composeapp.generated.resources.chart
import makadimi.composeapp.generated.resources.create
import makadimi.composeapp.generated.resources.downloaded_playlists
import makadimi.composeapp.generated.resources.favorite_playlists
import makadimi.composeapp.generated.resources.favorite_podcasts
import makadimi.composeapp.generated.resources.library
import makadimi.composeapp.generated.resources.mix_for_you
import makadimi.composeapp.generated.resources.no_YouTube_playlists
import makadimi.composeapp.generated.resources.no_charts_found
import makadimi.composeapp.generated.resources.no_favorite_playlists
import makadimi.composeapp.generated.resources.no_favorite_podcasts
import makadimi.composeapp.generated.resources.no_playlists_added
import makadimi.composeapp.generated.resources.no_playlists_downloaded
import makadimi.composeapp.generated.resources.playlist_name
import makadimi.composeapp.generated.resources.playlist_name_cannot_be_empty
import makadimi.composeapp.generated.resources.makadimi_charts
import makadimi.composeapp.generated.resources.spotify_playlists
import makadimi.composeapp.generated.resources.wrapped
import makadimi.composeapp.generated.resources.your_library
import makadimi.composeapp.generated.resources.your_playlists
import makadimi.composeapp.generated.resources.your_youtube_playlists

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    innerPadding: PaddingValues,
    viewModel: LibraryViewModel = koinViewModel(),
    sharedViewModel: SharedViewModel = koinInject(),
    navController: NavController,
    onScrolling: (onTop: Boolean) -> Unit = {},
) {
    val density = LocalDensity.current

    val loggedIn by viewModel.youtubeLoggedIn.collectAsStateWithLifecycle(initialValue = false)
    val spotifyLoggedIn by viewModel.spotifyLoggedIn.collectAsStateWithLifecycle(initialValue = false)
    // Wrapped and its recaps are built entirely from playback_event, so the chip follows the same
    // setting the Analytics tab does.
    val localTrackingEnabled by viewModel.localTrackingEnabled.collectAsStateWithLifecycle(initialValue = false)
    val monthlyRecaps by viewModel.monthlyRecaps.collectAsStateWithLifecycle()
    val nowPlaying by viewModel.nowPlayingVideoId.collectAsStateWithLifecycle()
    val youTubePlaylist by viewModel.youTubePlaylist.collectAsStateWithLifecycle()
    val listCanvasSong by viewModel.listCanvasSong.collectAsStateWithLifecycle()
    val playlistFolders by viewModel.playlistFolders.collectAsStateWithLifecycle(initialValue = emptyMap())
    var selectedFolder by rememberSaveable { mutableStateOf<String?>(null) }
    val yourLocalPlaylist by viewModel.yourLocalPlaylist.collectAsStateWithLifecycle()
    val favoritePlaylist by viewModel.favoritePlaylist.collectAsStateWithLifecycle()
    val downloadedPlaylist by viewModel.downloadedPlaylist.collectAsStateWithLifecycle()
    val favoritePodcasts by viewModel.favoritePodcasts.collectAsStateWithLifecycle()
    val chartPlaylists by viewModel.chartPlaylists.collectAsStateWithLifecycle()
    val recentlyAdded by viewModel.recentlyAdded.collectAsStateWithLifecycle()
    val libraryOverview by viewModel.libraryOverview.collectAsStateWithLifecycle()

    val selectionState = rememberSongSelectionState()
    val selectionViewModel: SongSelectionViewModel = koinViewModel()
    val tasteViewModel: TasteViewModel = koinViewModel()
    // Held here rather than inside the list item, so the sheet does not close if its card scrolls
    // out of composition behind it.
    var sharingTaste by remember { mutableStateOf<TasteProfile?>(null) }
    var showSelectionSheet by rememberSaveable { mutableStateOf(false) }
    var showSelectionAddToPlaylist by rememberSaveable { mutableStateOf(false) }
    val accountThumbnail by viewModel.accountThumbnail.collectAsStateWithLifecycle()
    val hazeState =
        rememberHazeState()

    var topAppBarHeight by remember {
        mutableStateOf(0.dp)
    }
    var showAddSheet by remember { mutableStateOf(false) }

    LaunchedEffect(nowPlaying) {
        Logger.w("LibraryScreen", "Check nowPlaying: $nowPlaying")
        viewModel.getRecentlyAdded()
    }

    var sectionsOpen by remember { mutableStateOf(false) }
    val currentFilter by viewModel.currentScreen.collectAsStateWithLifecycle()
    // A chip asked for by a deep link (makadimi://library?tab=…), applied once and cleared.
    val libraryTabRequest by sharedViewModel.libraryTabRequest.collectAsStateWithLifecycle()
    LaunchedEffect(libraryTabRequest) {
        libraryTabRequest?.let {
            viewModel.setCurrentScreen(it)
            sharedViewModel.requestLibraryTab(null)
        }
    }

    LaunchedEffect(currentFilter) {
        when (currentFilter) {
            LibraryChipType.YOUTUBE_MUSIC_PLAYLIST -> {
                if (youTubePlaylist.data.isNullOrEmpty()) {
                    viewModel.getYouTubePlaylist()
                }
            }

            // SpotifyPlaylistsTab loads its own data when it enters composition.
            LibraryChipType.SPOTIFY_PLAYLIST -> Unit

            // Mix for you has its own nav tab now. The filter is persisted, so a build upgraded
            // while it was selected would land here with no chip to match — send it back to the
            // default. The enum value itself stays so older persisted values still parse.
            LibraryChipType.YOUTUBE_MIX_FOR_YOU -> {
                viewModel.setCurrentScreen(LibraryChipType.YOUR_LIBRARY)
            }

            LibraryChipType.YOUR_LIBRARY -> {
                viewModel.getCanvasSong()
                viewModel.getRecentlyAdded()
            }

            LibraryChipType.LOCAL_PLAYLIST -> {
                viewModel.getLocalPlaylist()
            }

            LibraryChipType.FAVORITE_PLAYLIST -> {
                viewModel.getPlaylistFavorite()
            }

            LibraryChipType.DOWNLOADED_PLAYLIST -> {
                viewModel.getDownloadedPlaylist()
            }

            LibraryChipType.FAVORITE_PODCAST -> {
                viewModel.getFavoritePodcasts()
            }

            LibraryChipType.CHART -> {
                if (chartPlaylists.data.isNullOrEmpty()) {
                    viewModel.getChartPlaylists()
                }
            }

            LibraryChipType.WRAPPED -> {
                viewModel.getMonthlyRecaps()
            }
        }
    }

    Crossfade(
        modifier = Modifier.hazeSource(hazeState),
        targetState = currentFilter,
    ) { filter ->
        when (filter) {
            LibraryChipType.YOUR_LIBRARY -> {
                val state = rememberLazyListState()
                val isScrollingUp by state.isScrollingUp()
                LaunchedEffect(state) {
                    snapshotFlow { state.firstVisibleItemIndex }
                        .collect {
                            if (it <= 1) {
                                onScrolling.invoke(true)
                            } else {
                                onScrolling.invoke(isScrollingUp)
                            }
                        }
                }
                // Desktop windows run wide; this tab keeps to the floating capsule player's width
                // so its cards line up with the capsule instead of stretching edge to edge. Done
                // as content padding rather than by narrowing the list, so the side gutters stay
                // part of it and the wheel still scrolls there.
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val layoutDirection = LocalLayoutDirection.current
                    val innerStart = innerPadding.calculateStartPadding(layoutDirection)
                    val innerEnd = innerPadding.calculateEndPadding(layoutDirection)
                    val sideInset =
                        if (getPlatform() == Platform.Desktop) {
                            ((maxWidth - innerStart - innerEnd - YOUR_LIBRARY_MAX_WIDTH) / 2).coerceAtLeast(0.dp)
                        } else {
                            0.dp
                        }
                    LazyColumn(
                        contentPadding =
                            innerPadding.copy(
                                start = innerStart + sideInset,
                                top = topAppBarHeight,
                                end = innerEnd + sideInset,
                            ),
                        state = state,
                    ) {
                        item {
                            LibraryTilingBox(navController, libraryOverview)
                        }

                        // The reading is drawn from playback_event, so the card follows the same
                        // setting the Wrapped chip and the Analytics tab do.
                        if (localTrackingEnabled) {
                            item(key = "taste") {
                                val tasteState by tasteViewModel.uiState.collectAsStateWithLifecycle()
                                if (tasteState != TasteUiState.Hidden) {
                                    TasteCard(
                                        state = tasteState,
                                        onGenerate = tasteViewModel::generate,
                                        onOpenSettings = { navController.navigate(SettingsDestination) },
                                        onShare = { sharingTaste = it },
                                        modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
                                    )
                                }
                            }
                        }

                        if (!listCanvasSong.data.isNullOrEmpty()) {
                            item {
                                LibraryItem(
                                    state =
                                        LibraryItemState(
                                            type = LibraryItemType.CanvasSong,
                                            data = listCanvasSong.data ?: emptyList(),
                                            isLoading = listCanvasSong is LocalResource.Loading,
                                        ),
                                    navController = navController,
                                )
                            }
                        }

                        item {
                            LibraryItem(
                                state =
                                    LibraryItemState(
                                        type =
                                            LibraryItemType.RecentlyAdded(
                                                playingVideoId = nowPlaying,
                                            ),
                                        data = recentlyAdded.data ?: emptyList(),
                                        isLoading = recentlyAdded is LocalResource.Loading,
                                    ),
                                navController = navController,
                                selectionState = selectionState,
                            )
                        }
                        item {
                            EndOfPage()
                        }
                    }
                }
            }

            LibraryChipType.YOUTUBE_MUSIC_PLAYLIST -> {
                GridLibraryPlaylist(
                    navController,
                    innerPadding.copy(top = topAppBarHeight),
                    youTubePlaylist,
                    emptyText = Res.string.no_YouTube_playlists,
                    onScrolling = onScrolling,
                ) {
                    viewModel.getYouTubePlaylist()
                }
            }

            LibraryChipType.SPOTIFY_PLAYLIST -> {
                SpotifyPlaylistsTab(
                    navController = navController,
                    contentPadding = innerPadding.copy(top = topAppBarHeight),
                )
            }

            // Nothing to draw: MixForYouScreen owns this content now, and the effect above bounces
            // the filter back to YOUR_LIBRARY the moment it lands here.
            LibraryChipType.YOUTUBE_MIX_FOR_YOU -> Unit

            LibraryChipType.LOCAL_PLAYLIST -> {
                val playlists = yourLocalPlaylist.data
                val folders = remember(playlists, playlistFolders) {
                    playlists.orEmpty().mapNotNull { playlistFolders[it.id] }.distinct().sorted()
                }
                val activeFolder = selectedFolder?.takeIf { it in folders }
                val filteredPlaylists = remember(yourLocalPlaylist, playlistFolders, activeFolder) {
                    if (activeFolder == null || playlists == null) yourLocalPlaylist
                    else LocalResource.Success(playlists.filter { playlistFolders[it.id] == activeFolder })
                }
                GridLibraryPlaylist(
                    navController,
                    innerPadding.copy(top = topAppBarHeight),
                    filteredPlaylists,
                    header = {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            Text(stringResource(Res.string.playlist_smart_title), style = MaterialTheme.typography.titleMedium)
                            androidx.compose.material3.TextButton(onClick = {
                                navController.navigate(LibraryDynamicPlaylistDestination(
                                    type = LibraryDynamicPlaylistType.Downloaded.toStringParams(),
                                    recentDownloads = true,
                                ))
                            }) { Text(stringResource(Res.string.collection_recent_downloads)) }
                            androidx.compose.material3.TextButton(onClick = {
                                navController.navigate(LibraryDynamicPlaylistDestination(
                                    type = LibraryDynamicPlaylistType.Downloaded.toStringParams(),
                                    favoriteDownloads = true,
                                ))
                            }) { Text(stringResource(Res.string.playlist_offline_favorites)) }
                        }
                        if (folders.isNotEmpty()) {
                            var open by remember { mutableStateOf(false) }
                            Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                androidx.compose.material3.FilledTonalButton(onClick = { open = true }) {
                                    Text(activeFolder ?: stringResource(Res.string.playlist_all_folders))
                                }
                                androidx.compose.material3.DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text(stringResource(Res.string.playlist_all_folders)) },
                                        onClick = { selectedFolder = null; open = false },
                                    )
                                    folders.forEach { folder ->
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = { Text(folder) },
                                            onClick = { selectedFolder = folder; open = false },
                                        )
                                    }
                                }
                            }
                        }
                    },
                    onScrolling = onScrolling,
                    emptyText = Res.string.no_playlists_added,
                    createNewPlaylist = {
                        showAddSheet = true
                    },
                ) {
                    viewModel.getLocalPlaylist()
                }
            }

            LibraryChipType.FAVORITE_PLAYLIST -> {
                GridLibraryPlaylist(
                    navController,
                    innerPadding.copy(top = topAppBarHeight),
                    favoritePlaylist,
                    emptyText = Res.string.no_favorite_playlists,
                    onScrolling = onScrolling,
                ) {
                    viewModel.getPlaylistFavorite()
                }
            }

            LibraryChipType.DOWNLOADED_PLAYLIST -> {
                GridLibraryPlaylist(
                    navController,
                    innerPadding.copy(top = topAppBarHeight),
                    downloadedPlaylist,
                    emptyText = Res.string.no_playlists_downloaded,
                    onScrolling = onScrolling,
                ) {
                    viewModel.getDownloadedPlaylist()
                }
            }

            LibraryChipType.FAVORITE_PODCAST -> {
                GridLibraryPlaylist(
                    navController,
                    innerPadding.copy(top = topAppBarHeight),
                    favoritePodcasts,
                    emptyText = Res.string.no_favorite_podcasts,
                    onScrolling = onScrolling,
                ) {
                    viewModel.getFavoritePodcasts()
                }
            }

            LibraryChipType.CHART -> {
                GridLibraryPlaylist(
                    navController,
                    innerPadding.copy(top = topAppBarHeight),
                    chartPlaylists,
                    emptyText = Res.string.no_charts_found,
                    onScrolling = onScrolling,
                ) {
                    viewModel.getChartPlaylists()
                }
            }

            LibraryChipType.WRAPPED -> {
                LibraryWrappedTab(
                    navController = navController,
                    contentPadding = innerPadding.copy(top = topAppBarHeight),
                    recaps = monthlyRecaps,
                    onScrolling = onScrolling,
                ) {
                    viewModel.getMonthlyRecaps()
                }
            }
        }
    }
    sharingTaste?.let { profile ->
        ShareTasteSheet(profile = profile, onDismiss = { sharingTaste = null })
    }
    val coroutineScope = rememberCoroutineScope()
    if (showAddSheet) {
        var newTitle by remember { mutableStateOf("") }
        val showAddSheetState =
            rememberModalBottomSheetState(
                skipPartiallyExpanded = true,
            )
        val hideEditTitleBottomSheet: () -> Unit =
            {
                coroutineScope.launch {
                    showAddSheetState.hide()
                    showAddSheet = false
                }
            }
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = showAddSheetState,
            containerColor = Color.Transparent,
            contentColor = Color.Transparent,
            dragHandle = null,
            scrimColor = Color.Black.copy(alpha = .5f),
        ) {
            Card(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                colors = CardDefaults.cardColors().copy(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Card(
                        modifier =
                            Modifier
                                .width(60.dp)
                                .height(4.dp),
                        colors =
                            CardDefaults.cardColors().copy(
                                containerColor = MaterialTheme.colorScheme.outline,
                            ),
                        shape = RoundedCornerShape(50),
                    ) {}
                    Spacer(modifier = Modifier.height(5.dp))
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { s -> newTitle = s },
                        label = {
                            Text(text = stringResource(Res.string.playlist_name))
                        },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    TextButton(
                        onClick = {
                            if (newTitle.isBlank()) {
                                viewModel.makeToast(runBlocking { getString(Res.string.playlist_name_cannot_be_empty) })
                            } else {
                                viewModel.createPlaylist(newTitle)
                                hideEditTitleBottomSheet()
                            }
                        },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .align(Alignment.CenterHorizontally),
                    ) {
                        Text(text = stringResource(Res.string.create))
                    }
                }
            }
        }
    }
    Column(
        Modifier
            .background(Color.Transparent)
            .hazeBlur(HazeInput.Sources(hazeState), ultraThinBarStyle()).onGloballyPositioned { coordinates ->
                topAppBarHeight = with(density) { coordinates.size.height.toDp() }
            },
    ) {
        MusicTopAppBar(
            title = {
                Text(
                    text = stringResource(Res.string.library),
                    style = typo().headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            },
            colors =
                TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
            navigationIcon = {
                AnimatedVisibility(
                    !accountThumbnail.isNullOrEmpty(),
                    modifier = Modifier.padding(horizontal = 12.dp),
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    AsyncImage(
                        model =
                            ImageRequest
                                .Builder(LocalPlatformContext.current)
                                .data(accountThumbnail)
                                .crossfade(550)
                                .build(),
                        placeholder = rememberVectorPainter(MaKaDiMiIcons.PeopleAlt),
                        error = rememberVectorPainter(MaKaDiMiIcons.PeopleAlt),
                        contentDescription = null,
                        modifier =
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape),
                    )
                }
            },
            // The Library bar had no actions slot at all — added for the Listen Together entry,
            // which the design canvas puts on Home AND Library.
            actions = {
            com.kaspercito.makadimi.ui.component.CatalogButton()
                ListenTogetherIconButton { navController.navigate(ListenTogetherDestination) }
                // Crear playlist desde cualquier pestaña de la biblioteca, como el "+" de Spotify.
                RippleIconButton(
                    imageVector = MaKaDiMiIcons.Add,
                    tint = MaterialTheme.colorScheme.primary,
                ) {
                    showAddSheet = true
                }
            },
        )
        AnimatedVisibility(visible = selectionState.isActive) {
            SongSelectionTopAppBar(
                state = selectionState,
                // Stacked BELOW the Library TopAppBar in the same Column, which already consumed
                // the status-bar inset — leaving the default here reserved it twice and opened a
                // status-bar-sized band of dead blur between the two bars. Same fix as Search;
                // the overlay-style call sites (Album, Artist, Recently…) keep the default because
                // they COVER their normal bar instead of standing under it.
                windowInsets = WindowInsets(0),
                onSelectAll = {
                    selectionState.toggleSelectAll(
                        (recentlyAdded.data ?: emptyList())
                            .filterIsInstance<SongEntity>()
                            .map { it.videoId },
                    )
                },
                onOpenActions = { showSelectionSheet = true },
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
            )
        }
        val sections = LibraryChipType.entries.filter { type ->
            when (type) {
                LibraryChipType.YOUTUBE_MIX_FOR_YOU -> false
                LibraryChipType.YOUTUBE_MUSIC_PLAYLIST -> loggedIn
                LibraryChipType.SPOTIFY_PLAYLIST -> spotifyLoggedIn
                LibraryChipType.WRAPPED -> localTrackingEnabled
                else -> true
            }
        }
        Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            androidx.compose.material3.FilledTonalButton(modifier = Modifier.fillMaxWidth(), onClick = { sectionsOpen = true }) {
                androidx.compose.material3.Icon(MaKaDiMiIcons.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(sectionLabel(currentFilter), modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
                androidx.compose.material3.Icon(MaKaDiMiIcons.KeyboardArrowDown, contentDescription = null)
            }
            androidx.compose.material3.DropdownMenu(expanded = sectionsOpen, onDismissRequest = { sectionsOpen = false }) {
                sections.forEach { type ->
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(sectionLabel(type)) },
                        trailingIcon = {
                            if (type == currentFilter) androidx.compose.material3.Icon(MaKaDiMiIcons.Check, contentDescription = null)
                        },
                        onClick = {
                            sectionsOpen = false
                            viewModel.setCurrentScreen(type)
                        },
                    )
                }
            }
        }
        if (showSelectionSheet) {
            val selectedIds = selectionState.selected.toList()
            SelectedSongsBottomSheet(
                count = selectedIds.size,
                onDismiss = { showSelectionSheet = false },
                onPlayNext = {
                    selectionViewModel.playNext(selectedIds)
                    selectionState.exit()
                },
                onAddToQueue = {
                    selectionViewModel.addToQueue(selectedIds)
                    selectionState.exit()
                },
                onAddToPlaylist = { showSelectionAddToPlaylist = true },
                onDownload = {
                    selectionViewModel.download(selectedIds)
                    selectionState.exit()
                },
                onAddToFavorite = {
                    selectionViewModel.addToFavorite(selectedIds)
                    selectionState.exit()
                },
            )
        }
        if (showSelectionAddToPlaylist) {
            val selectedIds = selectionState.selected.toList()
            val localPlaylists by selectionViewModel.listLocalPlaylist.collectAsStateWithLifecycle()
            AddToPlaylistModalBottomSheet(
                isBottomSheetVisible = true,
                listLocalPlaylist = localPlaylists,
                listYouTubePlaylist = emptyList(),
                onDismiss = { showSelectionAddToPlaylist = false },
                onClick = { playlist ->
                    selectionViewModel.addToPlaylist(playlist.id, selectedIds)
                    selectionState.exit()
                },
                onYTPlaylistClick = {},
            )
        }
    }
}

/**
 * How wide the Your Library tab may get on Desktop: the floating capsule player's own width plus
 * the 10dp gutter every row of this list already carries, so the cards' edges land on the
 * capsule's. The capsule has no width constant of its own — `MiniPlayer`'s Desktop row sums to
 * 16 + 200 (controls) + 29 (divider) + 300 (track) + 29 (divider) + 232 (heart cell 40 + four
 * 48dp icon buttons) + 16 = 822dp — so this must follow if that row changes.
 */
private val YOUR_LIBRARY_MAX_WIDTH = 842.dp

@Composable
private fun sectionLabel(type: LibraryChipType): String =
    when (type) {
        LibraryChipType.YOUR_LIBRARY -> stringResource(Res.string.your_library)
        LibraryChipType.YOUTUBE_MUSIC_PLAYLIST -> stringResource(Res.string.your_youtube_playlists)
        LibraryChipType.SPOTIFY_PLAYLIST -> stringResource(Res.string.spotify_playlists)
        LibraryChipType.YOUTUBE_MIX_FOR_YOU -> stringResource(Res.string.mix_for_you)
        LibraryChipType.LOCAL_PLAYLIST -> stringResource(Res.string.your_playlists)
        LibraryChipType.FAVORITE_PLAYLIST -> stringResource(Res.string.favorite_playlists)
        LibraryChipType.DOWNLOADED_PLAYLIST -> stringResource(Res.string.downloaded_playlists)
        LibraryChipType.FAVORITE_PODCAST -> stringResource(Res.string.favorite_podcasts)
        LibraryChipType.CHART -> stringResource(Res.string.makadimi_charts)
        LibraryChipType.WRAPPED -> stringResource(Res.string.wrapped)
    }
