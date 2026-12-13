# Site Policies & Onboarding Guide

NoBrowser follows a **direct-content-only** model for distraction-heavy sites: links to a specific post, video, or thread are allowed, while home feeds, search pages, profiles, and recommendation loops are blocked.

---

## Currently Restricted Sites

| Platform | Domains | Allowed (Direct Content) | Blocked (Feeds & Browsing) | In-Page Filtering (`ContentFilter`) |
| :--- | :--- | :--- | :--- | :--- |
| **Reddit** | `reddit.com`, `*.reddit.com`, `redd.it`, `*.redd.it`, `redditmedia.com`, `redditstatic.com` | `/r/{sub}/comments/{id}/...`, `/r/{sub}/s/{shareCode}`, `/comments/{id}`, `/gallery/{id}`, `/user/{u}/comments/{id}`, `redd.it/{id}`, `/media`, direct media (`i.redd.it`, `v.reddit.it`, `preview.redd.it`), and `/svc`, `/api`, `/static` | Homepage (`/`), `/r/all`, `/r/popular`, subreddit feeds (`/r/{sub}`), user profiles (`/user/{u}`, `/u/{u}`), `/explore`, `/search`, `/t/...`, `/topics/...` | Hides header home/popular/all/search links, sidebar/drawer nav, `shreddit-feed`, related-posts carousels, and footer; disables clicks on subreddit/author links |
| **YouTube** | `youtube.com`, `*.youtube.com`, `youtu.be`, `*.youtu.be`, `youtube-nocookie.com`, `*.youtube-nocookie.com` | `/watch?v={id}`, `youtu.be/{id}`, `/shorts/{id}`, `/embed/{id}`, `/live/{id}`, `/clip/{id}`, streaming/player assets (`googlevideo.com`, `ytimg.com`, `ggpht.com`, `/s`, `/yts`, `/api`, `/youtubei`) | Homepage (`/`), `/feed/...` (trending, subscriptions, library), channel pages (`/@handle`, `/channel/...`, `/c/...`), `/results` (search), `/watch` without `v` | Hides mobile bottom nav (`ytm-pivot-bar-renderer`), top logo link, and related videos (`ytm-item-section-renderer[section-identifier='related-items']`, `ytm-compact-video-renderer`, `.related-items-container`) |
| **X / Twitter** | `x.com`, `*.x.com`, `twitter.com`, `*.twitter.com`, `t.co`, `*.t.co` | `/{user}/status/{id}`, `t.co/{id}`, media (`twimg.com`), `/i/...` internal endpoints | Homepage (`/`), `/home`, `/explore`, user timelines (`/{user}`), `/search` | Hides `/home` and `/explore` nav links |
| **Hacker News** | `news.ycombinator.com`, `hackernews.com`, `*.hackernews.com`, `hn.algolia.com` | `/item?id={id}`, `/context?id={id}` on `news.ycombinator.com` or `hackernews.com` | Homepage (`/`), `/news`, `/newest`, `/front`, `/newcomments`, `/ask`, `/show`, `/jobs`, `/best`, `/from?site=...`, `/user?id=...`, `/item` without `id`, and all `hn.algolia.com` search pages | Hides top nav bar (`.pagetop`), footer links (`.yclinks`), and search form on item pages (`html[op='item']`); disables header links while keeping the submitted article link and comment collapse/parent controls clickable |

### Global Rules (All Sites)
* **Clickbait grids hidden**: CSS suppresses Taboola, Outbrain, and Zergnet containers (`div[id*='taboola']`, `div[class*='outbrain']`, `[class*='zergnet']`, `.trc_related_container`).
* **Media autoplay disabled**: `mediaPlaybackRequiresUserGesture = true`.
* **Device back button disabled**: Back presses are a no-op; use **⋮ → Close** to exit.

---

## How to Onboard a New Site Policy

Because enforcement happens both at the **Android URL boundary** and **inside the page** (for Single Page Apps and relative links), adding a new site takes four small steps:

### 1. Inspect the site's URL patterns & redirects
Before writing rules, check what URLs the site actually uses (including mobile subdomains, shortlinks, and redirects):
* What domains/subdomains serve the site? (e.g., `hackernews.com` redirects to `news.ycombinator.com`.)
* What path or query parameters identify a **single item** vs. a **feed/search/profile**?
* Are there separate media/CDN subdomains required for allowed pages to load?

### 2. Add the native URL rules in `UrlPolicy.kt`
In `app/src/main/java/com/rickgram/NoBrowser/UrlPolicy.kt`:
1. Add `is<Site>Host(host: String): Boolean` (remember to match subdomains carefully with `h == "example.com" || h.endsWith(".example.com")` so spoofed domains like `example.com.attacker.com` are not matched).
2. Add `private fun isAllowed<Site>(parsed: ParsedUrl): Boolean` returning `true` only for direct content URLs and required assets, and `false` for everything else (default-deny on restricted domains).
3. Wire both into `isRestrictedDomain`, `isAllowedUrl`, and `getDomainLabel`.

*(Note: `MainActivity.kt` already routes all incoming intents and `WebViewClient` navigations through `UrlPolicy`, so no changes to `MainActivity.kt` are needed.)*

### 3. Mirror the rules & CSS hiding in `ContentFilter.kt`
In `app/src/main/java/com/rickgram/NoBrowser/ContentFilter.kt`:
1. Add the matching host + path check inside the JavaScript `isAllowed(urlStr)` function. This stops client-side SPA routing (`history.pushState`/`replaceState`) and capture-phase clicks, and automatically disables `pointer-events` on disallowed `<a>` links on the page.
2. *(Optional)* Add CSS rules to the `css` string to hide distracting navigation bars, search inputs, or recommendation shelves on allowed item pages.

### 4. Add unit tests & rebuild
1. Add `testAllowed<Site>Urls()` and `testBlocked<Site>Urls()` (plus a domain-spoofing test case) in `app/src/test/java/com/rickgram/NoBrowser/UrlPolicyTest.kt`.
2. Run tests and build the APK:
   ```bash
   ./gradlew test assembleDebug
   ```
3. Update `README.md` and the table above.
