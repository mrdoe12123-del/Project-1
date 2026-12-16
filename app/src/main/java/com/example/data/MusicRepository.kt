package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.example.R
import com.example.audio.AudioFileHelper
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

private const val ADMIN_EMAIL = "mrDoe12123@gmail.com"
private const val UPLOAD_PASSCODE = "12123"

class MusicRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        createConfiguredFirestore(context)
    )

    companion object {
        private fun createConfiguredFirestore(context: Context): FirebaseFirestore {
            val firestore = FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
            runCatching {
                firestore.firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                            .build()
                    )
                    .build()
            }
            return firestore
        }
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun isBootstrappedAdmin(user: FirebaseUser?): Boolean {
        return user != null && user.isEmailVerified && user.email?.equals(ADMIN_EMAIL, ignoreCase = true) == true
    }

    suspend fun checkIsAdmin(userId: String): Boolean {
        val currentUser = auth.currentUser
        if (isBootstrappedAdmin(currentUser)) return true
        return try {
            val doc = db.collection("admins").document(userId).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun checkHasUploaderAccess(userId: String): Boolean {
        if (checkIsAdmin(userId)) return true
        return try {
            val doc = db.collection("uploaders").document(userId).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun ensureAccountProfileExists(defaultName: String, isAdmin: Boolean): Result<Unit> {
        var path = "artistProfiles/self"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("artistProfiles").document(uid)
            path = docRef.path
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val resolvedName = when {
                    isAdmin && (defaultName.isBlank() || defaultName == "Listener") -> "God's plan"
                    defaultName.isNotBlank() && defaultName != "Listener" -> defaultName.trim().take(100)
                    else -> auth.currentUser?.email?.substringBefore("@")?.trim()?.takeIf { it.isNotEmpty() }?.take(100)
                        ?: "Southeastern Artist"
                }
                val createMap = mapOf<String, Any>(
                    "userId" to uid,
                    "artistName" to resolvedName,
                    "accountType" to "artist",
                    "primaryGenre" to "Afrobeats",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyAndUnlockUploader(passcode: String): Result<Unit> {
        var path = "uploaders/self"
        return try {
            val uid = requireUserId()
            val cleanCode = passcode.trim()
            if (cleanCode != UPLOAD_PASSCODE) {
                return Result.failure(
                    IllegalArgumentException("Incorrect password. You need the upload password to upload tracks.")
                )
            }
            val docRef = db.collection("uploaders").document(uid)
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "passcode" to cleanCode,
                    "unlockedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeTracks(): Flow<List<Track>> = flow {
        val uid = requireUserId()
        val path = "tracks"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "published")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Track::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePlaylistIds(userId: String): Flow<Set<String>> = flow {
        val path = "users/$userId/playlist"
        emitAll(
            db.collection("users").document(userId).collection("playlist")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLikedIds(userId: String): Flow<Set<String>> = flow {
        val path = "users/$userId/likes"
        emitAll(
            db.collection("users").document(userId).collection("likes")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeIsFollowing(userId: String): Flow<Boolean> = flow {
        val path = "followers/$userId"
        emitAll(
            db.collection("followers").document(userId)
                .snapshots()
                .map { snapshot -> snapshot.exists() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeFollowerCount(): Flow<Long> = flow {
        val uid = requireUserId()
        val path = "blogStats/main"
        emitAll(
            db.collection("blogStats").document("main")
                .snapshots()
                .map { snapshot -> (snapshot.getLong("followerCount") ?: 0L).coerceAtLeast(0L) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeComments(trackId: String): Flow<List<TrackComment>> = flow {
        val uid = requireUserId()
        val path = "tracks/$trackId/comments"
        emitAll(
            db.collection("tracks").document(trackId).collection("comments")
                .whereEqualTo("visibility", "published")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TrackComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeArtistProfile(userId: String): Flow<ArtistProfile?> = flow {
        val path = "artistProfiles/$userId"
        emitAll(
            db.collection("artistProfiles").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(ArtistProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeArtistDirectory(): Flow<List<ArtistProfile>> = flow {
        val uid = requireUserId()
        val path = "artistProfiles"
        emitAll(
            db.collection(path)
                .whereEqualTo("accountType", "artist")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ArtistProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.artistName.lowercase() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveArtistProfile(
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
    ): Result<Unit> {
        var path = "artistProfiles/self"
        return try {
            val uid = requireUserId()
            val cleanName = artistName.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 100) {
                "Artist name must be between 1 and 100 characters."
            }
            val cleanType = if (accountType == "listener") "listener" else "artist"
            val cleanGenre = primaryGenre.trim().ifBlank { "Afrobeats" }.take(40)
            val cleanBio = bio?.trim()?.takeIf { it.isNotEmpty() }?.take(300)
            val cleanLocation = location?.trim()?.takeIf { it.isNotEmpty() }?.take(80)
            val cleanSocial = socialLink?.trim()?.takeIf { it.isNotEmpty() }?.take(200)

            val resolvedAvatar: String? = when {
                clearAvatar -> null
                avatarUri != null -> AudioFileHelper.compressCoverToDataUri(context, avatarUri).getOrThrow()
                else -> existingAvatarUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(350_000)
            }

            val docRef = db.collection("artistProfiles").document(uid)
            path = docRef.path
            val snapshot = docRef.get().await()

            if (!snapshot.exists()) {
                val createMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "artistName" to cleanName,
                    "accountType" to cleanType,
                    "primaryGenre" to cleanGenre,
                    "bio" to cleanBio,
                    "location" to cleanLocation,
                    "avatarUrl" to resolvedAvatar,
                    "socialLink" to cleanSocial,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createMap).await()
            } else {
                val updateMap = mapOf<String, Any>(
                    "artistName" to cleanName,
                    "accountType" to cleanType,
                    "primaryGenre" to cleanGenre,
                    "bio" to (cleanBio ?: FieldValue.delete()),
                    "location" to (cleanLocation ?: FieldValue.delete()),
                    "avatarUrl" to (resolvedAvatar ?: FieldValue.delete()),
                    "socialLink" to (cleanSocial ?: FieldValue.delete()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserSettings(userId: String): Flow<UserSettings> = flow {
        val path = "users/$userId/settings/preferences"
        emitAll(
            db.collection("users").document(userId)
                .collection("settings").document("preferences")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: UserSettings(userId = userId)
                    } else {
                        UserSettings(userId = userId)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveUserSettings(
        autoPlayNext: Boolean,
        highQualityAudio: Boolean,
        showTrackNotes: Boolean,
        defaultSpeed: Double,
        payoutMobileNumber: String?
    ): Result<Unit> {
        var path = "users/self/settings/preferences"
        return try {
            val uid = requireUserId()
            val boundedSpeed = defaultSpeed.coerceIn(0.5, 2.0)
            val cleanPhone = payoutMobileNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(30)

            val docRef = db.collection("users").document(uid)
                .collection("settings").document("preferences")
            path = docRef.path
            val snapshot = docRef.get().await()

            if (!snapshot.exists()) {
                val createMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "autoPlayNext" to autoPlayNext,
                    "highQualityAudio" to highQualityAudio,
                    "showTrackNotes" to showTrackNotes,
                    "defaultSpeed" to boundedSpeed,
                    "payoutMobileNumber" to cleanPhone,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createMap).await()
            } else {
                val updateMap = mapOf<String, Any>(
                    "autoPlayNext" to autoPlayNext,
                    "highQualityAudio" to highQualityAudio,
                    "showTrackNotes" to showTrackNotes,
                    "defaultSpeed" to boundedSpeed,
                    "payoutMobileNumber" to (cleanPhone ?: FieldValue.delete()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(currentlyFollowing: Boolean): Result<Unit> {
        var path = "blogStats/main"
        return try {
            val uid = requireUserId()
            val followerRef = db.collection("followers").document(uid)
            val statsRef = db.collection("blogStats").document("main")
            path = statsRef.path

            val statsSnapshot = statsRef.get().await()
            val batch = db.batch()
            if (currentlyFollowing) {
                batch.delete(followerRef)
                if (statsSnapshot.exists()) {
                    batch.update(
                        statsRef,
                        mapOf(
                            "followerCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else {
                batch.set(
                    followerRef,
                    mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                if (!statsSnapshot.exists()) {
                    batch.set(
                        statsRef,
                        mapOf(
                            "followerCount" to 1L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.update(
                        statsRef,
                        mapOf(
                            "followerCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePlaylist(trackId: String, currentlyInPlaylist: Boolean): Result<Unit> {
        var path = "users/unknown/playlist/$trackId"
        return try {
            val uid = requireUserId()
            require(trackId.isNotBlank()) { "Track ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("playlist").document(trackId)
            path = docRef.path
            if (currentlyInPlaylist) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "trackId" to trackId,
                        "addedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(trackId: String, currentlyLiked: Boolean): Result<Unit> {
        var path = "users/unknown/likes/$trackId"
        return try {
            val uid = requireUserId()
            require(trackId.isNotBlank()) { "Track ID must not be blank" }
            val likeRef = db.collection("users").document(uid).collection("likes").document(trackId)
            val trackRef = db.collection("tracks").document(trackId)
            path = likeRef.path

            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                batch.update(
                    trackRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "trackId" to trackId,
                        "likedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    trackRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementPlayCount(trackId: String): Result<Unit> {
        val path = "tracks/$trackId"
        return try {
            requireUserId()
            require(trackId.isNotBlank()) { "Track ID must not be blank" }
            db.collection("tracks").document(trackId)
                .update(
                    mapOf(
                        "playsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun postComment(trackId: String, authorName: String, text: String): Result<Unit> {
        var path = "tracks/$trackId/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim()
            require(cleanText.isNotEmpty() && cleanText.length <= 500) {
                "Comment must be between 1 and 500 characters."
            }
            val cleanAuthor = authorName.trim().ifBlank { "Listener" }.take(60)
            val trackRef = db.collection("tracks").document(trackId)
            val commentRef = trackRef.collection("comments").document()
            path = commentRef.path

            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "trackId" to trackId,
                    "userId" to uid,
                    "authorName" to cleanAuthor,
                    "text" to cleanText,
                    "visibility" to "published",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                trackRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(trackId: String, commentId: String): Result<Unit> {
        val path = "tracks/$trackId/comments/$commentId"
        return try {
            requireUserId()
            db.collection("tracks").document(trackId)
                .collection("comments").document(commentId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun publishTrack(
        context: Context,
        title: String,
        artist: String,
        genre: String,
        description: String?,
        coverUri: Uri?,
        audioUri: Uri?,
        audioStreamUrl: String?,
        targetArtistUserId: String? = null,
        onProgress: (Float, String) -> Unit
    ): Result<Unit> {
        var path = "tracks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanArtist = artist.trim()
            val cleanGenre = genre.trim().ifBlank { "Afrobeats" }.take(40)
            val cleanDescription = description?.trim()?.takeIf { it.isNotEmpty() }?.take(400)
            val cleanTargetArtistId = targetArtistUserId?.trim()?.takeIf { it.isNotEmpty() && it.length <= 128 } ?: uid
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 120) {
                "Song title must be between 1 and 120 characters."
            }
            require(cleanArtist.isNotEmpty() && cleanArtist.length <= 100) {
                "Artist name must be between 1 and 100 characters."
            }

            onProgress(0.1f, "Preparing album cover...")
            val encodedCover: String? = if (coverUri != null) {
                AudioFileHelper.compressCoverToDataUri(context, coverUri).getOrThrow()
            } else {
                null
            }

            val cleanUrl = audioStreamUrl?.trim()?.takeIf { it.isNotEmpty() }
            val trackRef = db.collection("tracks").document()
            path = trackRef.path

            if (audioUri != null) {
                onProgress(0.25f, "Inspecting audio file...")
                val audioPrep = AudioFileHelper.prepareAudioForStreamingUpload(context, audioUri).getOrThrow()
                val chunkCount = audioPrep.chunkCount

                val trackMap = mutableMapOf<String, Any?>(
                    "title" to cleanTitle,
                    "artist" to cleanArtist,
                    "genre" to cleanGenre,
                    "description" to cleanDescription,
                    "coverUrl" to encodedCover,
                    "sourceType" to "chunks",
                    "chunkCount" to chunkCount.toLong(),
                    "durationLabel" to audioPrep.durationLabel,
                    "visibility" to "published",
                    "uploadedBy" to uid,
                    "artistUserId" to cleanTargetArtistId,
                    "playsCount" to 0L,
                    "likesCount" to 0L,
                    "downloadsCount" to 0L,
                    "commentsCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }

                onProgress(0.35f, "Publishing track metadata...")
                trackRef.set(trackMap).await()

                AudioFileHelper.streamUriChunks(context, audioUri) { idx, chunkBase64 ->
                    val chunkRef = trackRef.collection("audioChunks").document("chunk_$idx")
                    chunkRef.set(
                        mapOf(
                            "chunkIndex" to idx.toLong(),
                            "dataBase64" to chunkBase64,
                            "uploadedBy" to uid,
                            "visibility" to "published",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    val pct = 0.35f + (0.65f * (idx + 1).toFloat() / chunkCount.coerceAtLeast(1).toFloat())
                    onProgress(pct.coerceIn(0.35f, 0.99f), "Uploading audio segment ${idx + 1}/$chunkCount...")
                }.getOrThrow()
            } else {
                require(!cleanUrl.isNullOrBlank() && (cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://"))) {
                    "Please pick an audio file or enter a valid HTTPS audio URL."
                }
                require(cleanUrl.length in 8..2000) { "Audio URL length is invalid." }

                val trackMap = mutableMapOf<String, Any?>(
                    "title" to cleanTitle,
                    "artist" to cleanArtist,
                    "genre" to cleanGenre,
                    "description" to cleanDescription,
                    "coverUrl" to encodedCover,
                    "audioUrl" to cleanUrl,
                    "sourceType" to "url",
                    "chunkCount" to 0L,
                    "visibility" to "published",
                    "uploadedBy" to uid,
                    "artistUserId" to cleanTargetArtistId,
                    "playsCount" to 0L,
                    "likesCount" to 0L,
                    "downloadsCount" to 0L,
                    "commentsCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }

                onProgress(0.65f, "Publishing track...")
                trackRef.set(trackMap).await()
            }

            onProgress(1f, "Published!")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTrack(trackId: String): Result<Unit> {
        val path = "tracks/$trackId"
        return try {
            requireUserId()
            val trackRef = db.collection("tracks").document(trackId)
            val chunks = trackRef.collection("audioChunks")
                .whereEqualTo("visibility", "published")
                .get()
                .await()
            chunks.documents.forEach { it.reference.delete().await() }
            trackRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun isTrackCachedOffline(context: Context, trackId: String): Boolean {
        val cachedFile = File(context.applicationContext.cacheDir, "tracks/$trackId.audio")
        return cachedFile.exists() && cachedFile.length() > 0L
    }

    suspend fun resolvePlayableAudioSource(context: Context, track: Track): Result<String> {
        return try {
            requireUserId()
            val cachedFile = File(context.applicationContext.cacheDir, "tracks/${track.id}.audio")
            if (cachedFile.exists() && cachedFile.length() > 0L) {
                return Result.success(cachedFile.absolutePath)
            }

            if (track.sourceType == "url") {
                val url = track.audioUrl?.trim()?.takeIf { it.isNotBlank() }
                    ?: error("Track audio URL is unavailable")
                return Result.success(url)
            }

            val written = cacheTrackAudioChunksToFile(context, track).getOrThrow()
            Result.success(written.absolutePath)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "tracks/${track.id}/audioChunks")
            Result.failure(e)
        }
    }

    suspend fun downloadTrackToDevice(context: Context, track: Track): Result<String> {
        val path = "tracks/${track.id}"
        return try {
            requireUserId()
            val cachedFile = File(context.applicationContext.cacheDir, "tracks/${track.id}.audio")
            val sourceFile = if (cachedFile.exists() && cachedFile.length() > 0L) {
                cachedFile
            } else if (track.sourceType == "url") {
                val url = track.audioUrl?.trim()?.takeIf { it.isNotBlank() }
                    ?: error("Track audio URL is missing")
                AudioFileHelper.downloadUrlToCacheFile(
                    context = context,
                    url = url,
                    subdir = "tracks",
                    fileName = "${track.id}.audio"
                ).getOrThrow()
            } else {
                cacheTrackAudioChunksToFile(context, track).getOrThrow()
            }

            val savedLocation = AudioFileHelper.saveAudioFileToDownloads(
                context = context,
                title = track.title,
                artist = track.artist,
                sourceFile = sourceFile
            ).getOrThrow()

            AudioFileHelper.recordDownloadedTrack(context, track.id, savedLocation)

            // Increment download counter in Firestore
            db.collection("tracks").document(track.id)
                .update(
                    mapOf(
                        "downloadsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()

            Result.success(savedLocation)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun cacheTrackAudioChunksToFile(context: Context, track: Track): Result<File> = try {
        val snapshot = db.collection("tracks").document(track.id)
            .collection("audioChunks")
            .whereEqualTo("visibility", "published")
            .get()
            .await()

        val chunks = snapshot.toObjects(
            AudioChunk::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        ).sortedBy { it.chunkIndex }

        require(chunks.isNotEmpty()) { "Audio chunks not found for this track" }
        val written = AudioFileHelper.writeChunksToCacheFile(
            context = context,
            subdir = "tracks",
            fileName = "${track.id}.audio"
        ) { writeBytes ->
            chunks.forEach { chunk ->
                val decoded = Base64.decode(chunk.dataBase64.trim(), Base64.DEFAULT)
                if (decoded.isNotEmpty()) {
                    writeBytes(decoded)
                }
            }
        }
        require(written.length() > 0L) { "Decoded audio data is empty" }
        Result.success(written)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeShortVideos(): Flow<List<ShortVideo>> = flow {
        val uid = requireUserId()
        val path = "shortVideos"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "published")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ShortVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeShortLikedIds(userId: String): Flow<Set<String>> = flow {
        val path = "users/$userId/shortLikes"
        emitAll(
            db.collection("users").document(userId).collection("shortLikes")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.map { it.id }.toSet()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeShortComments(shortId: String): Flow<List<ShortComment>> = flow {
        val uid = requireUserId()
        val path = "shortVideos/$shortId/comments"
        emitAll(
            db.collection("shortVideos").document(shortId)
                .collection("comments")
                .whereEqualTo("visibility", "published")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ShortComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun toggleShortLike(shortId: String, currentlyLiked: Boolean): Result<Unit> {
        var path = "users/unknown/shortLikes/$shortId"
        return try {
            val uid = requireUserId()
            require(shortId.isNotBlank()) { "Short video ID must not be blank" }
            val likeRef = db.collection("users").document(uid).collection("shortLikes").document(shortId)
            val shortRef = db.collection("shortVideos").document(shortId)
            path = likeRef.path

            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                batch.update(
                    shortRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "shortId" to shortId,
                        "likedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    shortRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementShortViewCount(shortId: String): Result<Unit> {
        val path = "shortVideos/$shortId"
        return try {
            requireUserId()
            require(shortId.isNotBlank()) { "Short video ID must not be blank" }
            db.collection("shortVideos").document(shortId)
                .update(
                    mapOf(
                        "viewsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun postShortComment(shortId: String, authorName: String, text: String): Result<Unit> {
        var path = "shortVideos/$shortId/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim()
            require(cleanText.isNotEmpty() && cleanText.length <= 500) {
                "Comment must be between 1 and 500 characters."
            }
            val cleanAuthor = authorName.trim().ifBlank { "Listener" }.take(60)
            val shortRef = db.collection("shortVideos").document(shortId)
            val commentRef = shortRef.collection("comments").document()
            path = commentRef.path

            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "shortId" to shortId,
                    "userId" to uid,
                    "authorName" to cleanAuthor,
                    "text" to cleanText,
                    "visibility" to "published",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                shortRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteShortComment(shortId: String, commentId: String): Result<Unit> {
        val path = "shortVideos/$shortId/comments/$commentId"
        return try {
            requireUserId()
            db.collection("shortVideos").document(shortId)
                .collection("comments").document(commentId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun publishShortVideo(
        context: Context,
        caption: String,
        creatorName: String,
        soundTitle: String?,
        originalShortId: String? = null,
        soundCreatorName: String? = null,
        soundCreatorUserId: String? = null,
        genre: String,
        videoUri: Uri?,
        videoStreamUrl: String?,
        targetArtistUserId: String? = null,
        onProgress: (Float, String) -> Unit
    ): Result<Unit> {
        var path = "shortVideos"
        return try {
            val uid = requireUserId()
            val cleanCaption = caption.trim()
            val cleanCreator = creatorName.trim()
            val cleanGenre = genre.trim().ifBlank { "Afrobeats" }.take(40)
            val cleanSound = soundTitle?.trim()?.takeIf { it.isNotEmpty() }?.take(120)
            val cleanOriginalShortId = originalShortId?.trim()?.takeIf { it.isNotEmpty() && it.length <= 128 }
            val cleanSoundCreatorName = soundCreatorName?.trim()?.takeIf { it.isNotEmpty() }?.take(100)
            val cleanSoundCreatorUserId = soundCreatorUserId?.trim()?.takeIf { it.isNotEmpty() && it.length <= 128 }
            val cleanTargetArtistId = targetArtistUserId?.trim()?.takeIf { it.isNotEmpty() && it.length <= 128 } ?: uid
            require(cleanCaption.isNotEmpty() && cleanCaption.length <= 300) {
                "Caption must be between 1 and 300 characters."
            }
            require(cleanCreator.isNotEmpty() && cleanCreator.length <= 100) {
                "Creator name must be between 1 and 100 characters."
            }

            val cleanUrl = videoStreamUrl?.trim()?.takeIf { it.isNotEmpty() }
            val shortRef = db.collection("shortVideos").document()
            path = shortRef.path

            if (videoUri != null) {
                onProgress(0.12f, "Checking 1-minute duration limit...")
                val videoPrep = AudioFileHelper.prepareShortVideoForStreamingUpload(context, videoUri).getOrThrow()
                val chunkCount = videoPrep.chunkCount

                onProgress(0.24f, "Preparing video thumbnail...")
                val thumbnailDataUri = AudioFileHelper.extractVideoThumbnailDataUri(context, videoUri)

                val shortMap = mutableMapOf<String, Any?>(
                    "caption" to cleanCaption,
                    "creatorName" to cleanCreator,
                    "soundTitle" to (cleanSound ?: "Original Sound - $cleanCreator".take(120)),
                    "originalShortId" to cleanOriginalShortId,
                    "soundCreatorName" to cleanSoundCreatorName,
                    "soundCreatorUserId" to cleanSoundCreatorUserId,
                    "genre" to cleanGenre,
                    "thumbnailUrl" to thumbnailDataUri,
                    "sourceType" to "chunks",
                    "chunkCount" to chunkCount.toLong(),
                    "durationLabel" to (videoPrep.durationLabel ?: "01:00"),
                    "visibility" to "published",
                    "uploadedBy" to uid,
                    "artistUserId" to cleanTargetArtistId,
                    "viewsCount" to 0L,
                    "likesCount" to 0L,
                    "commentsCount" to 0L,
                    "downloadsCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }

                onProgress(0.35f, "Publishing short video metadata...")
                shortRef.set(shortMap).await()

                AudioFileHelper.streamUriChunks(context, videoUri) { idx, chunkBase64 ->
                    val chunkRef = shortRef.collection("videoChunks").document("chunk_$idx")
                    chunkRef.set(
                        mapOf(
                            "chunkIndex" to idx.toLong(),
                            "dataBase64" to chunkBase64,
                            "uploadedBy" to uid,
                            "visibility" to "published",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    val pct = 0.35f + (0.65f * (idx + 1).toFloat() / chunkCount.coerceAtLeast(1).toFloat())
                    onProgress(pct.coerceIn(0.35f, 0.99f), "Uploading video segment ${idx + 1}/$chunkCount...")
                }.getOrThrow()
            } else {
                require(!cleanUrl.isNullOrBlank() && (cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://"))) {
                    "Please pick a short video or enter a valid HTTPS video URL."
                }
                require(cleanUrl.length in 8..2000) { "Video URL length is invalid." }

                val shortMap = mutableMapOf<String, Any?>(
                    "caption" to cleanCaption,
                    "creatorName" to cleanCreator,
                    "soundTitle" to (cleanSound ?: "Original Sound - $cleanCreator".take(120)),
                    "originalShortId" to cleanOriginalShortId,
                    "soundCreatorName" to cleanSoundCreatorName,
                    "soundCreatorUserId" to cleanSoundCreatorUserId,
                    "genre" to cleanGenre,
                    "videoUrl" to cleanUrl,
                    "sourceType" to "url",
                    "chunkCount" to 0L,
                    "visibility" to "published",
                    "uploadedBy" to uid,
                    "artistUserId" to cleanTargetArtistId,
                    "viewsCount" to 0L,
                    "likesCount" to 0L,
                    "commentsCount" to 0L,
                    "downloadsCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }

                onProgress(0.65f, "Publishing short video...")
                shortRef.set(shortMap).await()
            }

            onProgress(1f, "Short video published!")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteShortVideo(shortId: String): Result<Unit> {
        val path = "shortVideos/$shortId"
        return try {
            requireUserId()
            val shortRef = db.collection("shortVideos").document(shortId)
            val chunks = shortRef.collection("videoChunks")
                .whereEqualTo("visibility", "published")
                .get()
                .await()
            chunks.documents.forEach { it.reference.delete().await() }
            shortRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun resolvePlayableVideoSource(context: Context, shortVideo: ShortVideo): Result<String> {
        return try {
            requireUserId()
            val cachedFile = File(context.applicationContext.cacheDir, "shorts/${shortVideo.id}.mp4")
            if (cachedFile.exists() && cachedFile.length() > 0L) {
                return Result.success(Uri.fromFile(cachedFile).toString())
            }

            if (shortVideo.sourceType == "url") {
                val url = shortVideo.videoUrl?.trim()?.takeIf { it.isNotBlank() }
                    ?: error("Short video URL is unavailable")
                return Result.success(url)
            }

            val written = cacheShortVideoChunksToFile(context, shortVideo).getOrThrow()
            Result.success(Uri.fromFile(written).toString())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "shortVideos/${shortVideo.id}/videoChunks")
            Result.failure(e)
        }
    }

    suspend fun downloadShortVideoToDevice(context: Context, shortVideo: ShortVideo): Result<String> {
        val path = "shortVideos/${shortVideo.id}"
        return try {
            requireUserId()
            require(shortVideo.id.isNotBlank()) { "Short video ID must not be blank" }
            val cachedFile = File(context.applicationContext.cacheDir, "shorts/${shortVideo.id}.mp4")
            val sourceFile = if (cachedFile.exists() && cachedFile.length() > 0L) {
                cachedFile
            } else if (shortVideo.sourceType == "url") {
                val url = shortVideo.videoUrl?.trim()?.takeIf { it.isNotBlank() }
                    ?: error("Short video URL is unavailable")
                AudioFileHelper.downloadUrlToCacheFile(
                    context = context,
                    url = url,
                    subdir = "shorts",
                    fileName = "${shortVideo.id}.mp4"
                ).getOrThrow()
            } else {
                cacheShortVideoChunksToFile(context, shortVideo).getOrThrow()
            }

            val savedLocation = AudioFileHelper.saveShortVideoToDevice(
                context = context,
                creatorName = shortVideo.creatorName,
                caption = shortVideo.caption,
                shortId = shortVideo.id,
                sourceFile = sourceFile
            ).getOrThrow()

            AudioFileHelper.recordDownloadedShort(context, shortVideo.id, savedLocation)

            db.collection("shortVideos").document(shortVideo.id)
                .update(
                    mapOf(
                        "downloadsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()

            Result.success(savedLocation)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun cacheShortVideoChunksToFile(context: Context, shortVideo: ShortVideo): Result<File> = try {
        val snapshot = db.collection("shortVideos").document(shortVideo.id)
            .collection("videoChunks")
            .whereEqualTo("visibility", "published")
            .get()
            .await()

        val chunks = snapshot.toObjects(
            VideoChunk::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        ).sortedBy { it.chunkIndex }

        require(chunks.isNotEmpty()) { "Video segments not found for this short" }
        val written = AudioFileHelper.writeChunksToCacheFile(
            context = context,
            subdir = "shorts",
            fileName = "${shortVideo.id}.mp4"
        ) { writeBytes ->
            chunks.forEach { chunk ->
                val decoded = Base64.decode(chunk.dataBase64.trim(), Base64.DEFAULT)
                if (decoded.isNotEmpty()) {
                    writeBytes(decoded)
                }
            }
        }
        require(written.length() > 0L) { "Decoded video data is empty" }
        Result.success(written)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
