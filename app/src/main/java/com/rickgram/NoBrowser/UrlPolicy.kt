package com.rickgram.NoBrowser

object UrlPolicy {

    data class ParsedUrl(
        val scheme: String,
        val host: String,
        val pathSegments: List<String>,
        val queryParams: Map<String, String>
    )

    fun parseUrl(rawUrl: String): ParsedUrl? {
        val trimmed = rawUrl.trim()
        val schemeEnd = trimmed.indexOf("://")
        if (schemeEnd == -1) return null
        val scheme = trimmed.substring(0, schemeEnd).lowercase()
        val afterScheme = trimmed.substring(schemeEnd + 3)
        val pathStart = afterScheme.indexOfAny(charArrayOf('/', '?', '#'))
        val authority = if (pathStart == -1) afterScheme else afterScheme.substring(0, pathStart)
        val host = authority.substringBefore(':').lowercase()

        val pathAndBeyond = if (pathStart == -1) "" else afterScheme.substring(pathStart)
        val pathOnly = pathAndBeyond.substringBefore('?').substringBefore('#')
        val segments = pathOnly.split('/').filter { it.isNotEmpty() }

        val queryMap = mutableMapOf<String, String>()
        if (pathAndBeyond.contains('?')) {
            val queryString = pathAndBeyond.substringAfter('?').substringBefore('#')
            for (param in queryString.split('&')) {
                val parts = param.split('=', limit = 2)
                if (parts.isNotEmpty() && parts[0].isNotEmpty()) {
                    queryMap[parts[0]] = if (parts.size > 1) parts[1] else ""
                }
            }
        }

        return ParsedUrl(scheme, host, segments, queryMap)
    }

    // --- Reddit ---
    fun isRedditHost(host: String): Boolean {
        val h = host.lowercase()
        return h == "reddit.com" || h.endsWith(".reddit.com") ||
               h == "redd.it" || h.endsWith(".redd.it") ||
               h == "redditmedia.com" || h.endsWith(".redditmedia.com") ||
               h == "redditstatic.com" || h.endsWith(".redditstatic.com")
    }

    private fun isAllowedReddit(parsed: ParsedUrl): Boolean {
        val host = parsed.host
        val segments = parsed.pathSegments

        // Media & asset subdomains
        if (host == "i.redd.it" || host == "v.reddit.it" ||
            host == "preview.redd.it" || host == "external-preview.redd.it" ||
            host.endsWith("redditmedia.com") || host.endsWith("redditstatic.com") ||
            host == "gql.reddit.com" || host == "oauth.reddit.com") {
            return true
        }

        // redd.it/<postId>
        if (host == "redd.it" || host.endsWith(".redd.it")) {
            return segments.isNotEmpty()
        }

        if (segments.isEmpty()) return false

        val first = segments[0].lowercase()
        // /r/{sub}/comments/{id}/... or /r/{sub}/s/{shareId}
        if (first == "r") {
            if (segments.size >= 4) {
                val third = segments[2].lowercase()
                return third == "comments" || third == "s"
            }
            return false
        }
        if (first == "comments" || first == "gallery") {
            return segments.size >= 2
        }
        if (first == "media") {
            return true
        }
        if (first == "user" || first == "u") {
            if (segments.size >= 4) {
                return segments[2].lowercase() == "comments"
            }
            return false
        }
        if (first in listOf("svc", "api", "static")) {
            return true
        }
        return false
    }

    // --- YouTube ---
    fun isYouTubeHost(host: String): Boolean {
        val h = host.lowercase()
        return h == "youtube.com" || h.endsWith(".youtube.com") ||
               h == "youtu.be" || h.endsWith(".youtu.be") ||
               h == "youtube-nocookie.com" || h.endsWith(".youtube-nocookie.com")
    }

    private fun isAllowedYouTube(parsed: ParsedUrl): Boolean {
        val host = parsed.host
        val segments = parsed.pathSegments

        // Streaming CDN & player assets
        if (host.endsWith("googlevideo.com") || host.endsWith("ytimg.com") ||
            host.endsWith("ggpht.com") || host == "youtube.googleapis.com") {
            return true
        }

        // youtu.be/<id>
        if (host == "youtu.be" || host.endsWith(".youtu.be")) {
            return segments.isNotEmpty()
        }

        if (segments.isEmpty()) return false

        val first = segments[0].lowercase()

        // /watch?v=<id>
        if (first == "watch") {
            val videoId = parsed.queryParams["v"]
            return !videoId.isNullOrEmpty()
        }

        // /shorts/<id>, /embed/<id>, /live/<id>, /clip/<id>
        if (first in listOf("shorts", "embed", "live", "clip")) {
            return segments.size >= 2 && segments[1].isNotEmpty()
        }

        // Player subresources & APIs
        if (first in listOf("s", "yts", "api", "youtubei", "player_api", "generate_204", "error_204")) {
            return true
        }

        return false
    }

