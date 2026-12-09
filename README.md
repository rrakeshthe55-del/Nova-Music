# Dhun — Android music app (Kotlin + Jetpack Compose)

A Spotify/Apple-Music-style Android app with a real streaming catalog (Jamendo, Creative
Commons music), a full player, playlists, liked songs, offline downloads, synced lyrics,
endless radio and optional cloud sync.

## What works

**Core (v1.0)**
- **Home** — Featured / Popular rows plus genre rows (Chill, Electronic, Acoustic, Hip-Hop, Rock, Jazz).
- **Search** — debounced search over Jamendo, recent searches kept locally.
- **Full player** — artwork, seek slider, play/pause, next/previous, shuffle, repeat off/all/one, volume.
- **Queue** — view, jump, remove, play-next, add-to-queue.
- **Liked songs** and **playlists** — create, add, remove, delete; stored on the device.
- **Lyrics** — synced (LRC) or plain from LRCLIB, current line highlighted and auto-scrolled.
- **Background playback** — Media3 `MediaSessionService` with media notification and lock-screen controls.

**Added in v1.1**
- **Artist screen** — tap the artist name in the player: artist artwork, "Play all", their albums and all tracks.
- **Album screen** — tap the album name in the player: album artwork, track list, play all.
- **Offline downloads** — download icon in the player saves the track to app storage; downloaded tracks
  play with no network and are listed under **Library → Downloads** (with delete).
- **Endless radio** — when the queue ends, similar tracks are appended automatically; toggle with
  **Radio on/off** in the player.
- **Account & sync** — device profile (name, no password) always works. Optional cloud backup of liked
  songs + playlists through Firebase (see below).

## Setup (3 steps)

1. **Get a free Jamendo client id** — register at <https://devportal.jamendo.com>, create an app, copy the *Client ID*.
2. **Add it** — either in `gradle.properties`:
   ```
   JAMENDO_CLIENT_ID=your_client_id_here
   ```
   …or leave it empty and paste it in the app: **Home → gear icon → Settings → Save & test**.
3. **Open and run** — Android Studio (Ladybug or newer) → *Open* → this folder → Gradle sync →
   Run on a device or emulator with Android 7.0 (API 24) or higher.

If Android Studio complains that `gradle-wrapper.jar` is missing, run
`gradle wrapper --gradle-version 8.7` once in this folder, or point *Settings → Build, Execution,
Deployment → Build Tools → Gradle → Use Gradle from* at the bundled distribution.

## Build karne ke raste (sirf phone ho to)

**A. GitHub Actions se cloud build (koi PC nahi chahiye)**

1. GitHub par naya **private** repo banayein (phone browser ya GitHub app se).
2. Is folder ka content repo mein daalein. Phone se aasan tareeka: zip ko Files app se
   extract karein, phir GitHub web par **Add file → Upload files** se saari files/folders
   ek saath chunein (folder structure bana rehna chahiye).
3. Repo → **Settings → Secrets and variables → Actions → New repository secret**:
   naam `JAMENDO_CLIENT_ID`, value aapki Jamendo client id.
4. Repo → **Actions** tab → "Build APK" → **Run workflow**. ~5–8 minute mein build pura.
5. Run ke andar neeche **Artifacts → dhun-debug-apk** download karein — yehi APK phone par
   install ho jayega (install karte waqt "unknown apps" allow karna hoga).

Workflow file already included hai: `.github/workflows/build-apk.yml`.

**B. Phone par hi build — AndroidIDE app**

1. <https://androidide.com> se AndroidIDE install karein (Android 8+, 4 GB+ RAM, ~4 GB free storage).
2. App kholkar JDK 17 aur Android SDK install karne dein (khud download karta hai).
3. Project folder import karein, phir **Build → Assemble debug**.
4. APK path: `app/build/outputs/apk/debug/app-debug.apk`.

