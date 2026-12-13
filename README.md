# NoBrowser

A stripped-down Android browser for opening direct links (menus, QR codes, shared posts) without getting pulled into feeds or distractions.

## What it does
- Opens `http`/`https` links sent from other apps immediately (`singleTask`)
- Allows direct post/video links on **Reddit**, **YouTube**, **X/Twitter**, and **Hacker News** while blocking homepages, subreddits, timelines, and search feeds (see [POLICIES.md](POLICIES.md) for the full list & how to add new sites)
- Hides YouTube related recommendations and common clickbait grids (Taboola/Outbrain/Zergnet)
- Disables autoplaying audio/video and ignores the device back button (use **⋮ → Close** to exit)

## Build & Install on Android

1. Build the debug APK:
   ```bash
   ./gradlew assembleDebug
   ```
2. Install `app/build/outputs/apk/debug/app-debug.apk` on your phone:
   - **USB (ADB):**
     ```bash
     adb install -r app/build/outputs/apk/debug/app-debug.apk
     ```
   - **Manual transfer:** Copy `app-debug.apk` to your phone (or serve over Wi-Fi with `python3 -m http.server 8000 --directory app/build/outputs/apk/debug`) and tap to install. *(If a messaging app renames it to `.bin`, rename it back to `.apk` in your phone's Files app.)*
3. Set **No Browser** as your default browser app in Android Settings if desired.

## Credits
- Original app by [rickgram](https://github.com/rickgram/NoBrowser)
- Security enhancements by [ymtezo](https://github.com/ymtezo/NoBrowser)
