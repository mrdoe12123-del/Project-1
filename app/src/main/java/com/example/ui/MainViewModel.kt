package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.MusicPlayerController
import com.example.audio.PlayerState
import com.example.audio.RepeatMode
import com.example.data.ArtistProfile
import com.example.data.MusicRepository
import com.example.data.ShortComment
import com.example.data.ShortVideo
import com.example.data.Track
import com.example.data.TrackComment
import com.example.data.UiState
import com.example.data.UserSettings
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

enum class AppTab {
    DISCOVER,
    SHORTS,
    SEARCH,
    LIBRARY,
    ACCOUNT
}

enum class LibraryTab {
    PLAYLIST,
    LIKED,
    OFFLINE
}

enum class TrackSort(val label: String) {
    TOP_PLAYED("Top Streams"),
    LATEST("Latest"),
    MOST_DOWNLOADED("Top Downloads"),
    MOST_LIKED("Most Liked")
}

object MusicGenres {
    val ALL_FILTERS = listOf("All", "Afrobeats", "Hip-Hop", "Gospel", "R&B", "Highlife", "Electronic", "Other")
    val UPLOAD_OPTIONS = listOf("Afrobeats", "Hip-Hop", "Gospel", "R&B", "Highlife", "Electronic", "Other")
}

data class UploadProgressState(
    val isVisible: Boolean = false,
    val isUploading: Boolean = false,
    val progress: Float = 0f,
    val statusText: String = "",
    val errorText: String? = null
)

data class UploadPasswordState(
    val isVisible: Boolean = false,
    val isVerifying: Boolean = false,
    val errorMessage: String? = null
)

