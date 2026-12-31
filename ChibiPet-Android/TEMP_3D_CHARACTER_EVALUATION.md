# Temporary 3D Character Evaluation — Female Anime

Status: candidate selected for a controlled prototype; not yet integrated or approved as a shipped asset.

## Selected candidate

**Vita (ヴィータ), VRoid Project sample character**
- Catalog page: https://handy.moe/3d/vita/
- Download offered by catalog: VRM 0.x, 13.5 MB.
- Visual: silver-haired anime girl, teal/navy bodysuit and long boots.
- Catalog describes a VRM humanoid skeleton and labels the model CC0.
- Do not treat the catalog label as final legal verification. Pixiv's official FAQ says VRoid sample models can have different terms and only identifies particular samples as CC0: https://vroid.pixiv.help/hc/en-us/articles/4402614652569. Before bundling or redistributing Vita, inspect the downloaded VRM's embedded license metadata and confirm the exact model's terms. Keep a copy of the license/metadata with the asset.

## Rig and animation assessment

- Humanoid rig: confirmed by the model catalog.
- Facial expression / blendshape availability on this exact Vita file: **not yet verified**.
- Spring bones for hair/clothing on this exact file: **not yet verified**.
- Embedded animation clips: **not listed / not verified**. A humanoid rig does not itself mean that idle, walk, dance, or greet clips are included.
- VRM as a format can represent humanoid pose, facial expressions and gaze; common expressions include blink, joy/sadness and A-I-U-E-O mouth shapes. This is a format capability, not proof that every expression is authored in Vita.
- VRM Animation (.vrma) can carry reusable humanoid pose and expression animation: https://vrm.dev/en/vrma/

## Android integration assessment

Current Chibi Pet app is a native Kotlin Android app. ChibiCharacterView is a custom Canvas View; app Gradle dependencies currently contain Android/Kotlin plus JUnit only. There is no 3D renderer dependency or model asset in the app.

Recommended path:
1. Keep the existing response/event interface and character selection/profile system independent of renderer.
2. Prototype the Vita VRM offline in Blender/UniVRM first; inspect humanoid bones, morph targets, spring bones, texture count/resolution, materials and embedded license metadata.
3. If the target is a GLB renderer, convert/export a GLB while preserving skinning, materials and morph targets. VRM-only metadata (humanoid mapping, expressions, look-at, spring-bone settings and license metadata) may not survive a generic conversion; record/export the required mappings separately and validate them.
4. Integrate a small GLB renderer such as Google's Filament. Filament has Android libraries and a glTF 2.0 loader, and its ModelViewer supports GLB loading: https://google.github.io/filament/ and https://github.com/google/filament/blob/main/android/samples/sample-gltf-viewer/src/main/java/com/google/android/filament/gltf/MainActivity.kt.
5. Build a renderer adapter that can be used by both the gallery and floating overlay. Prototype transparent SurfaceView/TextureView composition and overlay-window behavior before replacing Canvas.
6. Add animation playback and facial-expression mapping only after the actual exported file has passed inspection.

## Device and performance target

Target device: OPPO CPH2477, Android 12. The 13.5 MB source file size is not a runtime-memory or GPU-performance guarantee. Profile decoded textures, GPU memory, frame pacing, battery use, and overlay stability on the real device. Add lower-quality texture/material settings if necessary.

## Decision

**Vita is the first candidate to test**, not yet the final temporary character asset. It is a better visual match for the requested female anime style than generic humanoid game assets, and its VRM humanoid rig is promising. Do not commit the binary model or claim the 3D character is integrated until license metadata, rig, expressions, animation clips, GLB conversion, Android rendering and on-device performance have all been verified.

Fallback if Vita fails inspection: create a new female anime avatar in VRoid Studio and set/retain explicit usage terms during export. Official export supports VRM 0.x and 1.0; polygon/material/bone reduction settings are available: https://vroid.pixiv.help/hc/en-us/articles/15760756822297-I-want-to-learn-more-about-the-VRM-export-feature.