package com.example.data

data class ShortSoundContext(
    val soundTitle: String,
    val originalShortId: String? = null,
    val soundCreatorName: String? = null,
    val soundCreatorUserId: String? = null,
    val sourceShort: ShortVideo? = null
)

data class SoundAccountUsage(
    val accountName: String,
    val accountUserId: String,
    val videoCount: Int,
    val isOriginalCreator: Boolean,
    val sampleShort: ShortVideo
)

data class ShortSoundThread(
    val soundTitle: String,
    val originalVideo: ShortVideo,
    val useSoundVideos: List<ShortVideo>,
    val allVideos: List<ShortVideo>,
    val totalVideoCount: Int,
    val accountsUsingSound: List<SoundAccountUsage>
)

fun ShortVideo.resolvedSoundTitle(): String =
    soundTitle?.takeIf { it.isNotBlank() } ?: "Original Sound - $creatorName"

object ShortSoundGrouping {
    fun resolveRootOriginal(target: ShortVideo, allShorts: List<ShortVideo>): ShortVideo {
        val byId = allShorts.associateBy { it.id }
        var current = target
        val visited = mutableSetOf<String>()
        while (!current.originalShortId.isNullOrBlank() && visited.add(current.id)) {
            val parent = byId[current.originalShortId] ?: break
            current = parent
        }
        return current
    }

    fun buildSoundThread(activeShort: ShortVideo, allShorts: List<ShortVideo>): ShortSoundThread {
        val rootOriginal = resolveRootOriginal(activeShort, allShorts)
        val soundLabel = rootOriginal.resolvedSoundTitle()

        val useSoundVideos = allShorts
            .filter { clip ->
                if (clip.id == rootOriginal.id) return@filter false
                val clipRoot = resolveRootOriginal(clip, allShorts)
                clipRoot.id == rootOriginal.id ||
                    (clip.originalShortId.isNullOrBlank() &&
                        clip.resolvedSoundTitle().equals(soundLabel, ignoreCase = true))
            }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }

        val allVideos = listOf(rootOriginal) + useSoundVideos

        val accounts = allVideos
            .groupBy { clip ->
                val uid = clip.artistUserId?.takeIf { it.isNotBlank() } ?: clip.uploadedBy
                "${uid}::${clip.creatorName.trim().lowercase()}"
            }
            .values
            .map { clips ->
                val first = clips.first()
                val uid = first.artistUserId?.takeIf { it.isNotBlank() } ?: first.uploadedBy
                SoundAccountUsage(
                    accountName = first.creatorName,
                    accountUserId = uid,
                    videoCount = clips.size,
                    isOriginalCreator = clips.any { it.id == rootOriginal.id },
                    sampleShort = first
                )
            }
            .sortedWith(
                compareByDescending<SoundAccountUsage> { it.isOriginalCreator }
                    .thenByDescending { it.videoCount }
                    .thenBy { it.accountName.lowercase() }
            )

        return ShortSoundThread(
            soundTitle = soundLabel,
            originalVideo = rootOriginal,
            useSoundVideos = useSoundVideos,
            allVideos = allVideos,
            totalVideoCount = allVideos.size,
            accountsUsingSound = accounts
        )
    }

    /**
     * Orders Shorts so every "Use Sound" video appears directly under its original video.
     */
    fun groupShortsUnderOriginal(shorts: List<ShortVideo>): List<ShortVideo> {
        if (shorts.size <= 1) return shorts
        val byId = shorts.associateBy { it.id }
        val roots = shorts.filter { clip ->
            val parentId = clip.originalShortId
            parentId.isNullOrBlank() || byId[parentId] == null
        }
        val childrenByRoot = shorts
            .filter { clip ->
                val parentId = clip.originalShortId
                !parentId.isNullOrBlank() && byId[parentId] != null
            }
            .groupBy { clip -> resolveRootOriginal(clip, shorts).id }

        val ordered = mutableListOf<ShortVideo>()
        val emitted = mutableSetOf<String>()
        roots.forEach { root ->
            if (emitted.add(root.id)) {
                ordered.add(root)
            }
            childrenByRoot[root.id]
                .orEmpty()
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
                .forEach { remix ->
                    if (emitted.add(remix.id)) {
                        ordered.add(remix)
                    }
                }
        }
        shorts.forEach { remaining ->
            if (emitted.add(remaining.id)) {
                ordered.add(remaining)
            }
        }
        return ordered
    }
}
