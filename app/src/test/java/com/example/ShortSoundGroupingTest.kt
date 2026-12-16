package com.example

import com.example.data.ShortSoundGrouping
import com.example.data.ShortVideo
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortSoundGroupingTest {

    @Test
    fun groupShortsUnderOriginal_placesRemixesDirectlyBelowOriginalAndTracksCountsAndAccounts() {
        val original = ShortVideo(
            id = "orig_1",
            caption = "Original beat drop",
            creatorName = "God's plan",
            soundTitle = "Original Sound - God's plan",
            uploadedBy = "uid_admin",
            artistUserId = "uid_admin",
            createdAt = Timestamp(1000L, 0)
        )
        val unrelated = ShortVideo(
            id = "other_1",
            caption = "Another vibe",
            creatorName = "Liberia Star",
            soundTitle = "Original Sound - Liberia Star",
            uploadedBy = "uid_star",
            artistUserId = "uid_star",
            createdAt = Timestamp(2000L, 0)
        )
        val remix1 = ShortVideo(
            id = "remix_1",
            caption = "Camera challenge 1",
            creatorName = "Monrovia Dancer",
            soundTitle = "Original Sound - God's plan",
            originalShortId = "orig_1",
            soundCreatorName = "God's plan",
            soundCreatorUserId = "uid_admin",
            uploadedBy = "uid_admin",
            artistUserId = "uid_dancer",
            createdAt = Timestamp(3000L, 0)
        )
        val remix2 = ShortVideo(
            id = "remix_2",
            caption = "Camera challenge 2",
            creatorName = "Grand Kru Vibes",
            soundTitle = "Original Sound - God's plan",
            originalShortId = "remix_1", // Chained remix resolves back to orig_1
            soundCreatorName = "God's plan",
            soundCreatorUserId = "uid_admin",
            uploadedBy = "uid_admin",
            artistUserId = "uid_grandkru",
            createdAt = Timestamp(4000L, 0)
        )

        val feedInput = listOf(remix2, remix1, unrelated, original)
        val grouped = ShortSoundGrouping.groupShortsUnderOriginal(feedInput)

        // Unrelated is newer root, then orig_1 followed immediately by remix2 and remix1
        assertEquals(listOf("other_1", "orig_1", "remix_2", "remix_1"), grouped.map { it.id })

        val thread = ShortSoundGrouping.buildSoundThread(remix2, grouped)
        assertEquals("orig_1", thread.originalVideo.id)
        assertEquals(3, thread.totalVideoCount)
        assertEquals(listOf("remix_2", "remix_1"), thread.useSoundVideos.map { it.id })
        assertEquals(3, thread.accountsUsingSound.size)
        assertTrue(thread.accountsUsingSound.any { it.accountName == "God's plan" && it.isOriginalCreator })
        assertTrue(thread.accountsUsingSound.any { it.accountName == "Monrovia Dancer" && it.videoCount == 1 })
        assertTrue(thread.accountsUsingSound.any { it.accountName == "Grand Kru Vibes" && it.videoCount == 1 })
    }
}
