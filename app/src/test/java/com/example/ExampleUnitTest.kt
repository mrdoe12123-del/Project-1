package com.example

import com.example.data.ShortVideo
import com.example.data.Track
import com.example.ui.components.SongLinkHelper
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun songAndShortLinks_useSoutheasternBlogComDomain() {
    assertEquals("southeasternblog.com", SongLinkHelper.WEB_HOST)
    assertEquals("https://southeasternblog.com", SongLinkHelper.APP_DOMAIN_URL)

    val track = Track(id = "trk_123", title = "Victory", artist = "God's plan")
    assertEquals("https://southeasternblog.com/song/trk_123", SongLinkHelper.buildSongLink(track))

    val shortVideo = ShortVideo(id = "sht_456", caption = "Studio Drop", creatorName = "Creator")
    assertEquals("https://southeasternblog.com/short/sht_456", SongLinkHelper.buildShortLink(shortVideo))
  }
}
