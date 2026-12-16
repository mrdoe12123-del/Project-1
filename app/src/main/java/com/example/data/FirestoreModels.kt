package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class Track(
    @DocumentId val id: String = "",
    val title: String = "",
    val artist: String = "",
    val genre: String = "Afrobeats",
    val description: String? = null,
    val coverUrl: String? = null,
    val audioUrl: String? = null,
    val sourceType: String = "url",
    val chunkCount: Long = 0L,
    val durationLabel: String? = null,
    val visibility: String = "published",
    val uploadedBy: String = "",
    val artistUserId: String? = null,
    val playsCount: Long = 0L,
    val likesCount: Long = 0L,
    val downloadsCount: Long = 0L,
    val commentsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AudioChunk(
    @DocumentId val id: String = "",
    val chunkIndex: Long = 0L,
    val dataBase64: String = "",
    val uploadedBy: String = "",
    val visibility: String = "published",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TrackComment(
    @DocumentId val id: String = "",
    val trackId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val text: String = "",
    val visibility: String = "published",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlaylistEntry(
    @DocumentId val id: String = "",
    val trackId: String = "",
    @ServerTimestamp val addedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LikeEntry(
    @DocumentId val id: String = "",
    val trackId: String = "",
    @ServerTimestamp val likedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ArtistProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val artistName: String = "",
    val accountType: String = "artist",
    val primaryGenre: String = "Afrobeats",
    val bio: String? = null,
    val location: String? = null,
    val avatarUrl: String? = null,
    val socialLink: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val autoPlayNext: Boolean = true,
    val highQualityAudio: Boolean = true,
    val showTrackNotes: Boolean = true,
    val defaultSpeed: Double = 1.0,
    val payoutMobileNumber: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShortVideo(
    @DocumentId val id: String = "",
    val caption: String = "",
    val creatorName: String = "",
    val soundTitle: String? = null,
    val originalShortId: String? = null,
    val soundCreatorName: String? = null,
    val soundCreatorUserId: String? = null,
    val genre: String = "Afrobeats",
    val thumbnailUrl: String? = null,
    val videoUrl: String? = null,
    val sourceType: String = "url",
    val chunkCount: Long = 0L,
    val durationLabel: String? = null,
    val visibility: String = "published",
    val uploadedBy: String = "",
    val artistUserId: String? = null,
    val viewsCount: Long = 0L,
    val likesCount: Long = 0L,
    val downloadsCount: Long = 0L,
    val commentsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoChunk(
    @DocumentId val id: String = "",
    val chunkIndex: Long = 0L,
    val dataBase64: String = "",
    val uploadedBy: String = "",
    val visibility: String = "published",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShortComment(
    @DocumentId val id: String = "",
    val shortId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val text: String = "",
    val visibility: String = "published",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShortLikeEntry(
    @DocumentId val id: String = "",
    val shortId: String = "",
    @ServerTimestamp val likedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
