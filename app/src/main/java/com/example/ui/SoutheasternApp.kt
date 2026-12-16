package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOut
import com.example.data.MusicRepository
import com.example.data.ShortVideo
import com.example.data.Track
import com.example.data.UiState
import com.example.ui.components.AccountSectionTab
import com.example.ui.components.ArtistAccountScreen
import com.example.ui.components.CommentsSheet
import com.example.ui.components.DownloadPaymentDialog
import com.example.ui.components.EmptyStudioCard
import com.example.ui.components.GenreBrowseCard
import com.example.ui.components.LibrarySummaryBanner
import com.example.ui.components.NowPlayingSheet
import com.example.ui.components.PlayerBar
import com.example.ui.components.ShareSongSheet
import com.example.ui.components.ShortCameraRecorderScreen
import com.example.ui.components.ShortCommentsSheet
import com.example.ui.components.ShortsScreen
import com.example.ui.components.SongLinkHelper
import com.example.ui.components.SpotlightHeroCard
import com.example.ui.components.StudioTopBar
import com.example.ui.components.Top10PlayedSheet
import com.example.ui.components.TrackCard
import com.example.ui.components.TrackDownloadSheet
import com.example.ui.components.TrendingChartsRow
import com.example.ui.components.UploadPasswordDialog
import com.example.ui.components.UploadShortVideoDialog
import com.example.ui.components.UploadTrackDialog
import com.example.ui.components.WhatsAppContactCard
import com.example.ui.components.WhatsAppContactHelper
import com.example.audio.AudioFileHelper
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.VibrantGold
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun AppContent(
    incomingDeepLinkUri: Uri? = null,
    onConsumeDeepLinkUri: () -> Unit = {}
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var skipAutoSignIn by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            skipAutoSignIn = skipAutoSignIn,
            onAuthSuccess = {
                skipAutoSignIn = false
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        key(user.uid) {
            SoutheasternHomeScreen(
                user = user,
                incomingDeepLinkUri = incomingDeepLinkUri,
                onConsumeDeepLinkUri = onConsumeDeepLinkUri,
                onSignedOut = { skipAutoSignIn = true }
            )
        }
    }
}