    // --- X / Twitter ---
    fun isTwitterHost(host: String): Boolean {
        val h = host.lowercase()
        return h == "twitter.com" || h.endsWith(".twitter.com") ||
               h == "x.com" || h.endsWith(".x.com") ||
               h == "t.co" || h.endsWith(".t.co")
    }

    private fun isAllowedTwitter(parsed: ParsedUrl): Boolean {
        val host = parsed.host
        val segments = parsed.pathSegments

        // t.co/<id> shortlink
        if (host == "t.co" || host.endsWith(".t.co")) {
            return segments.isNotEmpty()
        }

        // Media CDN
        if (host.endsWith("twimg.com")) {
            return true
        }

        if (segments.isEmpty()) return false

        // /<user>/status/<id>/...
        if (segments.size >= 3 && segments[1].lowercase() == "status") {
            return segments[2].isNotEmpty()
        }

        // Internal APIs / assets
        if (segments[0].lowercase() == "i") {
            return true
        }

        return false
    }

    // --- Hacker News ---
    fun isHackerNewsHost(host: String): Boolean {
        val h = host.lowercase()
        return h == "news.ycombinator.com" ||
               h == "hackernews.com" || h.endsWith(".hackernews.com") ||
               h == "hn.algolia.com"
    }

    private fun isAllowedHackerNews(parsed: ParsedUrl): Boolean {
        val host = parsed.host
        val segments = parsed.pathSegments

        if (host == "hn.algolia.com") {
            return false
        }

        if (segments.isEmpty()) return false

        val first = segments[0].lowercase()
        // /item?id=<id> or /context?id=<id>
        if (first == "item" || first == "context") {
            val id = parsed.queryParams["id"]
            return !id.isNullOrEmpty()
        }

        return false
    }

    // --- General Validation ---
    fun isRestrictedDomain(url: String): Boolean {
        val parsed = parseUrl(url) ?: return false
        return isRedditHost(parsed.host) || isYouTubeHost(parsed.host) ||
               isTwitterHost(parsed.host) || isHackerNewsHost(parsed.host)
    }

    fun isAllowedUrl(url: String): Boolean {
        val parsed = parseUrl(url) ?: return false
        if (isRedditHost(parsed.host)) return isAllowedReddit(parsed)
        if (isYouTubeHost(parsed.host)) return isAllowedYouTube(parsed)
        if (isTwitterHost(parsed.host)) return isAllowedTwitter(parsed)
        if (isHackerNewsHost(parsed.host)) return isAllowedHackerNews(parsed)
        return true
    }

    fun getDomainLabel(url: String): String {
        val parsed = parseUrl(url) ?: return "Website"
        if (isRedditHost(parsed.host)) return "Reddit"
        if (isYouTubeHost(parsed.host)) return "YouTube"
        if (isTwitterHost(parsed.host)) return "X / Twitter"
        if (isHackerNewsHost(parsed.host)) return "Hacker News"
        return "Website"
    }

    fun getBlockedHtml(blockedUrl: String): String {
        val domain = getDomainLabel(blockedUrl)
        val safeUrl = blockedUrl
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <style>
                body {
                  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
                  background-color: #121212;
                  color: #e0e0e0;
                  margin: 0;
                  padding: 24px;
                  display: flex;
                  flex-direction: column;
                  justify-content: center;
                  align-items: center;
                  min-height: 80vh;
                  box-sizing: border-box;
                  text-align: center;
                }
                .container {
                  max-width: 440px;
                  background: #1e1e1e;
                  border: 1px solid #2d2d2d;
                  border-radius: 12px;
                  padding: 28px 20px;
                  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.4);
                }
                .icon {
                  font-size: 40px;
                  margin-bottom: 12px;
                  line-height: 1;
                }
                h2 {
                  color: #ff5252;
                  font-size: 20px;
                  margin: 0 0 12px 0;
                  font-weight: 600;
                }
                p {
                  color: #a0a0a0;
                  font-size: 14px;
                  line-height: 1.5;
                  margin: 0 0 18px 0;
                }
                .url-box {
                  background: #141414;
                  border: 1px solid #333;
                  border-radius: 6px;
                  padding: 10px 12px;
                  font-family: monospace;
                  font-size: 12px;
                  color: #bbb;
                  word-break: break-all;
                  text-align: left;
                }
              </style>
            </head>
            <body>
              <div class="container">
                <div class="icon">🚫</div>
                <h2>$domain Browsing Restricted</h2>
                <p>NoBrowser is configured to open direct links only. Browsing home feeds, exploration tabs, and timelines on $domain is restricted.</p>
                <div class="url-box">$safeUrl</div>
              </div>
            </body>
            </html>
        """.trimIndent()
    }
}
