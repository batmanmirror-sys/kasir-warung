# Temporary 3D Character Evaluation — Female Anime

Status: **Akane selected for the first visual/rendering prototype. Not yet integrated into the APK.** This is a temporary test avatar, not a replacement for the final Shiranui target.

## Selected candidate: Akane (Mint GG)

- Official source and download page: https://mint.gg/ai-3d-character-generator
- Direct VRM 1.0 download currently linked by the source page: https://mint.gg/paper-files/dec505/akane-vrm1.vrm
- Visual identity: anime fox girl, copper hair, fluffy fox tail.
- Published model data: 54 humanoid bones, blink controls, five mouth shapes, five emotions, spring bones and MToon shading.
- Published size: approximately 2.5 MB; 51,857 triangles.
- The source page states that the model may be edited, shared and used commercially without credit, with exclusions for very violent, sexual, hateful, political and religious use. Preserve the source/terms with the asset and re-check the embedded VRM license metadata after obtaining the file.

Source details: https://mint.gg/ai-3d-character-generator

## Visual acceptance gate — no repeat of the old generic placeholder

The floating avatar must be rendered from the actual selected 3D model asset. It must not silently fall back to the old procedural Canvas drawing, a flat icon, a recolored generic body, or a low-detail toy-like placeholder.

Before calling the avatar integrated, verify all of the following:
1. The actual Akane model is visible in the app at phone scale, with its anime face, copper hair, fox ears/tail and clothing intact.
2. The model rotates/poses as a 3D character; it is not a static 2D drawing.
3. Blink, all available facial expressions, and five vowel mouth shapes can be triggered.
4. Hair/tail spring motion is present or a documented equivalent is implemented.
5. The same model and renderer are used by both the character gallery and floating overlay.
6. A screenshot/video from the real OPPO CPH2477 (Android 12) confirms the appearance. CI compilation alone is not visual QA.

If the model cannot load, show an explicit loading/error state during development; do not show the old Canvas placeholder as though it were Akane.

## Android implementation constraints

The current app is native Kotlin Android. Its existing ChibiCharacterView is a procedural Canvas placeholder. The app currently has no 3D rendering dependency and no bundled VRM/GLB asset.

Google Filament is a possible Android glTF renderer, but **Filament's glTF loader is not by itself a complete VRM runtime**. VRM-specific metadata and behaviors (humanoid mapping, MToon, expressions, look-at, spring bones and license metadata) need a compatible VRM loader or a deliberate conversion/import layer. Do not assume that renaming VRM to GLB preserves these behaviors.

Implementation sequence:
1. Obtain Akane VRM 1.0 and inspect its actual embedded metadata, humanoid mapping, morph targets, spring-bone configuration, textures and license.
2. Choose and test a VRM-capable Android rendering path on a standalone prototype before wiring it into the overlay. If using Filament, explicitly implement/validate the VRM-to-renderer bridge and MToon-equivalent materials.
3. Add a shared renderer interface so the gallery and overlay display the same model and animation state.
4. Wire the existing PetResponse/response synchronization to expression, viseme and animation controls.
5. Profile memory, frame pacing, heat and battery on OPPO CPH2477 / Android 12.
6. Only then replace the Canvas placeholder in the actual floating overlay.

## Relationship to final Shiranui

Akane is only a temporary female anime model used to prove that the real 3D pipeline works. The final character remains Shiranui based on the original Onmyoji Arena design. Akane's appearance must not be recolored or relabeled as Shiranui. The final Shiranui asset must independently pass the visual identity gate in SHIRANUI_ANIMATION_SPEC.md and use legally usable source assets.

## Previous candidate

Vita (VRoid Project sample) remains an alternative if Akane's rendering or license inspection fails. Vita's exact blendshapes, spring bones, animation clips and embedded license were not verified, so it is not currently selected.