@Composable
private fun SoutheasternHomeScreen(
    user: FirebaseUser,
    incomingDeepLinkUri: Uri?,
    onConsumeDeepLinkUri: () -> Unit,
    onSignedOut: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repo = MusicRepository(db)
                val isInitialAdmin = repo.isBootstrappedAdmin(user)
                val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Listener"
                MainViewModel(
                    appContext = app.applicationContext,
                    repository = repo,
                    currentUserId = user.uid,
                    initialIsAdmin = isInitialAdmin,
                    userDisplayName = displayName
                )
            }
        }
    )

    val tracksState by viewModel.tracksState.collectAsStateWithLifecycle()
    val discoverTracksState by viewModel.discoverTracks.collectAsStateWithLifecycle()
    val trendingTracks by viewModel.trendingTracks.collectAsStateWithLifecycle()
    val searchTracksState by viewModel.searchTracks.collectAsStateWithLifecycle()
    val upNextTracks by viewModel.upNextTracks.collectAsStateWithLifecycle()
    val playlistIds by viewModel.playlistIds.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedIds.collectAsStateWithLifecycle()
    val isFollowing by viewModel.isFollowing.collectAsStateWithLifecycle()
    val followerCount by viewModel.followerCount.collectAsStateWithLifecycle()
    val isFollowUpdating by viewModel.isFollowUpdating.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val libraryTab by viewModel.libraryTab.collectAsStateWithLifecycle()
    val selectedGenre by viewModel.selectedGenre.collectAsStateWithLifecycle()
    val trackSort by viewModel.trackSort.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isNowPlayingOpen by viewModel.isNowPlayingOpen.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val hasUploadAccess by viewModel.hasUploadAccess.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val uploadState by viewModel.uploadState.collectAsStateWithLifecycle()
    val uploadPasswordState by viewModel.uploadPasswordState.collectAsStateWithLifecycle()
    val targetArtistForUpload by viewModel.targetArtistForUpload.collectAsStateWithLifecycle()
    val selectedTrackForComments by viewModel.selectedTrackForComments.collectAsStateWithLifecycle()
    val selectedTrackForView by viewModel.selectedTrackForView.collectAsStateWithLifecycle()
    val selectedTrackForShare by viewModel.selectedTrackForShare.collectAsStateWithLifecycle()
    val pendingDeepLinkTrackId by viewModel.pendingDeepLinkTrackId.collectAsStateWithLifecycle()
    val pendingDownloadTrack by viewModel.pendingDownloadTrack.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val downloadingIds by viewModel.downloadingTrackIds.collectAsStateWithLifecycle()
    val downloadedIds by viewModel.downloadedTrackIds.collectAsStateWithLifecycle()
    val downloadSavedPaths by viewModel.downloadSavedPaths.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val snackbarShowViewDownloads by viewModel.snackbarShowViewDownloads.collectAsStateWithLifecycle()
    val artistProfile by viewModel.artistProfile.collectAsStateWithLifecycle()
    val artistDirectory by viewModel.artistDirectory.collectAsStateWithLifecycle()
    val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()
    val isSavingProfile by viewModel.isSavingProfile.collectAsStateWithLifecycle()
    val isSavingSettings by viewModel.isSavingSettings.collectAsStateWithLifecycle()
    val offlineCacheBytes by viewModel.offlineCacheBytes.collectAsStateWithLifecycle()
    val shortVideosState by viewModel.shortVideosState.collectAsStateWithLifecycle()
    val shortLikedIds by viewModel.shortLikedIds.collectAsStateWithLifecycle()
    val downloadingShortIds by viewModel.downloadingShortIds.collectAsStateWithLifecycle()
    val downloadedShortIds by viewModel.downloadedShortIds.collectAsStateWithLifecycle()
    val selectedShortForComments by viewModel.selectedShortForComments.collectAsStateWithLifecycle()
    val shortCommentsState by viewModel.shortCommentsState.collectAsStateWithLifecycle()
    val shortUploadState by viewModel.shortUploadState.collectAsStateWithLifecycle()
    val targetArtistForShortUpload by viewModel.targetArtistForShortUpload.collectAsStateWithLifecycle()
    val prefilledSoundForShortUpload by viewModel.prefilledSoundForShortUpload.collectAsStateWithLifecycle()
    val activeSoundContext by viewModel.activeSoundContext.collectAsStateWithLifecycle()
    val isCameraRecorderOpen by viewModel.isCameraRecorderOpen.collectAsStateWithLifecycle()
    val recordedCameraVideoUri by viewModel.recordedCameraVideoUri.collectAsStateWithLifecycle()
    val pendingDeepLinkShortId by viewModel.pendingDeepLinkShortId.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var trackToDelete by remember { mutableStateOf<Track?>(null) }
    var shortToDelete by remember { mutableStateOf<ShortVideo?>(null) }
    var showTop10Sheet by remember { mutableStateOf(false) }
    var accountSectionInitial by remember { mutableStateOf(AccountSectionTab.ARTIST_PROFILE) }

    LaunchedEffect(incomingDeepLinkUri) {
        val trackId = SongLinkHelper.extractTrackIdFromUri(incomingDeepLinkUri)
        val shortId = SongLinkHelper.extractShortIdFromUri(incomingDeepLinkUri)
        if (trackId != null) {
            viewModel.queueDeepLinkTrackId(trackId)
            onConsumeDeepLinkUri()
        } else if (shortId != null) {
            viewModel.queueDeepLinkShortId(shortId)
            onConsumeDeepLinkUri()
        }
    }

    LaunchedEffect(tracksState, pendingDeepLinkTrackId) {
        val tracks = (tracksState as? UiState.Success)?.data ?: return@LaunchedEffect
        viewModel.consumeDeepLinkIfReady(context, tracks)
    }

    LaunchedEffect(tracksState) {
        viewModel.refreshOfflineCache(context)
    }

    LaunchedEffect(shortVideosState) {
        viewModel.refreshShortDownloadsCache(context)
    }

    LaunchedEffect(snackbarMessage, snackbarShowViewDownloads) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        val actionLabel = if (snackbarShowViewDownloads) "View" else null
        val result = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = actionLabel,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && snackbarShowViewDownloads) {
            viewModel.openDownloadsLibrary()
        }
        viewModel.clearSnackbar()
    }

    if (activeTab != AppTab.DISCOVER && !isNowPlayingOpen) {
        BackHandler {
            viewModel.setActiveTab(AppTab.DISCOVER)
        }
    }

    val allTracks = (tracksState as? UiState.Success)?.data ?: emptyList()

    val shareTrack: (Track) -> Unit = { track ->
        viewModel.openShareTrack(track)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = StudioObsidian,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (activeTab != AppTab.SHORTS) {
                        PlayerBar(
                            playerState = playerState,
                            hasTracks = allTracks.isNotEmpty(),
                            isLiked = playerState.currentTrack?.let { likedIds.contains(it.id) } == true,
                            onOpenNowPlaying = { viewModel.openNowPlaying() },
                            onToggleLike = {
                                playerState.currentTrack?.let { viewModel.toggleLike(it) }
                            },
                            onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                            onNext = { viewModel.playNext(context) }
                        )
                    }

                    NavigationBar(
                        containerColor = StudioSurface,
                        tonalElevation = 0.dp
                    ) {
                        NavigationBarItem(
                            selected = activeTab == AppTab.DISCOVER,
                            onClick = { viewModel.setActiveTab(AppTab.DISCOVER) },
                            icon = { Icon(Icons.Rounded.Explore, contentDescription = null) },
                            label = { Text("Discover", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = VibrantGold,
                                selectedTextColor = VibrantGold,
                                indicatorColor = ForestGreen.copy(alpha = 0.65f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_discover_tab")
                        )
                        NavigationBarItem(
                            selected = activeTab == AppTab.SHORTS,
                            onClick = { viewModel.setActiveTab(AppTab.SHORTS) },
                            icon = { Icon(Icons.Rounded.SlowMotionVideo, contentDescription = null) },
                            label = { Text("Shorts", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = VibrantGold,
                                selectedTextColor = VibrantGold,
                                indicatorColor = ForestGreen.copy(alpha = 0.65f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_shorts_tab")
                        )
                        NavigationBarItem(
                            selected = activeTab == AppTab.SEARCH,
                            onClick = { viewModel.setActiveTab(AppTab.SEARCH) },
                            icon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            label = { Text("Search", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = VibrantGold,
                                selectedTextColor = VibrantGold,
                                indicatorColor = ForestGreen.copy(alpha = 0.65f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_search_tab")
                        )
                        NavigationBarItem(
                            selected = activeTab == AppTab.LIBRARY,
                            onClick = { viewModel.setActiveTab(AppTab.LIBRARY) },
                            icon = { Icon(Icons.Rounded.LibraryMusic, contentDescription = null) },
                            label = { Text("Library", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = VibrantGold,
                                selectedTextColor = VibrantGold,
                                indicatorColor = ForestGreen.copy(alpha = 0.65f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_library_tab")
                        )
                        NavigationBarItem(
                            selected = activeTab == AppTab.ACCOUNT,
                            onClick = {
                                accountSectionInitial = AccountSectionTab.ARTIST_PROFILE
                                viewModel.setActiveTab(AppTab.ACCOUNT)
                            },
                            icon = { Icon(Icons.Rounded.AccountCircle, contentDescription = null) },
                            label = { Text("Account", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = VibrantGold,
                                selectedTextColor = VibrantGold,
                                indicatorColor = ForestGreen.copy(alpha = 0.65f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_account_tab")
                        )
                    }
                }
            }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                val columns = if (maxWidth >= 640.dp) 2 else 1

                when (activeTab) {
                    AppTab.DISCOVER -> DiscoverContent(
                        columns = columns,
                        userEmail = user.email ?: user.displayName ?: "Signed in",
                        currentUserId = user.uid,
                        followerCount = followerCount,
                        isFollowing = isFollowing,
                        isFollowUpdating = isFollowUpdating,
                        isAdmin = isAdmin,
                        trendingTracks = trendingTracks,
                        discoverTracksState = discoverTracksState,
                        selectedGenre = selectedGenre,
                        trackSort = trackSort,
                        playerCurrentId = playerState.currentTrack?.id,
                        isPlaying = playerState.isPlaying,
                        isBuffering = playerState.isBuffering,
                        likedIds = likedIds,
                        playlistIds = playlistIds,
                        downloadingIds = downloadingIds,
                        downloadedIds = downloadedIds,
                        onFollowClick = { viewModel.toggleFollow() },
                        onUploadClick = { viewModel.openUploadFlow() },
                        onViewDownloadsClick = { viewModel.openDownloadsLibrary() },
                        onSignOutClick = {
                            onSignedOut()
                            viewModel.playerController.stop()
                            signOut(credentialManager = credentialManager, scope = scope)
                        },
                        onSelectGenre = { viewModel.setSelectedGenre(it) },
                        onSelectSort = { viewModel.setTrackSort(it) },
                        onPlayTrack = { track -> viewModel.playOrToggleTrack(context, track) },
                        onToggleLike = { track -> viewModel.toggleLike(track) },
                        onTogglePlaylist = { track -> viewModel.togglePlaylist(track) },
                        onAddToQueue = { track -> viewModel.addToQueue(track) },
                        onDownloadTrack = { track -> viewModel.requestDownloadTrack(context, track) },
                        onCommentsClick = { track -> viewModel.openComments(track) },
                        onDeleteClick = { track -> trackToDelete = track },
                        onViewTrack = { track -> viewModel.openTrackView(track) },
                        onShareTrack = shareTrack,
                        onSeeAllTop10Click = { showTop10Sheet = true },
                        onOpenAccountClick = {
                            accountSectionInitial = AccountSectionTab.ARTIST_PROFILE
                            viewModel.openAccountTab()
                        },
                        onOpenSettingsClick = {
                            accountSectionInitial = AccountSectionTab.SETTINGS
                            viewModel.openAccountTab()
                        },
                        onContactWhatsAppClick = {
                            WhatsAppContactHelper.openWhatsApp(
                                context = context,
                                onFallback = { msg -> viewModel.showMessage(msg) }
                            )
                        },
                        onWhatsAppNotify = { msg -> viewModel.showMessage(msg) }
                    )

                    AppTab.SHORTS -> ShortsScreen(
                        shortVideosState = shortVideosState,
                        allTracks = allTracks,
                        artistDirectory = artistDirectory,
                        likedIds = shortLikedIds,
                        downloadingShortIds = downloadingShortIds,
                        downloadedShortIds = downloadedShortIds,
                        currentUserId = user.uid,
                        isAdmin = isAdmin,
                        pendingDeepLinkShortId = pendingDeepLinkShortId,
                        onConsumePendingDeepLink = { viewModel.clearPendingDeepLinkShortId() },
                        resolveVideoSource = { shortVideo ->
                            viewModel.resolvePlayableVideoSource(context, shortVideo)
                        },
                        onToggleLike = { shortVideo -> viewModel.toggleShortLike(shortVideo) },
                        onOpenComments = { shortVideo -> viewModel.openShortComments(shortVideo) },
                        onDownloadShort = { shortVideo ->
                            viewModel.downloadShortVideo(context, shortVideo)
                        },
                        onShareShort = { shortVideo ->
                            SongLinkHelper.launchSystemShortShare(context, shortVideo)
                        },
                        onRecordView = { shortVideo -> viewModel.recordShortView(shortVideo) },
                        onUploadShortClick = { viewModel.openShortUploadFlow() },
                        onOpenCameraClick = { viewModel.openCameraWithSound() },
                        onUseSoundCamera = { soundCtx ->
                            viewModel.openCameraWithSound(soundContext = soundCtx)
                        },
                        onUseSoundUpload = { soundCtx ->
                            viewModel.openShortUploadFlow(soundContext = soundCtx)
                        },
                        onPlayMatchingTrack = { track ->
                            viewModel.setActiveTab(AppTab.DISCOVER)
                            viewModel.playOrToggleTrack(context, track)
                            viewModel.openTrackView(track)
                        },
                        onDeleteShortClick = { shortVideo -> shortToDelete = shortVideo },
                        onWhatsAppNotify = { msg -> viewModel.showMessage(msg) }
                    )

                    AppTab.SEARCH -> SearchContent(
                        columns = columns,
                        currentUserId = user.uid,
                        searchQuery = searchQuery,
                        selectedGenre = selectedGenre,
                        allTracks = allTracks,
                        searchTracksState = searchTracksState,
                        playerCurrentId = playerState.currentTrack?.id,
                        isPlaying = playerState.isPlaying,
                        isBuffering = playerState.isBuffering,
                        likedIds = likedIds,
                        playlistIds = playlistIds,
                        downloadingIds = downloadingIds,
                        downloadedIds = downloadedIds,
                        isAdmin = isAdmin,
                        onSearchQueryChange = { viewModel.setSearchQuery(it) },
                        onSelectGenre = { viewModel.setSelectedGenre(it) },
                        onPlayTrack = { track -> viewModel.playOrToggleTrack(context, track) },
                        onToggleLike = { track -> viewModel.toggleLike(track) },
                        onTogglePlaylist = { track -> viewModel.togglePlaylist(track) },
                        onAddToQueue = { track -> viewModel.addToQueue(track) },
                        onDownloadTrack = { track -> viewModel.requestDownloadTrack(context, track) },
                        onCommentsClick = { track -> viewModel.openComments(track) },
                        onDeleteClick = { track -> trackToDelete = track },
                        onViewTrack = { track -> viewModel.openTrackView(track) },
                        onShareTrack = shareTrack
                    )

                    AppTab.LIBRARY -> LibraryContent(
                        columns = columns,
                        currentUserId = user.uid,
                        libraryTab = libraryTab,
                        allTracks = allTracks,
                        playlistIds = playlistIds,
                        likedIds = likedIds,
                        downloadedIds = downloadedIds,
                        downloadingIds = downloadingIds,
                        playerCurrentId = playerState.currentTrack?.id,
                        isPlaying = playerState.isPlaying,
                        isBuffering = playerState.isBuffering,
                        isAdmin = isAdmin,
                        onSelectLibraryTab = { viewModel.setLibraryTab(it) },
                        onBrowseDiscover = { viewModel.setActiveTab(AppTab.DISCOVER) },
                        onPlayTrack = { track -> viewModel.playOrToggleTrack(context, track) },
                        onToggleLike = { track -> viewModel.toggleLike(track) },
                        onTogglePlaylist = { track -> viewModel.togglePlaylist(track) },
                        onAddToQueue = { track -> viewModel.addToQueue(track) },
                        onDownloadTrack = { track -> viewModel.requestDownloadTrack(context, track) },
                        onCommentsClick = { track -> viewModel.openComments(track) },
                        onDeleteClick = { track -> trackToDelete = track },
                        onViewTrack = { track -> viewModel.openTrackView(track) },
                        onShareTrack = shareTrack
                    )

                    AppTab.ACCOUNT -> ArtistAccountScreen(
                        currentUserId = user.uid,
                        userDisplayName = viewModel.userDisplayName,
                        userEmail = user.email ?: "Signed in with Google",
                        isAdmin = isAdmin,
                        artistProfile = artistProfile,
                        artistDirectory = artistDirectory,
                        userSettings = userSettings,
                        allTracks = allTracks,
                        isSavingProfile = isSavingProfile,
                        isSavingSettings = isSavingSettings,
                        downloadedCount = downloadedIds.size,
                        offlineCacheBytes = offlineCacheBytes,
                        playerCurrentId = playerState.currentTrack?.id,
                        isPlaying = playerState.isPlaying,
                        isBuffering = playerState.isBuffering,
                        likedIds = likedIds,
                        playlistIds = playlistIds,
                        downloadingIds = downloadingIds,
                        downloadedIds = downloadedIds,
                        initialSection = accountSectionInitial,
                        onSaveProfile = { artistName, accountType, primaryGenre, bio, location, socialLink, avatarUri, existingAvatarUrl, clearAvatar ->
                            viewModel.saveArtistProfile(
                                context = context,
                                artistName = artistName,
                                accountType = accountType,
                                primaryGenre = primaryGenre,
                                bio = bio,
                                location = location,
                                socialLink = socialLink,
                                avatarUri = avatarUri,
                                existingAvatarUrl = existingAvatarUrl,
                                clearAvatar = clearAvatar
                            )
                        },
                        onSaveSettings = { autoPlayNext, highQualityAudio, showTrackNotes, defaultSpeed, payoutMobileNumber ->
                            viewModel.saveUserSettings(
                                autoPlayNext = autoPlayNext,
                                highQualityAudio = highQualityAudio,
                                showTrackNotes = showTrackNotes,
                                defaultSpeed = defaultSpeed,
                                payoutMobileNumber = payoutMobileNumber
                            )
                        },
                        onUploadClick = { viewModel.openUploadFlow() },
                        onOpenOfflineLibrary = { viewModel.openDownloadsLibrary() },
                        onClearOfflineCache = { viewModel.clearAllOfflineCache(context) },
                        onSignOutClick = {
                            onSignedOut()
                            viewModel.playerController.stop()
                            signOut(credentialManager = credentialManager, scope = scope)
                        },
                        onPlayTrack = { track -> viewModel.playOrToggleTrack(context, track) },
                        onToggleLike = { track -> viewModel.toggleLike(track) },
                        onTogglePlaylist = { track -> viewModel.togglePlaylist(track) },
                        onAddToQueue = { track -> viewModel.addToQueue(track) },
                        onDownloadTrack = { track -> viewModel.requestDownloadTrack(context, track) },
                        onCommentsClick = { track -> viewModel.openComments(track) },
                        onDeleteTrack = { track -> trackToDelete = track },
                        onViewTrack = { track -> viewModel.openTrackView(track) },
                        onShareTrack = shareTrack,
                        onUploadToArtist = { artist -> viewModel.openUploadFlow(targetArtist = artist) },
                        onWhatsAppNotify = { msg -> viewModel.showMessage(msg) }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = isNowPlayingOpen && playerState.currentTrack != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            val activeTrack = playerState.currentTrack
            if (activeTrack != null) {
                NowPlayingSheet(
                    playerState = playerState,
                    isLiked = likedIds.contains(activeTrack.id),
                    inPlaylist = playlistIds.contains(activeTrack.id),
                    isDownloading = downloadingIds.contains(activeTrack.id),
                    isDownloaded = downloadedIds.contains(activeTrack.id),
                    upNextTracks = upNextTracks,
                    onDismiss = { viewModel.closeNowPlaying() },
                    onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                    onPrevious = { viewModel.playPrevious(context) },
                    onNext = { viewModel.playNext(context) },
                    onSeekTo = { pos -> viewModel.seekTo(pos) },
                    onToggleShuffle = { viewModel.toggleShuffle() },
                    onCycleRepeat = { viewModel.cycleRepeatMode() },
                    onSetSpeed = { speed -> viewModel.setPlaybackSpeed(speed) },
                    onToggleLike = { viewModel.toggleLike(activeTrack) },
                    onTogglePlaylist = { viewModel.togglePlaylist(activeTrack) },
                    onDownloadClick = { viewModel.requestDownloadTrack(context, activeTrack) },
                    onCommentsClick = { viewModel.openComments(activeTrack) },
                    onShareClick = shareTrack,
                    onPlayQueueTrack = { queued -> viewModel.playOrToggleTrack(context, queued) }
                )
            }
        }

        AnimatedVisibility(
            visible = isCameraRecorderOpen,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            ShortCameraRecorderScreen(
                soundContext = activeSoundContext,
                resolveVideoSource = { shortVideo ->
                    viewModel.resolvePlayableVideoSource(context, shortVideo)
                },
                onClose = { viewModel.closeCameraRecorder() },
                onPickVideoFallback = {
                    val currentSound = activeSoundContext
                    viewModel.closeCameraRecorder()
                    viewModel.openShortUploadFlow(soundContext = currentSound)
                },
                onVideoReady = { videoUri, soundCtx ->
                    viewModel.onCameraVideoCaptured(videoUri, soundCtx)
                }
            )
        }
    }

    if (uploadPasswordState.isVisible) {
        UploadPasswordDialog(
            state = uploadPasswordState,
            onDismiss = { viewModel.closeUploadPasswordPrompt() },
            onSubmitPassword = { passcode -> viewModel.submitUploadPassword(passcode) }
        )
    }

    if (isAdmin && uploadState.isVisible) {
        val prefillArtist = artistProfile?.artistName?.takeIf { it.isNotBlank() }
            ?: viewModel.userDisplayName.takeIf { it != "Listener" }
            ?: "God's plan"
        val prefillGenre = artistProfile?.primaryGenre?.takeIf { it.isNotBlank() }
            ?: MusicGenres.UPLOAD_OPTIONS.first()
        UploadTrackDialog(
            uploadState = uploadState,
            defaultArtistName = prefillArtist,
            defaultGenre = prefillGenre,
            isAdmin = isAdmin,
            artistAccounts = artistDirectory,
            initialTargetArtist = targetArtistForUpload,
            onDismiss = { viewModel.closeUploadModal() },
            onPublish = { title, artist, genre, description, coverUri, audioUri, audioStreamUrl, targetArtistUserId ->
                viewModel.publishTrack(
                    context = context,
                    title = title,
                    artist = artist,
                    genre = genre,
                    description = description,
                    coverUri = coverUri,
                    audioUri = audioUri,
                    audioStreamUrl = audioStreamUrl,
                    targetArtistUserId = targetArtistUserId
                )
            }
        )
    }

    selectedTrackForComments?.let { track ->
        CommentsSheet(
            track = track,
            commentsState = commentsState,
            currentUserId = user.uid,
            defaultAuthorName = viewModel.userDisplayName,
            isAdmin = isAdmin,
            onDismiss = { viewModel.closeComments() },
            onPostComment = { author, text, onDone ->
                viewModel.postComment(author, text, onDone)
            },
            onDeleteComment = { commentId ->
                viewModel.deleteComment(commentId)
            }
        )
    }

    selectedTrackForView?.let { track ->
        val cachedBytes = remember(track.id, downloadedIds) {
            AudioFileHelper.getCachedAudioSizeBytes(context, track.id)
        }
        TrackDownloadSheet(
            track = track,
            isCurrentTrack = playerState.currentTrack?.id == track.id,
            isPlaying = playerState.isPlaying,
            isBuffering = playerState.isBuffering,
            isDownloading = downloadingIds.contains(track.id),
            isDownloaded = downloadedIds.contains(track.id),
            savedLocation = downloadSavedPaths[track.id],
            cachedSizeBytes = cachedBytes,
            showTrackNotes = userSettings.showTrackNotes,
            onDismiss = { viewModel.closeTrackView() },
            onPlayClick = { viewModel.playOrToggleTrack(context, track) },
            onDownloadClick = { viewModel.requestDownloadTrack(context, track) },
            onRemoveOfflineClick = { viewModel.removeOfflineDownload(context, track) },
            onViewAllDownloadsClick = { viewModel.openDownloadsLibrary() },
            onCommentsClick = {
                viewModel.closeTrackView()
                viewModel.openComments(track)
            },
            onShareClick = { shareTrack(track) }
        )
    }

    pendingDownloadTrack?.let { track ->
        DownloadPaymentDialog(
            track = track,
            onDismiss = { viewModel.dismissDownloadPayment() },
            onConfirmSent = { viewModel.confirmDownloadPaymentAndDownload(context) }
        )
    }

    selectedTrackForShare?.let { track ->
        ShareSongSheet(
            track = track,
            onDismiss = { viewModel.closeShareTrack() },
            onLinkCopied = { viewModel.notifyLinkCopied(track) }
        )
    }

    if (showTop10Sheet && trendingTracks.isNotEmpty()) {
        Top10PlayedSheet(
            tracks = trendingTracks,
            currentTrackId = playerState.currentTrack?.id,
            isPlaying = playerState.isPlaying,
            downloadingIds = downloadingIds,
            downloadedIds = downloadedIds,
            onDismiss = { showTop10Sheet = false },
            onPlayClick = { track -> viewModel.playOrToggleTrack(context, track) },
            onDownloadClick = { track -> viewModel.requestDownloadTrack(context, track) },
            onViewClick = { track ->
                showTop10Sheet = false
                viewModel.openTrackView(track)
            },
            onShareClick = shareTrack
        )
    }

    if (shortUploadState.isVisible) {
        val prefillArtist = artistProfile?.artistName?.takeIf { it.isNotBlank() }
            ?: viewModel.userDisplayName.takeIf { it != "Listener" }
            ?: if (isAdmin) "God's plan" else "Southeastern Creator"
        val prefillGenre = artistProfile?.primaryGenre?.takeIf { it.isNotBlank() }
            ?: MusicGenres.UPLOAD_OPTIONS.first()
        UploadShortVideoDialog(
            uploadState = shortUploadState,
            defaultCreatorName = prefillArtist,
            defaultGenre = prefillGenre,
            isAdmin = isAdmin,
            artistAccounts = artistDirectory,
            initialTargetArtist = targetArtistForShortUpload,
            initialSoundTitle = prefilledSoundForShortUpload,
            initialVideoUri = recordedCameraVideoUri,
            initialSoundCreatorName = activeSoundContext?.soundCreatorName,
            availableSongs = allTracks,
            onOpenCameraClick = {
                val ctx = activeSoundContext
                viewModel.closeShortUploadModal()
                viewModel.openCameraWithSound(soundContext = ctx)
            },
            onDismiss = { viewModel.closeShortUploadModal() },
            onPublish = { caption, creatorName, soundTitle, genre, videoUri, videoStreamUrl, targetArtistUserId ->
                viewModel.publishShortVideo(
                    context = context,
                    caption = caption,
                    creatorName = creatorName,
                    soundTitle = soundTitle,
                    genre = genre,
                    videoUri = videoUri,
                    videoStreamUrl = videoStreamUrl,
                    targetArtistUserId = targetArtistUserId
                )
            }
        )
    }

    selectedShortForComments?.let { shortVideo ->
        ShortCommentsSheet(
            shortVideo = shortVideo,
            commentsState = shortCommentsState,
            currentUserId = user.uid,
            defaultAuthorName = viewModel.userDisplayName,
            isAdmin = isAdmin,
            onDismiss = { viewModel.closeShortComments() },
            onPostComment = { author, text, onDone ->
                viewModel.postShortComment(author, text, onDone)
            },
            onDeleteComment = { commentId ->
                viewModel.deleteShortComment(commentId)
            }
        )
    }

    trackToDelete?.let { track ->
        AlertDialog(
            onDismissRequest = { trackToDelete = null },
            title = { Text("Delete Track") },
            text = { Text("Remove \"${track.title}\" from Southeastern Blog? This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteTrack(track)
                        trackToDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { trackToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    shortToDelete?.let { shortVideo ->
        AlertDialog(
            onDismissRequest = { shortToDelete = null },
            title = { Text("Delete Short Video") },
            text = { Text("Remove this short video by ${shortVideo.creatorName} from Southeastern Blog? This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteShortVideo(shortVideo)
                        shortToDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { shortToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DiscoverContent(
    columns: Int,
    userEmail: String,
    currentUserId: String,
    followerCount: Long,
    isFollowing: Boolean,
    isFollowUpdating: Boolean,
    isAdmin: Boolean,
    trendingTracks: List<Track>,
    discoverTracksState: UiState<List<Track>>,
    selectedGenre: String,
    trackSort: TrackSort,
    playerCurrentId: String?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    likedIds: Set<String>,
    playlistIds: Set<String>,
    downloadingIds: Set<String>,
    downloadedIds: Set<String>,
    onFollowClick: () -> Unit,
    onUploadClick: () -> Unit,
    onViewDownloadsClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onSelectGenre: (String) -> Unit,
    onSelectSort: (TrackSort) -> Unit,
    onPlayTrack: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onTogglePlaylist: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onCommentsClick: (Track) -> Unit,
    onDeleteClick: (Track) -> Unit,
    onViewTrack: (Track) -> Unit,
    onShareTrack: (Track) -> Unit,
    onSeeAllTop10Click: () -> Unit,
    onOpenAccountClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onContactWhatsAppClick: () -> Unit,
    onWhatsAppNotify: (String) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(span = { GridItemSpan(columns) }) {
            StudioTopBar(
                userEmail = userEmail,
                followerCount = followerCount,
                isFollowing = isFollowing,
                isFollowUpdating = isFollowUpdating,
                onFollowClick = onFollowClick,
                onUploadClick = onUploadClick,
                onSignOutClick = onSignOutClick,
                downloadedCount = downloadedIds.size,
                showUploadButton = isAdmin,
                onViewDownloadsClick = onViewDownloadsClick,
                onOpenAccountClick = onOpenAccountClick,
                onOpenSettingsClick = onOpenSettingsClick,
                onContactWhatsAppClick = onContactWhatsAppClick
            )
        }

        val spotlight = trendingTracks.firstOrNull()
        if (spotlight != null) {
            item(span = { GridItemSpan(columns) }) {
                SpotlightHeroCard(
                    track = spotlight,
                    isCurrentTrack = playerCurrentId == spotlight.id,
                    isPlaying = isPlaying,
                    onPlayClick = { onPlayTrack(spotlight) },
                    isDownloading = downloadingIds.contains(spotlight.id),
                    isDownloaded = downloadedIds.contains(spotlight.id),
                    onDownloadClick = { onDownloadTrack(spotlight) },
                    onViewClick = { onViewTrack(spotlight) },
                    onShareClick = { onShareTrack(spotlight) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        if (trendingTracks.isNotEmpty()) {
            item(span = { GridItemSpan(columns) }) {
                TrendingChartsRow(
                    tracks = trendingTracks,
                    currentTrackId = playerCurrentId,
                    isPlaying = isPlaying,
                    onTrackClick = onPlayTrack,
                    onSeeAllClick = onSeeAllTop10Click
                )
            }
        }

        // Genre & Sort Bar
        item(span = { GridItemSpan(columns) }) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (trackSort == TrackSort.TOP_PLAYED) "All Songs • Highest Streams" else "All Songs",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(MusicGenres.ALL_FILTERS) { genre ->
                        FilterChip(
                            selected = selectedGenre == genre,
                            onClick = { onSelectGenre(genre) },
                            label = { Text(genre) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VibrantGold,
                                selectedLabelColor = Color(0xFF063A12),
                                containerColor = StudioSurfaceElevated,
                                labelColor = Color.White
                            ),
                            modifier = Modifier.testTag("genre_chip_${genre.lowercase()}")
                        )
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TrackSort.entries) { sort ->
                        FilterChip(
                            selected = trackSort == sort,
                            onClick = { onSelectSort(sort) },
                            label = { Text(sort.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ForestGreen,
                                selectedLabelColor = VibrantGold,
                                containerColor = StudioSurface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("sort_chip_${sort.name.lowercase()}")
                        )
                    }
                }
            }
        }

        when (discoverTracksState) {
            is UiState.Loading -> {
                item(span = { GridItemSpan(columns) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = VibrantGold)
                    }
                }
            }

            is UiState.Error -> {
                item(span = { GridItemSpan(columns) }) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = discoverTracksState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                if (discoverTracksState.data.isEmpty()) {
                    item(span = { GridItemSpan(columns) }) {
                        EmptyStudioCard(
                            title = if (selectedGenre != "All") "No $selectedGenre tracks yet" else "No tracks published yet",
                            subtitle = if (selectedGenre != "All") {
                                "Switch back to All genres to explore the catalog."
                            } else if (isAdmin) {
                                "Tap Upload to publish the first track on Southeastern Blog."
                            } else {
                                "New tracks on Southeastern Blog will appear here soon."
                            },
                            actionLabel = if (selectedGenre != "All") {
                                "Show All Genres"
                            } else if (isAdmin) {
                                "Upload Track"
                            } else {
                                null
                            },
                            onActionClick = if (selectedGenre != "All") {
                                ({ onSelectGenre("All") })
                            } else if (isAdmin) {
                                onUploadClick
                            } else {
                                null
                            },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    itemsIndexed(discoverTracksState.data, key = { _, item -> item.id }) { index, track ->
                        TrackCard(
                            track = track,
                            rank = if (trackSort != TrackSort.LATEST) index + 1 else null,
                            isCurrentTrack = playerCurrentId == track.id,
                            isPlaying = isPlaying,
                            isBuffering = isBuffering,
                            isLiked = likedIds.contains(track.id),
                            inPlaylist = playlistIds.contains(track.id),
                            isDownloading = downloadingIds.contains(track.id),
                            isDownloaded = downloadedIds.contains(track.id),
                            isAdmin = isAdmin || track.uploadedBy == currentUserId,
                            onPlayClick = { onPlayTrack(track) },
                            onToggleLike = { onToggleLike(track) },
                            onTogglePlaylist = { onTogglePlaylist(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onDownloadClick = { onDownloadTrack(track) },
                            onCommentsClick = { onCommentsClick(track) },
                            onDeleteClick = { onDeleteClick(track) },
                            onViewClick = { onViewTrack(track) },
                            onShareClick = { onShareTrack(track) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }

        item(span = { GridItemSpan(columns) }) {
            WhatsAppContactCard(
                onNotify = onWhatsAppNotify,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun SearchContent(
    columns: Int,
    currentUserId: String,
    searchQuery: String,
    selectedGenre: String,
    allTracks: List<Track>,
    searchTracksState: UiState<List<Track>>,
    playerCurrentId: String?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    likedIds: Set<String>,
    playlistIds: Set<String>,
    downloadingIds: Set<String>,
    downloadedIds: Set<String>,
    isAdmin: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSelectGenre: (String) -> Unit,
    onPlayTrack: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onTogglePlaylist: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onCommentsClick: (Track) -> Unit,
    onDeleteClick: (Track) -> Unit,
    onViewTrack: (Track) -> Unit,
    onShareTrack: (Track) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        item(span = { GridItemSpan(columns) }) {
            Column(
                modifier = Modifier.padding(top = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Search & Genres",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = "Songs, artists, or genres...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty() || selectedGenre != "All") {
                            IconButton(
                                onClick = {
                                    onSearchQueryChange("")
                                    onSelectGenre("All")
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VibrantGold,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_tracks_input")
                )
            }
        }

        if (searchQuery.isBlank() && selectedGenre == "All") {
            item(span = { GridItemSpan(columns) }) {
                Text(
                    text = "Browse by Genre",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = VibrantGold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(MusicGenres.UPLOAD_OPTIONS, key = { "browse_$it" }) { genre ->
                val count = allTracks.count { it.genre.equals(genre, ignoreCase = true) }
                GenreBrowseCard(
                    genre = genre,
                    trackCount = count,
                    onClick = { onSelectGenre(genre) }
                )
            }
        } else {
            item(span = { GridItemSpan(columns) }) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (selectedGenre != "All") "$selectedGenre Results" else "Search Results",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    if (selectedGenre != "All") {
                        TextButton(onClick = { onSelectGenre("All") }) {
                            Text("All Genres", color = VibrantGold)
                        }
                    }
                }
            }

            when (searchTracksState) {
                is UiState.Loading -> {
                    item(span = { GridItemSpan(columns) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = VibrantGold)
                        }
                    }
                }

                is UiState.Error -> {
                    item(span = { GridItemSpan(columns) }) {
                        Text(text = searchTracksState.message, color = MaterialTheme.colorScheme.error)
                    }
                }

                is UiState.Success -> {
                    if (searchTracksState.data.isEmpty()) {
                        item(span = { GridItemSpan(columns) }) {
                            EmptyStudioCard(
                                title = "No matching tracks",
                                subtitle = "Try another song title, artist name, or genre.",
                                actionLabel = "Reset Search",
                                onActionClick = {
                                    onSearchQueryChange("")
                                    onSelectGenre("All")
                                }
                            )
                        }
                    } else {
                        items(searchTracksState.data, key = { "search_${it.id}" }) { track ->
                            TrackCard(
                                track = track,
                                isCurrentTrack = playerCurrentId == track.id,
                                isPlaying = isPlaying,
                                isBuffering = isBuffering,
                                isLiked = likedIds.contains(track.id),
                                inPlaylist = playlistIds.contains(track.id),
                                isDownloading = downloadingIds.contains(track.id),
                                isDownloaded = downloadedIds.contains(track.id),
                                isAdmin = isAdmin || track.uploadedBy == currentUserId,
                                onPlayClick = { onPlayTrack(track) },
                                onToggleLike = { onToggleLike(track) },
                                onTogglePlaylist = { onTogglePlaylist(track) },
                                onAddToQueue = { onAddToQueue(track) },
                                onDownloadClick = { onDownloadTrack(track) },
                                onCommentsClick = { onCommentsClick(track) },
                                onDeleteClick = { onDeleteClick(track) },
                                onViewClick = { onViewTrack(track) },
                                onShareClick = { onShareTrack(track) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryContent(
    columns: Int,
    currentUserId: String,
    libraryTab: LibraryTab,
    allTracks: List<Track>,
    playlistIds: Set<String>,
    likedIds: Set<String>,
    downloadedIds: Set<String>,
    downloadingIds: Set<String>,
    playerCurrentId: String?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isAdmin: Boolean,
    onSelectLibraryTab: (LibraryTab) -> Unit,
    onBrowseDiscover: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onTogglePlaylist: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onCommentsClick: (Track) -> Unit,
    onDeleteClick: (Track) -> Unit,
    onViewTrack: (Track) -> Unit,
    onShareTrack: (Track) -> Unit
) {
    val displayedTracks = remember(libraryTab, allTracks, playlistIds, likedIds, downloadedIds) {
        when (libraryTab) {
            LibraryTab.PLAYLIST -> allTracks.filter { playlistIds.contains(it.id) }
            LibraryTab.LIKED -> allTracks.filter { likedIds.contains(it.id) }
            LibraryTab.OFFLINE -> allTracks.filter { downloadedIds.contains(it.id) }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        item(span = { GridItemSpan(columns) }) {
            Column(
                modifier = Modifier.padding(top = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Your Studio Library",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )

                LibrarySummaryBanner(
                    playlistCount = playlistIds.size,
                    likedCount = likedIds.size,
                    offlineCount = downloadedIds.size
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = libraryTab == LibraryTab.PLAYLIST,
                        onClick = { onSelectLibraryTab(LibraryTab.PLAYLIST) },
                        label = { Text("Playlist") },
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ForestGreen,
                            selectedLabelColor = VibrantGold,
                            selectedLeadingIconColor = VibrantGold
                        ),
                        modifier = Modifier.testTag("library_tab_playlist")
                    )
                    FilterChip(
                        selected = libraryTab == LibraryTab.LIKED,
                        onClick = { onSelectLibraryTab(LibraryTab.LIKED) },
                        label = { Text("Liked") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ForestGreen,
                            selectedLabelColor = VibrantGold,
                            selectedLeadingIconColor = VibrantGold
                        ),
                        modifier = Modifier.testTag("library_tab_liked")
                    )
                    FilterChip(
                        selected = libraryTab == LibraryTab.OFFLINE,
                        onClick = { onSelectLibraryTab(LibraryTab.OFFLINE) },
                        label = { Text("Offline") },
                        leadingIcon = {
                            Icon(Icons.Rounded.DownloadDone, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ForestGreen,
                            selectedLabelColor = VibrantGold,
                            selectedLeadingIconColor = VibrantGold
                        ),
                        modifier = Modifier.testTag("library_tab_offline")
                    )
                }
            }
        }

        if (displayedTracks.isEmpty()) {
            item(span = { GridItemSpan(columns) }) {
                val (emptyTitle, emptySubtitle) = when (libraryTab) {
                    LibraryTab.PLAYLIST -> "Your playlist is empty" to "Bookmark any track on Discover to build your personal rotation."
                    LibraryTab.LIKED -> "No liked tracks yet" to "Tap the heart icon on tracks you love to save them here."
                    LibraryTab.OFFLINE -> "No offline tracks cached" to "Tap Download on any track to keep it ready on your device."
                }
                EmptyStudioCard(
                    title = emptyTitle,
                    subtitle = emptySubtitle,
                    actionLabel = "Explore Discover",
                    onActionClick = onBrowseDiscover
                )
            }
        } else {
            items(displayedTracks, key = { "lib_${libraryTab.name}_${it.id}" }) { track ->
                TrackCard(
                    track = track,
                    isCurrentTrack = playerCurrentId == track.id,
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    isLiked = likedIds.contains(track.id),
                    inPlaylist = playlistIds.contains(track.id),
                    isDownloading = downloadingIds.contains(track.id),
                    isDownloaded = downloadedIds.contains(track.id),
                    isAdmin = isAdmin || track.uploadedBy == currentUserId,
                    onPlayClick = { onPlayTrack(track) },
                    onToggleLike = { onToggleLike(track) },
                    onTogglePlaylist = { onTogglePlaylist(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onDownloadClick = { onDownloadTrack(track) },
                    onCommentsClick = { onCommentsClick(track) },
                    onDeleteClick = { onDeleteClick(track) },
                    onViewClick = { onViewTrack(track) },
                    onShareClick = { onShareTrack(track) }
                )
            }
        }

        item(span = { GridItemSpan(columns) }) { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
