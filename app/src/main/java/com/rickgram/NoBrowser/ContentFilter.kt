package com.rickgram.NoBrowser

import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView

object ContentFilter {

    const val JAVASCRIPT_INTERFACE_NAME = "NoBrowserBridge"

    val SCRIPT = """
        (function() {
            if (window.__noBrowserFilterInjected) {
                if (typeof window.__noBrowserScrub === 'function') {
                    window.__noBrowserScrub();
                }
                return;
            }
            window.__noBrowserFilterInjected = true;

            function isAllowed(urlStr) {
                if (!urlStr) return false;
                try {
                    var res = new URL(urlStr, window.location.href);
                    var h = res.hostname.toLowerCase();

                    // Reddit
                    var isReddit = h === "reddit.com" || h.endsWith(".reddit.com") ||
                                   h === "redd.it" || h.endsWith(".redd.it");
                    if (isReddit) {
                        if (h === "i.redd.it" || h === "v.reddit.it" ||
                            h.endsWith("redditmedia.com") || h.endsWith("redditstatic.com") ||
                            h === "gql.reddit.com" || h === "oauth.reddit.com") return true;
                        var rSegs = res.pathname.split('/').filter(Boolean);
                        if (h === "redd.it" || h.endsWith(".redd.it")) return rSegs.length >= 1;
                        if (rSegs.length === 0) return false;
                        var rf = rSegs[0].toLowerCase();
                        if (rf === "r") {
                            return rSegs.length >= 4 && (rSegs[2].toLowerCase() === "comments" || rSegs[2].toLowerCase() === "s");
                        }
                        if (rf === "comments" || rf === "gallery") return rSegs.length >= 2;
                        if (rf === "user" || rf === "u") return rSegs.length >= 4 && rSegs[2].toLowerCase() === "comments";
                        if (rf === "svc" || rf === "static" || rf === "api" || rf === "media") return true;
                        return false;
                    }

                    // YouTube
                    var isYT = h === "youtube.com" || h.endsWith(".youtube.com") ||
                               h === "youtu.be" || h.endsWith(".youtu.be");
                    if (isYT) {
                        if (h.endsWith("googlevideo.com") || h.endsWith("ytimg.com") ||
                            h.endsWith("ggpht.com") || h === "youtube.googleapis.com") return true;
                        var ytSegs = res.pathname.split('/').filter(Boolean);
                        if (h === "youtu.be" || h.endsWith(".youtu.be")) return ytSegs.length >= 1;
                        if (ytSegs.length === 0) return false;
                        var ytf = ytSegs[0].toLowerCase();
                        if (ytf === "watch") return !!res.searchParams.get("v");
                        if (ytf === "shorts" || ytf === "embed" || ytf === "live" || ytf === "clip") return ytSegs.length >= 2;
                        if (ytf === "s" || ytf === "yts" || ytf === "api" || ytf === "youtubei") return true;
                        return false;
                    }

                    // X / Twitter
                    var isTw = h === "twitter.com" || h.endsWith(".twitter.com") ||
                               h === "x.com" || h.endsWith(".x.com") ||
                               h === "t.co" || h.endsWith(".t.co");
                    if (isTw) {
                        var twSegs = res.pathname.split('/').filter(Boolean);
                        if (h === "t.co" || h.endsWith(".t.co")) return twSegs.length >= 1;
                        if (twSegs.length === 0) return false;
                        if (twSegs.length >= 3 && twSegs[1].toLowerCase() === "status") return true;
                        if (twSegs[0].toLowerCase() === "i") return true;
                        return false;
                    }

                    // Hacker News
                    var isHN = h === "news.ycombinator.com" || h === "hackernews.com" ||
                               h.endsWith(".hackernews.com") || h === "hn.algolia.com";
                    if (isHN) {
                        if (h === "hn.algolia.com") return false;
                        var hnSegs = res.pathname.split('/').filter(Boolean);
                        if (hnSegs.length === 0) return false;
                        var hnf = hnSegs[0].toLowerCase();
                        if (hnf === "item" || hnf === "context") return !!res.searchParams.get("id");
                        return false;
                    }

                    return true;
                } catch(e) {
                    return false;
                }
            }

            function notifyBlocked(url) {
                try {
                    if (window.NoBrowserBridge && window.NoBrowserBridge.onBlockedNavigation) {
                        window.NoBrowserBridge.onBlockedNavigation(url ? url.toString() : '');
                    }
                } catch (e) {}
            }

            // Hook HTML5 History API
            var origPushState = history.pushState;
            history.pushState = function(state, title, url) {
                if (url && !isAllowed(url)) {
                    notifyBlocked(url);
                    return;
                }
                return origPushState.apply(this, arguments);
            };

            var origReplaceState = history.replaceState;
            history.replaceState = function(state, title, url) {
                if (url && !isAllowed(url)) {
                    notifyBlocked(url);
                    return;
                }
                return origReplaceState.apply(this, arguments);
            };

            // Global capture-phase click interception
            document.addEventListener('click', function(e) {
                var path = e.composedPath ? e.composedPath() : [e.target];
                for (var i = 0; i < path.length; i++) {
                    var el = path[i];
                    if (!el || !el.getAttribute) continue;
                    var href = el.getAttribute('href') || el.getAttribute('data-href') || el.getAttribute('url');
                    if (href && !href.startsWith('#') && !href.startsWith('javascript:')) {
                        if (!isAllowed(href)) {
                            e.preventDefault();
                            e.stopPropagation();
                            e.stopImmediatePropagation();
                            notifyBlocked(href);
                            return false;
                        }
                    }
                }
            }, true);

            // Injected Anti-Distraction CSS
            var css = ""
                // Taboola, Outbrain, Zergnet clickbait suppression
                + "div[id*='taboola'], div[class*='outbrain'], [class*='zergnet'], .trc_related_container { display: none !important; } "
                // YouTube: hide bottom navigation bar and related items section
                + "ytm-pivot-bar-renderer, "
                + "ytm-item-section-renderer[section-identifier='related-items'], "
                + "ytm-compact-video-renderer, "
                + ".related-items-container, "
                + "a.mobile-topbar-logo, ytm-home-logo { display: none !important; } "
                + "a.mobile-topbar-logo { pointer-events: none !important; } "
                // Reddit: hide header browsing & feed recommendations
                + "header a[href='/'], header a[href^='/r/popular'], header a[href^='/r/all'], "
                + "header [data-testid='search-input'], #header-search, "
                + "shreddit-header-action-items, reddit-header-action-items, reddit-sidebar-nav, shreddit-drawer, "
                + "#more-posts-carousel, shreddit-feed, faceplate-feed, [data-testid='related-posts'], "
                + "section[aria-label*='More posts' i], section[aria-label*='Similar' i], footer, .feed-card { display: none !important; } "
                + "shreddit-post a[href^='/r/']:not([href*='/comments/']), shreddit-post a[href^='/user/'], "
                + "a[data-testid='subreddit-name'], a[data-testid='post_author_link'] { pointer-events: none !important; cursor: default !important; text-decoration: none !important; } "
                // Twitter / X: hide explore / home links
                + "nav a[href='/home'], nav a[href='/explore'], "
                // Hacker News: hide top feed nav, footer links, and search form on item pages
                + "html[op='item'] td[bgcolor='#ff6600'] .pagetop, "
                + "html[op='item'] .yclinks, "
                + "html[op='item'] form[action*='hn.algolia.com'] { display: none !important; } "
                + "html[op='item'] td[bgcolor='#ff6600'] a { pointer-events: none !important; cursor: default !important; } ";

            var style = document.createElement('style');
            style.id = 'nobrowser-anti-distraction-rules';
            style.textContent = css;
            (document.head || document.documentElement).appendChild(style);

            function scrubElement(el) {
                if (!el) return;
                try {
                    var links = el.querySelectorAll ? el.querySelectorAll('a[href]') : [];
                    for (var i = 0; i < links.length; i++) {
                        var a = links[i];
                        var h = a.getAttribute('href');
                        if (h && !h.startsWith('#') && !h.startsWith('javascript:') && !isAllowed(h)) {
                            a.style.pointerEvents = 'none';
                            a.style.cursor = 'default';
                        }
                    }
                    var all = el.querySelectorAll ? el.querySelectorAll('*') : [];
                    for (var j = 0; j < all.length; j++) {
                        if (all[j].shadowRoot) scrubElement(all[j].shadowRoot);
                    }
                } catch (e) {}
            }

            window.__noBrowserScrub = function() {
                scrubElement(document);
            };
            window.__noBrowserScrub();

            try {
                var observer = new MutationObserver(function() {
                    window.__noBrowserScrub();
                });
                observer.observe(document.body || document.documentElement, {
                    childList: true,
                    subtree: true
                });
            } catch (e) {}
        })();
    """.trimIndent()

    class JsBridge(private val onBlocked: (String) -> Unit) {
        private val handler = Handler(Looper.getMainLooper())

        @JavascriptInterface
        fun onBlockedNavigation(url: String) {
            handler.post {
                onBlocked(url)
            }
        }
    }

    fun inject(webView: WebView) {
        webView.evaluateJavascript(SCRIPT, null)
    }
}