Dhyan rahe: AndroidIDE har naye AGP/Gradle combination par kaam nahi karta. Agar build tool
version ka error aaye to AGP 8.5 + Gradle 8.7 + Kotlin 2.0 wala toolchain uske liye naya ho
sakta hai — us case mein AGP 7.4 / Gradle 7.5 / Kotlin 1.8 wala variant chahiye hota hai.

## Enable cloud sync (optional)

The app builds and runs without this — Account shows "Backend: Device only" and every cloud action
explains what is missing. To turn it on:

1. Create a project at <https://console.firebase.google.com> and add an Android app with package
   name `com.dhun.music`.
2. Download `google-services.json` and put it in `app/` (next to `build.gradle.kts`).
3. Add the plugin to the build:
   - root `build.gradle.kts` plugins block:
     `id("com.google.gms.google-services") version "4.4.2" apply false`
   - `app/build.gradle.kts` plugins block: `id("com.google.gms.google-services")`
4. In the Firebase console enable **Authentication → Email/Password** and **Firestore Database**.
5. Rebuild. Account screen now shows the email/password form, plus *Backup now* and *Restore*.

Firestore rules to keep each user's backup private:

```
match /libraries/{uid} {
  allow read, write: if request.auth != null && request.auth.uid == uid;
}
```

Library JSON lives in `libraries/{uid}.library`. Downloads stay on the device only.

## Project layout

```
app/src/main/java/com/dhun/music/
  DhunApplication.kt               Application + Graph (service locator)
  MainActivity.kt                  Compose entry point
  data/model/Models.kt             Track, Playlist, LibraryState, AlbumSummary, Lyrics
  data/remote/JamendoApi.kt        Retrofit API + DTOs + mapper
  data/remote/LyricsApi.kt         LRCLIB client, LRC parser, LyricsRepository
  data/remote/Network.kt           Shared OkHttp client + Retrofit singletons
  data/local/SettingsStore.kt      Jamendo client id + recent searches
  data/local/LibraryRepository.kt  Liked songs + playlists (DataStore JSON)
  data/local/DownloadRepository.kt Offline audio files + download progress
  data/local/AccountRepository.kt  Device profile + sync actions
  data/sync/SyncBackend.kt         SyncBackend interface, LocalOnlySync, FirebaseSyncBackend
  data/repo/MusicRepository.kt     Home rows, search, similar, artist/album tracks
  playback/PlaybackService.kt      Media3 MediaSessionService
  playback/PlayerConnection.kt     MediaController, StateFlow state, radio autoplay
  playback/MediaItems.kt           Track <-> MediaItem mapping (local file or stream)
  ui/theme/                        Brand palette + typography (dark only)
  ui/components/                   Artwork, TrackRow, TrackCard, MiniPlayer, …
  ui/screens/                      Home, Search, Library, Playlist, Player, Artist, Album,
                                   Downloads, Account, Settings
  ui/nav/DhunRoot.kt               NavHost + bottom tabs + mini player
  vm/ViewModels.kt                 Home, Search, Library, Player, Settings
  vm/NewViewModels.kt              Artist, Album, Downloads, Account
```

## Brand

- Name: **Dhun**
- Night background `#0B0B12`, primary violet `#7C5CFF`, accent coral `#FF6B5B`, mint `#4ED8A0`
- Dark-only theme, 140dp artwork cards, pill buttons.

## Still open

- **Radio tuning** — `radio()` uses Jamendo `/tracks/similar`; a tag/boost based station picker would
  give more variety.
- **Download queue UI** — progress is per-track in the player; a downloads manager screen with
  pause/resume is not built.
- **Artist images** — the artist header reuses the first track's artwork (no `/artists` call).
- **Offline library cache** — Home/Search always hit the network; nothing is cached for offline browsing.

## Licensing notes

Music is streamed from Jamendo under Creative Commons licences. Jamendo's terms require showing the
artist name (the app always does) and not offering downloads where `audiodownload_allowed` is false —
the download button uses the stream URL, so keep it for personal offline listening only.
Lyrics come from LRCLIB, which needs no key.
