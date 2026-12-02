# REKO8BP Aim Assist — v0.2 menu foundation

This Android project now has a simple mobile-first home menu, settings screen, and recommendation-only Mode 1 explanation. The overlay is a small status badge; it deliberately does not draw fake aiming paths.

## Current working features
- Native Android home menu and settings screen.
- Mode 1: recommendation-only concept; the player makes every shot.
- Android overlay permission flow and start/stop status badge.
- GitHub Actions workflow for a debug APK.

## Not implemented yet
Live screen capture (MediaProjection), automatic ball detection, table calibration, pocket selection, collision physics, and per-ball trajectory lines are not implemented. The app must not claim to predict shots until those parts are built and tested on real 8 Ball Pool screenshots.

## Build with GitHub Actions
1. Open the repository Actions tab.
2. Run **Build REKO8BP APK**.
3. Download the `REKO8BP-debug-apk` artifact after the workflow succeeds.
4. Extract the artifact and install `app-debug.apk` on Android.
