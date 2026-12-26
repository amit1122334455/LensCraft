# LensCraft

A lightweight, modern, all-customizable native Android camera app built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **CameraX 1.4**.

## Features

- **Clean & Modern Viewfinder** — Minimal dark UI with a slide-up tabbed control drawer (`Filters`, `Adjust`, `Frame`, `Camera`, `Output`).
- **20 Cinema LUTs & Filters + Creative Effects** — Classic, Film & LUT looks (`Original`, `Vivid`, `Warm`, `Cool`, `B&W`, `Noir`, `Fade`, `Vintage`, `Cinema`, `Pastel`, `Teal & Orange`, `Cyberpunk`, `Golden Hour`, `Moody Green`, `Kodak 400`, `Fuji Velvet`, `Tokyo Night`, `Peach Glow`, `Amber Film`, `Emerald`) with **LUT Intensity slider**, **Surprise Me!** randomizer, **Film Grain**, **Optical Vignette**, **Light Leaks** (`Sun`, `Sunset`, `Neon`, `Burn`), and **Retro Orange Film Date Stamp**.
- **Selfie Studio** — Dedicated `Selfie` tab with **Skin Smoothness**, **Radiant Glow**, **Rosy Warm Tone**, **Screen Ring Flash** (`White`, `Peach`, `Gold`, `Cool`) for low-light selfies, and **Mirror Selfie** toggle.
- **Fun Utilities** — **Spirit Horizon Level** (live accelerometer tilt line), **Burst Mode (`3×` / `5×`)**, **Before/After Compare** (press & hold eye icon), and **Haptic Shutter Feedback**.
- **Camera Controls** — Front/back switch, mirror selfie toggle, pinch-to-zoom & quick zoom pills (`1× / 2× / 3×`), tap-to-focus, aspect ratio (`Full`, `4:3`, `16:9`, `1:1`), composition grid (`Off`, `3×3`, `Golden`, `Square`, `Center`), self-timer (`Off`, `3s`, `5s`, `10s`), and flash/torch (`Off`, `Auto`, `On`, `Torch`).
- **Frames, Watermarks & Overlays** — Frames (`Clean`, `Polaroid`, `Cinema`, `Matte`, `Mint`), date/time stamp with selectable formats, watermark badge, custom caption text, 5 positions, color swatches, text size, and opacity controls.
- **Portrait Mode (up to 2× Zoom)** — Dedicated `PORTRAIT` mode with `1× / 1.5× / 2×` zoom, tap-to-move subject focus point, adjustable aperture bokeh slider (`f/1.4` – `f/8.0`), soft skin glow, and subtle optical edge vignette.
- **Photonic HDR+ Pipeline & Photographic Styles** — Filmic highlight roll-off, shadow lift, selective shadow denoising, edge-aware micro-clarity, skin-tone protected vibrance, and selectable styles (`Standard`, `Rich`, `Vibrant`, `Warm`, `Cool`).
- **0.5× Ultra-Wide + 4K 60fps Video** — Dedicated `0.5×` zoom pill (supports both logical `minZoomRatio < 1` and separate physical ultra-wide lenses via `Camera2CameraInfo`), optical **video stabilization**, and cinema-grade **`4K 60fps`** defaults (up to ~68–100 Mbps bitrate).
- **Muted Matte Editorial Theme** — Calm matte charcoal (`#0B0C0E`), frosted translucent slate pills with whisper-thin mist borders, soft faded bone-white (`#E6E3DC`) active states, warm faded stone (`#B8B1A6`) accents, and muted dusty crimson (`#D65C56`) recording tally.
- **Pro / Professional Mode** — Dedicated `PRO` mode with EV exposure slider, manual ISO (`50–3200`), Shutter Speed (`1/15–1/2000s`), White Balance presets (`AWB`, `Day`, `Cloud`, `Bulb`, `Fluor`), Manual Focus (`MF`), and a real-time luminance histogram overlay (uses Camera2Interop where supported by the sensor).
- **Video Recording (30 / 60 FPS)** — MP4 recording with selectable quality (`480p`, `720p`, `1080p`, `4K`), **60 FPS** toggle (automatically checks device sensor support), bitrate profile (`Compact`, `Standard`, `High`), audio mute/unmute, torch, and live timer.
- **In-App Gallery & Custom Export** — Browse LensCraft photos/videos saved in `Pictures/LensCraft` and `Movies/LensCraft`, pinch-to-zoom photos, play videos inline, share, delete, and re-export photos as **JPEG / PNG / WebP** with custom **quality slider** and **scale (`100%`, `75%`, `50%`)**.
- **Persistent Settings** — Your preferences are automatically saved locally via `SharedPreferences`.

## Project Structure

- `app/src/main/java/com/lenscraft/camera/model/CameraModels.kt` — State & option models
- `app/src/main/java/com/lenscraft/camera/util/FilterMatrix.kt` — Shared `ColorMatrix` generator
- `app/src/main/java/com/lenscraft/camera/util/ImageProcessor.kt` — EXIF orientation, crop, filter, frame, watermark/text baking & MediaStore export
- `app/src/main/java/com/lenscraft/camera/util/MediaRepository.kt` — MediaStore gallery loader & delete helper
- `app/src/main/java/com/lenscraft/camera/util/PrefsManager.kt` — Persistent settings
- `app/src/main/java/com/lenscraft/camera/ui/camera/` — `CameraViewModel`, `CameraScreen`, `CameraPreview`, `OverlayGraphics`, `ControlDrawer`
- `app/src/main/java/com/lenscraft/camera/ui/gallery/GalleryScreen.kt` — In-app gallery, media viewer & custom export dialog

## How to Build

### Option 1: Android Studio (Recommended)
1. Copy or open the `LensCraft` folder in **Android Studio Ladybug (2024.2+)** with JDK 17.
2. Let Gradle sync and download dependencies (AGP 8.7.2, Kotlin 2.0.21, CameraX 1.4.0, Compose BOM 2024.10.01).
3. Click **Run** to install on an Android device (API 26 / Android 8.0+).

### Option 2: GitHub Actions APK Build
A workflow is included at `.github/workflows/android-build.yml`. Push this folder to a GitHub repo and download the compiled `LensCraft-debug-apk` artifact from the **Actions** tab.