class MainViewModel(
    appContext: Context,
    private val repository: MusicRepository,
    val currentUserId: String,
    initialIsAdmin: Boolean,
    val userDisplayName: String
) : ViewModel() {

    private val appContextForAutoNext: Context = appContext.applicationContext
    private var loadTrackJob: Job? = null
    val playerController = MusicPlayerController(
        context = appContextForAutoNext,
        onTrackCompleted = {
            handleTrackCompleted(appContextForAutoNext)
        }
    )

    val playerState: StateFlow<PlayerState> = playerController.state

    private val _isAdmin = MutableStateFlow(initialIsAdmin)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _hasUploadAccess = MutableStateFlow(initialIsAdmin)
    val hasUploadAccess: StateFlow<Boolean> = _hasUploadAccess.asStateFlow()

    private val _targetArtistForUpload = MutableStateFlow<ArtistProfile?>(null)
    val targetArtistForUpload: StateFlow<ArtistProfile?> = _targetArtistForUpload.asStateFlow()

    private val _activeTab = MutableStateFlow(AppTab.DISCOVER)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _libraryTab = MutableStateFlow(LibraryTab.PLAYLIST)
    val libraryTab: StateFlow<LibraryTab> = _libraryTab.asStateFlow()

    private val _selectedGenre = MutableStateFlow("All")
    val selectedGenre: StateFlow<String> = _selectedGenre.asStateFlow()

    private val _trackSort = MutableStateFlow(TrackSort.TOP_PLAYED)
    val trackSort: StateFlow<TrackSort> = _trackSort.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isNowPlayingOpen = MutableStateFlow(false)
    val isNowPlayingOpen: StateFlow<Boolean> = _isNowPlayingOpen.asStateFlow()

    private val _queuedTrackIds = MutableStateFlow<List<String>>(emptyList())

    private val _selectedTrackForComments = MutableStateFlow<Track?>(null)
    val selectedTrackForComments: StateFlow<Track?> = _selectedTrackForComments.asStateFlow()

    private val _selectedTrackForView = MutableStateFlow<Track?>(null)
    val selectedTrackForView: StateFlow<Track?> = _selectedTrackForView.asStateFlow()

    private val _selectedTrackForShare = MutableStateFlow<Track?>(null)
    val selectedTrackForShare: StateFlow<Track?> = _selectedTrackForShare.asStateFlow()

    private val _pendingDeepLinkTrackId = MutableStateFlow<String?>(null)
    val pendingDeepLinkTrackId: StateFlow<String?> = _pendingDeepLinkTrackId.asStateFlow()

    private val _pendingDeepLinkShortId = MutableStateFlow<String?>(null)
    val pendingDeepLinkShortId: StateFlow<String?> = _pendingDeepLinkShortId.asStateFlow()

    private val _selectedShortForComments = MutableStateFlow<ShortVideo?>(null)
    val selectedShortForComments: StateFlow<ShortVideo?> = _selectedShortForComments.asStateFlow()

    private val _shortUploadState = MutableStateFlow(UploadProgressState())
    val shortUploadState: StateFlow<UploadProgressState> = _shortUploadState.asStateFlow()

    private val _targetArtistForShortUpload = MutableStateFlow<ArtistProfile?>(null)
    val targetArtistForShortUpload: StateFlow<ArtistProfile?> = _targetArtistForShortUpload.asStateFlow()

    private val _prefilledSoundForShortUpload = MutableStateFlow<String?>(null)
    val prefilledSoundForShortUpload: StateFlow<String?> = _prefilledSoundForShortUpload.asStateFlow()

    private val _activeSoundContext = MutableStateFlow<com.example.data.ShortSoundContext?>(null)
    val activeSoundContext: StateFlow<com.example.data.ShortSoundContext?> = _activeSoundContext.asStateFlow()

    private val _isCameraRecorderOpen = MutableStateFlow(false)
    val isCameraRecorderOpen: StateFlow<Boolean> = _isCameraRecorderOpen.asStateFlow()

    private val _recordedCameraVideoUri = MutableStateFlow<Uri?>(null)
    val recordedCameraVideoUri: StateFlow<Uri?> = _recordedCameraVideoUri.asStateFlow()

    private val _viewedShortIdsInSession = MutableStateFlow<Set<String>>(emptySet())

    private val _pendingDownloadTrack = MutableStateFlow<Track?>(null)
    val pendingDownloadTrack: StateFlow<Track?> = _pendingDownloadTrack.asStateFlow()

    private val _uploadState = MutableStateFlow(UploadProgressState())
    val uploadState: StateFlow<UploadProgressState> = _uploadState.asStateFlow()

    private val _uploadPasswordState = MutableStateFlow(UploadPasswordState())
    val uploadPasswordState: StateFlow<UploadPasswordState> = _uploadPasswordState.asStateFlow()

    private val _downloadingTrackIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadingTrackIds: StateFlow<Set<String>> = _downloadingTrackIds.asStateFlow()

    private val _downloadedTrackIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadedTrackIds: StateFlow<Set<String>> = _downloadedTrackIds.asStateFlow()

    private val _downloadSavedPaths = MutableStateFlow<Map<String, String>>(emptyMap())
    val downloadSavedPaths: StateFlow<Map<String, String>> = _downloadSavedPaths.asStateFlow()

    private val _downloadingShortIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadingShortIds: StateFlow<Set<String>> = _downloadingShortIds.asStateFlow()

    private val _downloadedShortIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadedShortIds: StateFlow<Set<String>> = _downloadedShortIds.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _snackbarShowViewDownloads = MutableStateFlow(false)
    val snackbarShowViewDownloads: StateFlow<Boolean> = _snackbarShowViewDownloads.asStateFlow()

    private val _isFollowUpdating = MutableStateFlow(false)
    val isFollowUpdating: StateFlow<Boolean> = _isFollowUpdating.asStateFlow()

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    private val _isSavingSettings = MutableStateFlow(false)
    val isSavingSettings: StateFlow<Boolean> = _isSavingSettings.asStateFlow()

    private val _offlineCacheBytes = MutableStateFlow(0L)
    val offlineCacheBytes: StateFlow<Long> = _offlineCacheBytes.asStateFlow()

    val artistProfile: StateFlow<ArtistProfile?> = repository.observeArtistProfile(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing artist profile", firestoreError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val artistDirectory: StateFlow<List<ArtistProfile>> = repository.observeArtistDirectory()
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing artist directory", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val userSettings: StateFlow<UserSettings> = repository.observeUserSettings(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing user settings", firestoreError ?: error)
            emit(UserSettings(userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserSettings(userId = currentUserId)
        )

    init {
        viewModelScope.launch {
            val adminFlag = repository.checkIsAdmin(currentUserId)
            if (adminFlag) {
                _isAdmin.value = true
                _hasUploadAccess.value = true
            }
            repository.ensureAccountProfileExists(
                defaultName = userDisplayName,
                isAdmin = adminFlag || initialIsAdmin
            )
        }
        var appliedInitialSpeed = false
        viewModelScope.launch {
            userSettings.collect { settings ->
                if (!appliedInitialSpeed) {
                    appliedInitialSpeed = true
                    playerController.setPlaybackSpeed(settings.defaultSpeed.toFloat())
                }
            }
        }
    }

    val tracksState: StateFlow<UiState<List<Track>>> = repository.observeTracks()
        .asUiStateFlow("observeTracks", "Failed to load tracks")
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val playlistIds: StateFlow<Set<String>> = repository.observePlaylistIds(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing playlist", firestoreError ?: error)
            emit(emptySet())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptySet()
        )

    val likedIds: StateFlow<Set<String>> = repository.observeLikedIds(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing likes", firestoreError ?: error)
            emit(emptySet())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptySet()
        )

    val isFollowing: StateFlow<Boolean> = repository.observeIsFollowing(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing follow state", firestoreError ?: error)
            emit(false)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = false
        )

    val followerCount: StateFlow<Long> = repository.observeFollowerCount()
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing follower count", firestoreError ?: error)
            emit(0L)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0L
        )

    val trendingTracks: StateFlow<List<Track>> = tracksState
        .map { state ->
            when (state) {
                is UiState.Success -> state.data
                    .sortedWith(
                        compareByDescending<Track> { it.playsCount }
                            .thenByDescending { it.downloadsCount }
                            .thenByDescending { it.likesCount }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                    .take(10)
                else -> emptyList()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val discoverTracks: StateFlow<UiState<List<Track>>> = combine(
        tracksState,
        _selectedGenre,
        _trackSort
    ) { state, genre, sort ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val genreFiltered = if (genre == "All") {
                    state.data
                } else {
                    state.data.filter { it.genre.equals(genre, ignoreCase = true) }
                }
                val sorted = when (sort) {
                    TrackSort.TOP_PLAYED -> genreFiltered.sortedWith(
                        compareByDescending<Track> { it.playsCount }
                            .thenByDescending { it.downloadsCount }
                            .thenByDescending { it.likesCount }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                    TrackSort.LATEST -> genreFiltered.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    TrackSort.MOST_DOWNLOADED -> genreFiltered.sortedWith(
                        compareByDescending<Track> { it.downloadsCount }
                            .thenByDescending { it.playsCount }
                    )
                    TrackSort.MOST_LIKED -> genreFiltered.sortedWith(
                        compareByDescending<Track> { it.likesCount }
                            .thenByDescending { it.playsCount }
                    )
                }
                UiState.Success(sorted)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    val searchTracks: StateFlow<UiState<List<Track>>> = combine(
        tracksState,
        _searchQuery,
        _selectedGenre
    ) { state, query, genre ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val trimmed = query.trim().lowercase()
                val matches = state.data.filter { track ->
                    val matchesGenre = genre == "All" || track.genre.equals(genre, ignoreCase = true)
                    val matchesQuery = trimmed.isEmpty() ||
                        track.title.lowercase().contains(trimmed) ||
                        track.artist.lowercase().contains(trimmed) ||
                        track.genre.lowercase().contains(trimmed)
                    matchesGenre && matchesQuery
                }.sortedWith(
                    compareByDescending<Track> { it.playsCount }
                        .thenByDescending { it.downloadsCount }
                        .thenByDescending { it.createdAt?.seconds ?: 0L }
                )
                UiState.Success(matches)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    val upNextTracks: StateFlow<List<Track>> = combine(
        tracksState,
        _queuedTrackIds,
        playerState
    ) { state, queuedIds, pState ->
        val allTracks = (state as? UiState.Success)?.data ?: return@combine emptyList()
        val currentId = pState.currentTrack?.id
        val trackMap = allTracks.associateBy { it.id }
        val explicitQueue = queuedIds.mapNotNull { trackMap[it] }.filter { it.id != currentId }
        val explicitIds = explicitQueue.map { it.id }.toSet()
        val remaining = allTracks
            .filter { it.id != currentId && !explicitIds.contains(it.id) }
            .sortedWith(
                compareByDescending<Track> { it.playsCount }
                    .thenByDescending { it.downloadsCount }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
            )
        explicitQueue + remaining
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val commentsState: StateFlow<UiState<List<TrackComment>>> = _selectedTrackForComments
        .flatMapLatest { track ->
            if (track == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeComments(track.id)
                    .asUiStateFlow("observeComments", "Failed to load comments")
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(emptyList())
        )

    val shortVideosState: StateFlow<UiState<List<ShortVideo>>> = repository.observeShortVideos()
        .asUiStateFlow("observeShortVideos", "Failed to load short videos")
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val shortLikedIds: StateFlow<Set<String>> = repository.observeShortLikedIds(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing short likes", firestoreError ?: error)
            emit(emptySet())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptySet()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val shortCommentsState: StateFlow<UiState<List<ShortComment>>> = _selectedShortForComments
        .flatMapLatest { shortVideo ->
            if (shortVideo == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeShortComments(shortVideo.id)
                    .asUiStateFlow("observeShortComments", "Failed to load short comments")
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(emptyList())
        )

    fun refreshOfflineCache(context: Context) {
        val allTracks = (tracksState.value as? UiState.Success)?.data
        if (allTracks != null) {
            val validIds = allTracks.map { it.id }.toSet()
            val recorded = com.example.audio.AudioFileHelper.getRecordedDownloads(context)
                .filterKeys { validIds.contains(it) }
            _downloadSavedPaths.value = recorded
            _downloadedTrackIds.value = recorded.keys
        }
        refreshShortDownloadsCache(context)
        _offlineCacheBytes.value = com.example.audio.AudioFileHelper.getTotalOfflineCacheSizeBytes(context)
    }

    fun refreshShortDownloadsCache(context: Context) {
        val recordedShorts = com.example.audio.AudioFileHelper.getRecordedShortDownloads(context)
        val validShortIds = (shortVideosState.value as? UiState.Success)?.data?.map { it.id }?.toSet()
        _downloadedShortIds.value = if (validShortIds != null) {
            recordedShorts.keys.filter { validShortIds.contains(it) }.toSet()
        } else {
            recordedShorts.keys
        }
    }

    fun setActiveTab(tab: AppTab) {
        if (tab == AppTab.SHORTS && playerState.value.isPlaying) {
            playerController.pause()
        }
        _activeTab.value = tab
    }

    fun setLibraryTab(tab: LibraryTab) {
        _libraryTab.value = tab
    }

    fun openDownloadsLibrary() {
        _isNowPlayingOpen.value = false
        _selectedTrackForView.value = null
        _libraryTab.value = LibraryTab.OFFLINE
        _activeTab.value = AppTab.LIBRARY
    }

    fun openAccountTab() {
        _isNowPlayingOpen.value = false
        _selectedTrackForView.value = null
        _activeTab.value = AppTab.ACCOUNT
    }

    fun openTrackView(track: Track) {
        _selectedTrackForView.value = track
    }

    fun closeTrackView() {
        _selectedTrackForView.value = null
    }

    fun openShareTrack(track: Track) {
        _selectedTrackForShare.value = track
    }

    fun closeShareTrack() {
        _selectedTrackForShare.value = null
    }

    fun notifyLinkCopied(track: Track) {
        _snackbarShowViewDownloads.value = false
        _snackbarMessage.value = "Copied song link for \"${track.title}\""
    }

    fun showMessage(message: String) {
        _snackbarShowViewDownloads.value = false
        _snackbarMessage.value = message
    }

    fun queueDeepLinkTrackId(trackId: String) {
        if (trackId.isNotBlank()) {
            _pendingDeepLinkTrackId.value = trackId
        }
    }

    fun queueDeepLinkShortId(shortId: String) {
        if (shortId.isNotBlank()) {
            _pendingDeepLinkShortId.value = shortId
            setActiveTab(AppTab.SHORTS)
        }
    }

    fun clearPendingDeepLinkShortId() {
        _pendingDeepLinkShortId.value = null
    }

    fun consumeDeepLinkIfReady(context: Context, tracks: List<Track>) {
        val targetId = _pendingDeepLinkTrackId.value ?: return
        val match = tracks.firstOrNull { it.id == targetId } ?: return
        _pendingDeepLinkTrackId.value = null
        _selectedTrackForView.value = match
        playOrToggleTrack(context, match)
    }

    fun setSelectedGenre(genre: String) {
        _selectedGenre.value = genre
    }

    fun setTrackSort(sort: TrackSort) {
        _trackSort.value = sort
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openNowPlaying() {
        _isNowPlayingOpen.value = true
    }

    fun closeNowPlaying() {
        _isNowPlayingOpen.value = false
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
        _snackbarShowViewDownloads.value = false
    }

    fun toggleFollow() {
        if (_isFollowUpdating.value) return
        val currentlyFollowing = isFollowing.value
        _isFollowUpdating.value = true
        viewModelScope.launch {
            repository.toggleFollow(currentlyFollowing)
                .onSuccess {
                    _snackbarMessage.value = if (currentlyFollowing) {
                        "Unfollowed Southeastern Blog"
                    } else {
                        "Following Southeastern Blog!"
                    }
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not update follow status"
                }
            _isFollowUpdating.value = false
        }
    }

    fun togglePlaylist(track: Track) {
        val inPlaylist = playlistIds.value.contains(track.id)
        viewModelScope.launch {
            repository.togglePlaylist(track.id, inPlaylist)
                .onSuccess {
                    _snackbarMessage.value = if (inPlaylist) {
                        "Removed \"${track.title}\" from Playlist"
                    } else {
                        "Saved \"${track.title}\" to Playlist"
                    }
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to update playlist"
                }
        }
    }

    fun toggleLike(track: Track) {
        val isLiked = likedIds.value.contains(track.id)
        viewModelScope.launch {
            repository.toggleLike(track.id, isLiked)
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to update like"
                }
        }
    }

    fun addToQueue(track: Track) {
        _queuedTrackIds.update { current ->
            if (current.contains(track.id)) current else current + track.id
        }
        _snackbarMessage.value = "Added \"${track.title}\" to Up Next queue"
    }

    fun playOrToggleTrack(context: Context, track: Track) {
        val current = playerState.value.currentTrack
        if (current?.id == track.id && playerState.value.errorMessage == null && !playerState.value.isBuffering) {
            playerController.togglePlayPause()
            return
        }
        loadTrackJob?.cancel()
        _queuedTrackIds.update { it - track.id }
        playerController.setBufferingTrack(track)
        loadTrackJob = viewModelScope.launch {
            repository.resolvePlayableAudioSource(context.applicationContext, track)
                .onSuccess { source ->
                    if (playerState.value.currentTrack?.id == track.id) {
                        playerController.playSource(track, source)
                        repository.incrementPlayCount(track.id)
                    }
                }
                .onFailure { err ->
                    if (playerState.value.currentTrack?.id == track.id) {
                        val msg = err.localizedMessage ?: "Unable to stream track"
                        playerController.failBuffering(msg)
                        _snackbarMessage.value = msg
                    }
                }
        }
    }

    private fun handleTrackCompleted(context: Context) {
        val queue = upNextTracks.value
        val repeat = playerState.value.repeatMode
        val autoPlay = userSettings.value.autoPlayNext
        if (repeat == RepeatMode.OFF && !autoPlay && _queuedTrackIds.value.isEmpty()) {
            return
        }
        if (queue.isNotEmpty()) {
            playNext(context)
        }
    }

    fun playNext(context: Context) {
        val explicitQueue = _queuedTrackIds.value
        val allTracks = (tracksState.value as? UiState.Success)?.data ?: return
        if (allTracks.isEmpty()) return

        if (explicitQueue.isNotEmpty()) {
            val nextId = explicitQueue.first()
            val queuedTrack = allTracks.firstOrNull { it.id == nextId }
            if (queuedTrack != null) {
                playOrToggleTrack(context, queuedTrack)
                return
            }
        }

        val pool = (discoverTracks.value as? UiState.Success)?.data?.takeIf { it.isNotEmpty() } ?: allTracks
        val currentId = playerState.value.currentTrack?.id
        val nextTrack = if (playerState.value.isShuffleEnabled && pool.size > 1) {
            pool.filter { it.id != currentId }.random()
        } else {
            val idx = pool.indexOfFirst { it.id == currentId }
            if (idx in 0 until pool.lastIndex) pool[idx + 1] else pool.first()
        }
        playOrToggleTrack(context, nextTrack)
    }

    fun playPrevious(context: Context) {
        if (playerState.value.currentPositionMs > 4000L) {
            playerController.seekTo(0L)
            return
        }
        val pool = (discoverTracks.value as? UiState.Success)?.data
            ?.takeIf { it.isNotEmpty() }
            ?: (tracksState.value as? UiState.Success)?.data
            ?: return
        if (pool.isEmpty()) return
        val currentId = playerState.value.currentTrack?.id
        val idx = pool.indexOfFirst { it.id == currentId }
        val prevTrack = if (idx > 0) pool[idx - 1] else pool.last()
        playOrToggleTrack(context, prevTrack)
    }

    fun seekTo(positionMs: Long) = playerController.seekTo(positionMs)

    fun seekBy(deltaMs: Long) = playerController.seekBy(deltaMs)

    fun toggleShuffle() = playerController.toggleShuffle()

    fun cycleRepeatMode() = playerController.cycleRepeatMode()

    fun setPlaybackSpeed(speed: Float) = playerController.setPlaybackSpeed(speed)

    fun requestDownloadTrack(context: Context, track: Track) {
        if (_downloadingTrackIds.value.contains(track.id)) return
        if (_downloadedTrackIds.value.contains(track.id)) {
            downloadTrack(context, track)
            return
        }
        _pendingDownloadTrack.value = track
    }

    fun dismissDownloadPayment() {
        _pendingDownloadTrack.value = null
    }

    fun confirmDownloadPaymentAndDownload(context: Context) {
        val track = _pendingDownloadTrack.value ?: return
        _pendingDownloadTrack.value = null
        downloadTrack(context, track)
    }

    fun downloadTrack(context: Context, track: Track) {
        if (_downloadingTrackIds.value.contains(track.id)) return
        _downloadingTrackIds.update { it + track.id }
        viewModelScope.launch {
            repository.downloadTrackToDevice(context, track)
                .onSuccess { location ->
                    _downloadedTrackIds.update { it + track.id }
                    _downloadSavedPaths.update { it + (track.id to location) }
                    _snackbarShowViewDownloads.value = true
                    _snackbarMessage.value = "Saved in HQ • $location"
                }
                .onFailure { err ->
                    _snackbarShowViewDownloads.value = false
                    _snackbarMessage.value = err.localizedMessage ?: "Download failed"
                }
            _downloadingTrackIds.update { it - track.id }
        }
    }

    fun removeOfflineDownload(context: Context, track: Track) {
        com.example.audio.AudioFileHelper.removeCachedAudio(context, track.id)
        _downloadedTrackIds.update { it - track.id }
        _downloadSavedPaths.update { it - track.id }
        _offlineCacheBytes.value = com.example.audio.AudioFileHelper.getTotalOfflineCacheSizeBytes(context)
        _snackbarShowViewDownloads.value = false
        _snackbarMessage.value = "Removed \"${track.title}\" from offline downloads"
    }

    fun clearAllOfflineCache(context: Context) {
        com.example.audio.AudioFileHelper.clearAllOfflineCache(context)
        _downloadedTrackIds.value = emptySet()
        _downloadSavedPaths.value = emptyMap()
        _downloadedShortIds.value = emptySet()
        _offlineCacheBytes.value = 0L
        _snackbarShowViewDownloads.value = false
        _snackbarMessage.value = "Cleared offline audio cache"
    }

    fun saveArtistProfile(
        context: Context,
        artistName: String,
        accountType: String,
        primaryGenre: String,
        bio: String?,
        location: String?,
        socialLink: String?,
        avatarUri: Uri?,
        existingAvatarUrl: String?,
        clearAvatar: Boolean
    ) {
        if (_isSavingProfile.value) return
        _isSavingProfile.value = true
        viewModelScope.launch {
            repository.saveArtistProfile(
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
            ).onSuccess {
                _snackbarShowViewDownloads.value = false
                _snackbarMessage.value = "Artist profile saved!"
            }.onFailure { err ->
                _snackbarShowViewDownloads.value = false
                _snackbarMessage.value = err.localizedMessage ?: "Failed to save artist profile"
            }
            _isSavingProfile.value = false
        }
    }

    fun saveUserSettings(
        autoPlayNext: Boolean,
        highQualityAudio: Boolean,
        showTrackNotes: Boolean,
        defaultSpeed: Double,
        payoutMobileNumber: String?
    ) {
        if (_isSavingSettings.value) return
        _isSavingSettings.value = true
        viewModelScope.launch {
            repository.saveUserSettings(
                autoPlayNext = autoPlayNext,
                highQualityAudio = highQualityAudio,
                showTrackNotes = showTrackNotes,
                defaultSpeed = defaultSpeed,
                payoutMobileNumber = payoutMobileNumber
            ).onSuccess {
                playerController.setPlaybackSpeed(defaultSpeed.toFloat())
                _snackbarShowViewDownloads.value = false
                _snackbarMessage.value = "Account settings saved!"
            }.onFailure { err ->
                _snackbarShowViewDownloads.value = false
                _snackbarMessage.value = err.localizedMessage ?: "Failed to save settings"
            }
            _isSavingSettings.value = false
        }
    }

    fun openComments(track: Track) {
        _selectedTrackForComments.value = track
    }

    fun closeComments() {
        _selectedTrackForComments.value = null
    }

    fun postComment(authorName: String, text: String, onDone: () -> Unit) {
        val track = _selectedTrackForComments.value ?: return
        viewModelScope.launch {
            repository.postComment(track.id, authorName, text)
                .onSuccess { onDone() }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Unable to post comment"
                }
        }
    }

    fun deleteComment(commentId: String) {
        val track = _selectedTrackForComments.value ?: return
        viewModelScope.launch {
            repository.deleteComment(track.id, commentId)
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Unable to delete comment"
                }
        }
    }

    fun openUploadFlow(targetArtist: ArtistProfile? = null) {
        if (!_isAdmin.value) {
            _snackbarShowViewDownloads.value = false
            _snackbarMessage.value = "Only mrdoe12123@gmail.com can upload songs."
            return
        }
        _targetArtistForUpload.value = targetArtist
        openUploadModal()
    }

    fun openUploadPasswordPrompt() {
        openUploadFlow(targetArtist = null)
    }

    fun closeUploadPasswordPrompt() {
        if (_uploadPasswordState.value.isVerifying) return
        _uploadPasswordState.value = UploadPasswordState(isVisible = false)
        _targetArtistForUpload.value = null
    }

    fun submitUploadPassword(passcode: String) {
        if (_uploadPasswordState.value.isVerifying) return
        val trimmed = passcode.trim()
        if (trimmed.isEmpty()) {
            _uploadPasswordState.update {
                it.copy(errorMessage = "Please enter the upload password.")
            }
            return
        }
        _uploadPasswordState.update {
            it.copy(isVerifying = true, errorMessage = null)
        }
        viewModelScope.launch {
            repository.verifyAndUnlockUploader(trimmed)
                .onSuccess {
                    _hasUploadAccess.value = true
                    _uploadPasswordState.value = UploadPasswordState(isVisible = false)
                    openUploadModal()
                }
                .onFailure { err ->
                    _uploadPasswordState.update {
                        it.copy(
                            isVerifying = false,
                            errorMessage = err.localizedMessage ?: "Incorrect password."
                        )
                    }
                }
        }
    }

    fun openUploadModal() {
        _uploadState.value = UploadProgressState(isVisible = true)
    }

    fun closeUploadModal() {
        if (_uploadState.value.isUploading) return
        _uploadState.value = UploadProgressState(isVisible = false)
        _targetArtistForUpload.value = null
    }

    fun publishTrack(
        context: Context,
        title: String,
        artist: String,
        genre: String,
        description: String?,
        coverUri: Uri?,
        audioUri: Uri?,
        audioStreamUrl: String?,
        targetArtistUserId: String? = null
    ) {
        if (_uploadState.value.isUploading) return
        _uploadState.update {
            it.copy(
                isUploading = true,
                progress = 0.05f,
                statusText = "Starting upload...",
                errorText = null
            )
        }
        viewModelScope.launch {
            repository.publishTrack(
                context = context,
                title = title,
                artist = artist,
                genre = genre,
                description = description,
                coverUri = coverUri,
                audioUri = audioUri,
                audioStreamUrl = audioStreamUrl,
                targetArtistUserId = targetArtistUserId,
                onProgress = { pct, status ->
                    _uploadState.update {
                        it.copy(progress = pct, statusText = status)
                    }
                }
            ).onSuccess {
                _uploadState.value = UploadProgressState(isVisible = false)
                _targetArtistForUpload.value = null
                _snackbarShowViewDownloads.value = false
                _snackbarMessage.value = "Track \"$title\" published for $artist on Southeastern Blog!"
            }.onFailure { err ->
                _uploadState.update {
                    it.copy(
                        isUploading = false,
                        errorText = err.localizedMessage ?: "Failed to publish track"
                    )
                }
            }
        }
    }

    fun deleteTrack(track: Track) {
        viewModelScope.launch {
            if (playerState.value.currentTrack?.id == track.id) {
                loadTrackJob?.cancel()
                playerController.stop()
                _isNowPlayingOpen.value = false
            }
            repository.deleteTrack(track.id)
                .onSuccess {
                    _snackbarMessage.value = "Deleted \"${track.title}\""
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to delete track"
                }
        }
    }

    fun openShortComments(shortVideo: ShortVideo) {
        _selectedShortForComments.value = shortVideo
    }

    fun closeShortComments() {
        _selectedShortForComments.value = null
    }

    fun postShortComment(authorName: String, text: String, onDone: () -> Unit) {
        val shortVideo = _selectedShortForComments.value ?: return
        viewModelScope.launch {
            repository.postShortComment(shortVideo.id, authorName, text)
                .onSuccess { onDone() }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Unable to post comment"
                }
        }
    }

    fun deleteShortComment(commentId: String) {
        val shortVideo = _selectedShortForComments.value ?: return
        viewModelScope.launch {
            repository.deleteShortComment(shortVideo.id, commentId)
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Unable to delete comment"
                }
        }
    }

    fun toggleShortLike(shortVideo: ShortVideo) {
        val currentlyLiked = shortLikedIds.value.contains(shortVideo.id)
        viewModelScope.launch {
            repository.toggleShortLike(shortVideo.id, currentlyLiked)
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Unable to update like"
                }
        }
    }

    fun recordShortView(shortVideo: ShortVideo) {
        if (shortVideo.id.isBlank()) return
        if (_viewedShortIdsInSession.value.contains(shortVideo.id)) return
        _viewedShortIdsInSession.update { it + shortVideo.id }
        viewModelScope.launch {
            repository.incrementShortViewCount(shortVideo.id)
        }
    }

    suspend fun resolvePlayableVideoSource(context: Context, shortVideo: ShortVideo): Result<String> =
        repository.resolvePlayableVideoSource(context, shortVideo)

    fun downloadShortVideo(context: Context, shortVideo: ShortVideo) {
        if (shortVideo.id.isBlank()) return
        if (_downloadingShortIds.value.contains(shortVideo.id)) return
        _downloadingShortIds.update { it + shortVideo.id }
        viewModelScope.launch {
            repository.downloadShortVideoToDevice(context, shortVideo)
                .onSuccess { location ->
                    _downloadedShortIds.update { it + shortVideo.id }
                    _offlineCacheBytes.value =
                        com.example.audio.AudioFileHelper.getTotalOfflineCacheSizeBytes(context)
                    _snackbarShowViewDownloads.value = false
                    _snackbarMessage.value = "Short video saved • $location"
                }
                .onFailure { err ->
                    _snackbarShowViewDownloads.value = false
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to save short video"
                }
            _downloadingShortIds.update { it - shortVideo.id }
        }
    }

    fun openCameraWithSound(soundContext: com.example.data.ShortSoundContext? = null) {
        playerController.pause()
        _activeSoundContext.value = soundContext
        _isCameraRecorderOpen.value = true
    }

    fun closeCameraRecorder() {
        _isCameraRecorderOpen.value = false
    }

    fun onCameraVideoCaptured(
        videoUri: Uri,
        soundContext: com.example.data.ShortSoundContext?
    ) {
        _isCameraRecorderOpen.value = false
        _recordedCameraVideoUri.value = videoUri
        _activeSoundContext.value = soundContext
        _prefilledSoundForShortUpload.value = soundContext?.soundTitle?.trim()?.takeIf { it.isNotEmpty() }
        _shortUploadState.value = UploadProgressState(isVisible = true)
    }

    fun openShortUploadFlow(
        targetArtist: ArtistProfile? = null,
        initialSoundTitle: String? = null,
        soundContext: com.example.data.ShortSoundContext? = null
    ) {
        _targetArtistForShortUpload.value = targetArtist
        _activeSoundContext.value = soundContext
        _recordedCameraVideoUri.value = null
        _prefilledSoundForShortUpload.value = (soundContext?.soundTitle ?: initialSoundTitle)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        _shortUploadState.value = UploadProgressState(isVisible = true)
    }

    fun closeShortUploadModal() {
        if (_shortUploadState.value.isUploading) return
        _shortUploadState.value = UploadProgressState(isVisible = false)
        _targetArtistForShortUpload.value = null
        _prefilledSoundForShortUpload.value = null
        _activeSoundContext.value = null
        _recordedCameraVideoUri.value = null
    }

    fun publishShortVideo(
        context: Context,
        caption: String,
        creatorName: String,
        soundTitle: String?,
        genre: String,
        videoUri: Uri?,
        videoStreamUrl: String?,
        targetArtistUserId: String? = null,
        originalShortId: String? = _activeSoundContext.value?.originalShortId,
        soundCreatorName: String? = _activeSoundContext.value?.soundCreatorName,
        soundCreatorUserId: String? = _activeSoundContext.value?.soundCreatorUserId
    ) {
        if (_shortUploadState.value.isUploading) return
        _shortUploadState.update {
            it.copy(
                isUploading = true,
                progress = 0.05f,
                statusText = "Starting video upload...",
                errorText = null
            )
        }
        viewModelScope.launch {
            repository.publishShortVideo(
                context = context,
                caption = caption,
                creatorName = creatorName,
                soundTitle = soundTitle,
                originalShortId = originalShortId,
                soundCreatorName = soundCreatorName,
                soundCreatorUserId = soundCreatorUserId,
                genre = genre,
                videoUri = videoUri,
                videoStreamUrl = videoStreamUrl,
                targetArtistUserId = targetArtistUserId,
                onProgress = { pct, status ->
                    _shortUploadState.update {
                        it.copy(progress = pct, statusText = status)
                    }
                }
            ).onSuccess {
                _shortUploadState.value = UploadProgressState(isVisible = false)
                _targetArtistForShortUpload.value = null
                _prefilledSoundForShortUpload.value = null
                _activeSoundContext.value = null
                _recordedCameraVideoUri.value = null
                _snackbarShowViewDownloads.value = false
                _snackbarMessage.value = "Short video published to Shorts!"
            }.onFailure { err ->
                _shortUploadState.update {
                    it.copy(
                        isUploading = false,
                        errorText = err.localizedMessage ?: "Failed to publish short video"
                    )
                }
            }
        }
    }

    fun deleteShortVideo(shortVideo: ShortVideo) {
        viewModelScope.launch {
            repository.deleteShortVideo(shortVideo.id)
                .onSuccess {
                    _snackbarShowViewDownloads.value = false
                    _snackbarMessage.value = "Deleted short video"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to delete short video"
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        playerController.release()
    }

    private fun <T> Flow<T>.asUiStateFlow(opName: String, fallbackError: String): Flow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error in $opName", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
