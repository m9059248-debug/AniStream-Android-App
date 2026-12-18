# AniStream Android App (player fix)

## What changed
- Replaced the old `video_servers` REST request with `episode_links`.
- Episode links are looked up by `anime_name` and `episode_number`.
- Reads `stream_url`, `download_url`, and `quality`; defaults language to Hindi when no language column exists.
- Plays direct MP4/HLS links with Media3 and Abyss Player links/iframe embeds inside an Android WebView.

## Expected Supabase tables

`episodes`:
- `anime_id`
- `anime_title`
- `episode_number`
- `episode_title`
- `video_url` (not required by this app's player lookup)

`episode_links`:
- `anime_name`
- `episode_number`
- `quality` (480p / 720p / 1080p)
- `stream_url` (put the episode's Abyss player URL here, e.g. `https://player.abyssplayer.com/VIDEO_ID`)
- `download_url` (optional)

The `anime_name` value in `episode_links` must exactly match the anime title used in `episodes.anime_title` / the `anime` table. Each episode must have its own Abyss URL. The example embed URL `https://player.abyssplayer.com/KBaIbIMBV` identifies one video only; do not reuse it for every episode unless it is actually the same video.

## Build APK
1. Upload the project files to the GitHub repository.
2. Open **Actions** and run **Build APK** (or push a commit).
3. Download the `AniStream-APK` artifact from the completed workflow.

## Supabase configuration
Check `Data.kt` and confirm `SUPABASE_URL` and the publishable/anon key belong to the website project. Never put a service-role key in the Android app.


## Player integration notes
- The watch screen accepts either a direct media URL or an iframe embed snippet in `stream_url` / `video_url`.
- For Abyss, save each episode's own embed URL, for example `https://player.abyssplayer.com/vlf9D04B3`, in that episode's stream link row.
- The app extracts the iframe `src` when a full `<iframe ...>` snippet is stored, then renders it in a WebView with JavaScript, DOM storage, third-party cookies and fullscreen support enabled.
- The `player.html` script file supplied separately is a loader script only; the actual per-video Abyss iframe URL is still required.
- The app cannot make one fixed embed ID play every episode. Each episode must have its own correct URL in Supabase.


## UI/player update in this revision
- Darker cinematic palette, rounded poster artwork, labeled five-item bottom navigation.
- Dedicated Movie spotlight/catalog view and title/genre/language search filters.
- Downloads tab opens Android's system downloads screen instead of showing an inert placeholder.
- Added `app/src/main/assets/abyss_player.html`, based on the supplied responsive Abyss iframe embed markup. The selected episode URL is injected at runtime.
- WebView fullscreen callback switches to landscape immersive mode and restores the previous orientation/UI flags when fullscreen exits.
- WebView is released when the player destination is disposed; Retry Player rebuilds the selected player's view.
