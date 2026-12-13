package com.rickgram.NoBrowser

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlPolicyTest {

    // --- Reddit Tests ---
    @Test
    fun testAllowedRedditUrls() {
        val allowed = listOf(
            "https://www.reddit.com/r/technology/comments/1e5ghij/app_name/",
            "https://www.reddit.com/r/technology/comments/1e5ghij",
            "https://reddit.com/r/news/comments/abc123/title/c12345/",
            "https://www.reddit.com/r/technology/s/9a8b7c6d5e",
            "https://redd.it/1e5ghij",
            "https://www.reddit.com/comments/1e5ghij",
            "https://www.reddit.com/gallery/1e5ghij",
            "https://www.reddit.com/user/john_doe/comments/1e5ghij/my_post",
            "https://i.redd.it/photo.png",
            "https://v.reddit.it/video123",
            "https://preview.redd.it/image.jpg",
            "https://www.redditstatic.com/icon.png",
            "https://www.reddit.com/svc/shreddit/post"
        )
        for (url in allowed) {
            assertTrue("Expected Reddit URL to be allowed: $url", UrlPolicy.isAllowedUrl(url))
        }
    }

    @Test
    fun testBlockedRedditUrls() {
        val blocked = listOf(
            "https://www.reddit.com",
            "https://www.reddit.com/",
            "https://reddit.com",
            "https://old.reddit.com/",
            "https://redd.it",
            "https://redd.it/",
            "https://www.reddit.com/r/all",
            "https://www.reddit.com/r/popular",
            "https://www.reddit.com/r/technology",
            "https://www.reddit.com/r/technology/",
            "https://www.reddit.com/r/technology/hot",
            "https://www.reddit.com/user/john_doe",
            "https://www.reddit.com/u/john_doe",
            "https://www.reddit.com/explore",
            "https://www.reddit.com/search/?q=test"
        )
        for (url in blocked) {
            assertFalse("Expected Reddit URL to be blocked: $url", UrlPolicy.isAllowedUrl(url))
        }
    }

    // --- YouTube Tests ---
    @Test
    fun testAllowedYouTubeUrls() {
        val allowed = listOf(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://m.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=42s",
            "https://youtu.be/dQw4w9WgXcQ",
            "https://www.youtube.com/shorts/abc123xyz",
            "https://m.youtube.com/shorts/abc123xyz",
            "https://www.youtube.com/embed/dQw4w9WgXcQ",
            "https://www.youtube.com/live/1234567890",
            "https://www.youtube.com/clip/Ugkx123456789",
            "https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ",
            "https://rr1---sn-abc.googlevideo.com/videoplayback?id=123",
            "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg"
        )
        for (url in allowed) {
            assertTrue("Expected YouTube URL to be allowed: $url", UrlPolicy.isAllowedUrl(url))
        }
    }

    @Test
    fun testBlockedYouTubeUrls() {
        val blocked = listOf(
            "https://www.youtube.com",
            "https://www.youtube.com/",
            "https://m.youtube.com",
            "https://m.youtube.com/",
            "https://youtu.be",
            "https://youtu.be/",
            "https://www.youtube.com/feed/trending",
            "https://www.youtube.com/feed/subscriptions",
            "https://www.youtube.com/feed/library",
            "https://www.youtube.com/@mkbhd",
            "https://m.youtube.com/@veritasium",
            "https://www.youtube.com/channel/UC123456",
            "https://www.youtube.com/c/Technology",
            "https://www.youtube.com/results?search_query=android",
            "https://www.youtube.com/gaming",
            "https://www.youtube.com/music",
            "https://www.youtube.com/watch" // Missing v parameter
        )
        for (url in blocked) {
            assertFalse("Expected YouTube URL to be blocked: $url", UrlPolicy.isAllowedUrl(url))
        }
    }

    // --- X / Twitter Tests ---
    @Test
    fun testAllowedTwitterUrls() {
        val allowed = listOf(
            "https://twitter.com/jack/status/20",
            "https://x.com/elonmusk/status/1234567890123456789",
            "https://mobile.twitter.com/user/status/999999",
            "https://t.co/abc123xyz",
            "https://pbs.twimg.com/media/abc.jpg"
        )
        for (url in allowed) {
            assertTrue("Expected Twitter URL to be allowed: $url", UrlPolicy.isAllowedUrl(url))
        }
    }

    @Test
    fun testBlockedTwitterUrls() {
        val blocked = listOf(
            "https://x.com",
            "https://x.com/",
            "https://x.com/home",
            "https://x.com/explore",
            "https://twitter.com",
            "https://twitter.com/",
            "https://twitter.com/jack", // Profile timeline
            "https://x.com/search?q=news",
            "https://t.co",
            "https://t.co/"
        )
        for (url in blocked) {
            assertFalse("Expected Twitter URL to be blocked: $url", UrlPolicy.isAllowedUrl(url))
        }
    }

    // --- Hacker News Tests ---
    @Test
    fun testAllowedHackerNewsUrls() {
        val allowed = listOf(
            "https://news.ycombinator.com/item?id=12345",
            "https://news.ycombinator.com/item?id=12345#67890",
            "https://news.ycombinator.com/context?id=67890",
            "https://hackernews.com/item?id=12345",
            "https://www.hackernews.com/item?id=12345"
        )
        for (url in allowed) {
            assertTrue("Expected Hacker News URL to be allowed: $url", UrlPolicy.isAllowedUrl(url))
            assertTrue("Expected Hacker News domain to be flagged: $url", UrlPolicy.isRestrictedDomain(url))
        }
    }

    @Test
    fun testBlockedHackerNewsUrls() {
        val blocked = listOf(
            "https://news.ycombinator.com",
            "https://news.ycombinator.com/",
            "https://news.ycombinator.com/news",
            "https://news.ycombinator.com/newest",
            "https://news.ycombinator.com/front",
            "https://news.ycombinator.com/newcomments",
            "https://news.ycombinator.com/ask",
            "https://news.ycombinator.com/show",
            "https://news.ycombinator.com/jobs",
            "https://news.ycombinator.com/best",
            "https://news.ycombinator.com/from?site=github.com",
            "https://news.ycombinator.com/user?id=pg",
            "https://news.ycombinator.com/item", // Missing id parameter
            "https://hackernews.com",
            "https://hackernews.com/",
            "https://www.hackernews.com/",
            "https://hn.algolia.com/?q=android"
        )
        for (url in blocked) {
            assertFalse("Expected Hacker News URL to be blocked: $url", UrlPolicy.isAllowedUrl(url))
        }
    }

    // --- General & Utility Tests ---
    @Test
    fun testGeneralUrlsAlwaysAllowed() {
        val regularUrls = listOf(
            "https://en.wikipedia.org/wiki/Special:Random",
            "https://order.toasttab.com/online/restaurant-name",
            "https://myparkingapp.com/pay/zone123",
            "https://github.com/torvalds/linux",
            // Domain spoofing checks
            "https://notreddit.com/r/technology",
            "https://youtube.com.attacker.com/watch?v=123",
            "https://x.com.phishing.org/home",
            "https://hackernews.com.attacker.com/news"
        )
        for (url in regularUrls) {
            assertTrue("Expected regular URL to be allowed: $url", UrlPolicy.isAllowedUrl(url))
            assertFalse("Expected not to be restricted domain: $url", UrlPolicy.isRestrictedDomain(url))
        }
    }

    @Test
    fun testMalformedUrls() {
        assertFalse(UrlPolicy.isAllowedUrl(""))
        assertFalse(UrlPolicy.isAllowedUrl("not a url"))
        assertFalse(UrlPolicy.isRestrictedDomain("about:blank"))
    }
}
