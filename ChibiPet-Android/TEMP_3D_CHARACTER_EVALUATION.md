# Temporary VRM Avatar Integration — Akane + Nilla

Status: **Both temporary characters are now registered in the app and the first native VRM overlay integration has been committed. Build and real-device visual validation are still pending.** Do not call this release-ready until CI and OPPO CPH2477 checks pass.

## Temporary character roster

### Akane
- Mint VRM 1.0 download: https://mint.gg/paper-files/dec505/akane-vrm1.vrm
- Visual: anime fox girl with copper hair and fluffy tail.
- Published model data: 54 humanoid bones, blinking, five mouth shapes, five emotions, spring bones and MToon.
- Published size: 2.5 MB; 51,857 triangles.

### Nilla
- Mint VRM 1.0 download: https://mint.gg/paper-files/dec505/nilla-vrm1.vrm
- Visual: anime cat girl with cream-colored hair and a large hoodie.
- Published model data: 54 humanoid bones, blinking, five mouth shapes, five emotions, spring bones and MToon.
- Published size: 2.3 MB; 44,271 triangles.

Source and terms: https://mint.gg/ai-3d-character-generator

Mint states that these avatars may be edited, shared and used commercially without credit, with exclusions for very violent, sexual, hateful, political and religious use. Preserve the source and terms with the downloaded files. Verify embedded VRM metadata when the actual file is inspected.

## Implemented in the Chibi Pet branch

- Added persistent Akane and Nilla character profiles alongside Shiranui.
- New installations select Akane by default. Existing installations add both temporary avatars; if the old Shiranui Canvas placeholder was active, migration selects Akane as the temporary companion.
- Gallery entries for Akane/Nilla are clearly marked as 3D VRM and do not draw the old Canvas character as their preview.
- Added first-run model downloads from the Mint public URLs into app-private storage, with a GLB/VRM container magic and file-size check; subsequent launches use the cached files.
- Added AIAvatar corelib 0.1.6 as the native Filament VRM renderer. The upstream SDK documents VRM 0.x/1.0 loading, MToon, spring bones, expression controls and classic Android SurfaceView support.
- The floating overlay now creates a transparent AvatarSurfaceView for Akane/Nilla. It does not substitute the old Canvas drawing if download or model loading fails.
- TTS response events are connected to the VRM expression controls at a basic level; the mouth currently uses a simple open-mouth state during speech, not phoneme-accurate lip sync.
- Switching between Akane and Nilla reuses the renderer surface and loads the selected model. Stale downloads are ignored so a slower previous download cannot replace the newly selected character.
- The Android build configuration was raised to AGP 8.13.2 / Kotlin 2.4.0 / Gradle 8.13 and minSdk 29 to consume the published renderer. The app uses compileSdk 35 (the runner's installed platform); the renderer is consumed as a prebuilt Maven AAR. The user's Android 12 device is above that minimum.

## Important limitations — not yet verified

1. **Build validation is still pending.** The first CI attempt stopped before compilation because the existing workflow pinned Gradle 8.7 while Android Gradle Plugin 8.13.2 requires Gradle 8.13. A separate SDK setup attempt also failed because Android platform 37 was not available on the runner; the app now targets the runner's Android 35 platform while consuming the prebuilt renderer AAR. The APK workflow has been updated to Gradle 8.13; a fresh test/build run is still required before treating this integration as compiling.
2. The direct Mint download URLs have not been successfully downloaded and inspected in the development environment. The app will attempt the download at runtime; verify the URLs and response on the actual device.
3. Transparent SurfaceView composition inside an Android application overlay has not been visually verified. Confirm the model appears without an opaque rectangle and that the speech bubble remains above it.
4. Akane/Nilla expression names and VRM metadata are based on the published source description. Inspect actual model metadata and test blink, happy/sad/surprised and mouth shapes.
5. The Mint model descriptions list rig, expressions and spring bones; they do not promise a complete dance animation library. Until a compatible VRMA clip is added, the current music reaction is only a gentle view sway, not a full-body choreographed dance.
6. TTS is not yet connected to syllable/viseme timing. The current open-mouth expression is a basic first pass.
7. No APK has been installed on OPPO CPH2477 / Android 12 and no screenshot/video confirms the final floating appearance. CI success alone will not count as visual acceptance.

## Rendering SDK reference

AIAvatar-SDK / corelib 0.1.6:
- Repository: https://github.com/hufeiya/AIAvatar-SDK
- License: Apache-2.0.
- Published Android API: https://github.com/hufeiya/AIAvatar-SDK#快速开始
- SDK supports VRM 0.x/1.0, Filament MToon, spring bones and expressions. Its current build requires minSdk 29, compileSdk 37, AGP 8.13+, and Kotlin 2.4+.

This is a renderer dependency only. Chibi Pet keeps its own character roster, local memories, voice settings, response/action safety rules and overlay interaction. Do not replace Chibi Pet's companion architecture with the SDK's bundled AI/chat stack.

## Final Shiranui remains the goal

Akane and Nilla are temporary companions to make the screen less empty while the production character is being prepared. They are not Shiranui and must never be relabeled or recolored as Shiranui. The final Shiranui asset must independently pass the visual identity gate in SHIRANUI_ANIMATION_SPEC.md and use legally usable source assets.
