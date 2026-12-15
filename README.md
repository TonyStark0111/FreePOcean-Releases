# FreePOcean — Embeds Version

Android APK · Kotlin + Jetpack Compose · Black/Purple dark theme · Fully ad-free · No login

This is the **official-embeds version without downloads**:

- Home, Sources, Search, Library bottom navigation
- Categories, channels/studios, sort pills, watch screen, related videos
- All choices are visible tappable pills — no dropdowns
- Room database: catalogue, watch history, favourites, search history, settings
- Playback uses each source site's official embed player in a WebView
- No scrapers, no catalogue auto-fetching from source sites, no direct stream extraction
- No download engine

## Catalogue

The app starts with an empty catalogue. Add videos in either way:

1. **Library → Add official embed** — paste the embed URL provided by the source site.
2. **Library → Import catalogue JSON** — import from an HTTPS URL or paste JSON.

Catalogue format (`catalogue.example.json`):

```json
{
  "videos": [
    {
      "id": "unique-id-1",
      "title": "Video title",
      "embedUrl": "https://example.com/embed/VIDEO_ID",
      "thumbnailUrl": "https://example.com/thumb.jpg",
      "source": "xHamster",
      "category": "General",
      "channel": "Studio name",
      "duration": "12:34",
      "description": "Optional description"
    }
  ]
}
```

Only add embeds you are allowed to use, and follow each source site's embed/webmaster terms.

## Build

Requirements: JDK 17, Android SDK 35.

```bash
./gradlew :app:assembleRelease
```

APK output:

```text
app/build/outputs/apk/release/app-release.apk
```

Package: `com.freepocean.app` · Version: `1.0.0` (versionCode 1) · Min Android 8.0 (API 26)

The release build currently signs with the debug key so a test APK installs.
Before a public release, add your own permanent keystore and keep using the
same key for every update, or Android will refuse to install updates over
the old version.
