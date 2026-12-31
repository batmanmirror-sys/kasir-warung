# Chibi Pet — Character Asset Audit

Audit date: 2026-12-31
Branch: `chibi-pet`

## Decision summary

- **Bibi (VRoid Project / pixiv)**: binary inspected from a public GitHub mirror; VRM container, humanoid rig, blend-shape groups, spring-bone extension, and embedded usage metadata were parsed from the actual GLB/VRM bytes. Strong first candidate for the first real 3D model test.
- **Momoka (Mint)**: exact candidate identity corrected. The earlier label "Pink-haired Girl — Mint" was generic; the actual model is **Momoka**, described by Mint as a pink-haired girl in a navy sailor uniform. The Mint page documents a 54-bone rig, blink, five mouth shapes, five emotions, spring bones, and MToon, plus the allowed-use restrictions. The binary itself has not yet been retrieved and parsed.
- **Neither file has been copied into the Chibi Pet Android project or tested on the target phone.** Do not list either as an integrated character yet.

## 1. Bibi — VRoid Project / pixiv

### Binary inspection

Source page: https://handy.moe/3d/bibi/
Direct page download: https://handy.moe/3d/files/bibi.vrm
Inspected public mirror: https://raw.githubusercontent.com/lumaqube/App-Avatar/main/public/avatars/bibi.vrm

The actual binary was fetched through GitHub's file API and parsed in memory. Results:

| Check | Result |
|---|---|
| Container magic | `glTF` — valid GLB/VRM container header |
| File length | 17,936,516 bytes |
| VRM format | VRM 0.x |
| glTF generator | UniGLTF-1.24 |
| Meshes / nodes / skins | 3 / 161 / 3 |
| Humanoid bone entries | 54 |
| Blend-shape groups | 15 |
| Spring-bone extension | Present (`VRM.secondaryAnimation`) |

Blend-shape group names found in the actual file:
`Neutral`, `A`, `I`, `U`, `E`, `O`, `Blink`, `Blink_L`, `Blink_R`, `Angry`, `Fun`, `Joy`, `Sorrow`, `Surprised`, `Extra`.

This gives the model the key facial channels needed for blink, vowel-based mouth movement, and several emotions. Runtime expression-name mapping still needs to be checked in Chibi Pet; the SDK may expose normalized names rather than the exact VRM 0.x group names.

### License

The model page identifies Bibi as a VRoid Project sample model under CC0 and says commercial use, modification, and redistribution are allowed without credit. pixiv's FAQ identifies the relevant β Ver AvatarSample models as CC0:
https://vroid.pixiv.help/hc/en-us/articles/4402614652569

The embedded VRM metadata independently records everyone as an allowed user, personal and corporate commercial use allowed, modification allowed, redistribution allowed, and credit unnecessary. Keep the source/provenance note with the asset even though credit is not required.

### Compatibility assessment

- Format: VRM 0.x. The current Chibi Pet dependency is AIAvatar corelib 0.1.6, whose published SDK documentation describes VRM 0.x and 1.0 loading.
- Facial features: strong; the binary contains blink, left/right blink, A/I/U/E/O, and emotion blend-shape groups.
- Secondary motion: spring-bone extension is present, suitable for testing hair/accessory sway.
- Android target: project minSdk 29 and target phone Android 12 are within the SDK's stated Android API 29+ support.
- Not yet verified: model render on the OPPO device, MToon appearance, material/texture fidelity, expression alias mapping, memory/FPS, and lifecycle behavior.

## 2. Momoka — Mint

Correct identity: **Momoka**, pink-haired girl in a navy sailor uniform.

Source page: https://mint.gg/vtuber-model-maker
Download links listed on that page:
- VRM 0.x: https://mint.gg/paper-files/dec505/momoka-vrm0.vrm
- VRM 1.0: https://mint.gg/paper-files/dec505/momoka-vrm1.vrm

### Source-documented features

Mint's page describes its finished 24 anime models as having:
- 54 humanoid bones, including fingers, toes, and eyes;
- blink / blinkLeft / blinkRight;
- five mouth shapes (aa, ih, ou, ee, oh);
- five emotions (happy, angry, sad, relaxed, surprised);
- spring bones for hair/accessories/clothing;
- MToon materials.

Mint states that both VRM 0.x and VRM 1.0 downloads are schema-checked and opened in Mint's viewer and three-vrm. This is source-page evidence, not an independent inspection of Momoka's exact binary.

### License

Mint says its 24 finished models may be streamed with, monetized, modified, and shared without credit. Its stated restrictions rule out very violent, sexual, hateful, political, and religious use. The VRM 1.0 file contains the terms in full; the VRM 0.x file points to the page because its metadata fields are more limited.

### Retrieval status

The exact download URLs were identified from the source page, but the binary downloads could not be retrieved into the working project environment during this audit. No Momoka file has been parsed or stored in the repository.

## 3. Chibi Pet Android compatibility

Project files inspected:
- `app/build.gradle.kts`: dependency `io.github.hufeiya:corelib:0.1.5`, minSdk 29, compileSdk 36 (updated in commit `dae3e61`; CI verification is pending).
- `PetOverlayService.kt`: creates `AvatarSurfaceView`, downloads a selected model via `AvatarModelCatalog`, calls `loadModelFromFile`, and enables breath/spring-bone behavior.
- `AvatarModelCatalog.kt`: registers Mint Akane, Nilla, and Bibi; Bibi's direct download endpoint is still unverified.
- `ChibiCharacterView.kt`: is a separate Canvas-drawn placeholder path for non-VRM profiles.

The current branch has now registered Bibi in `AvatarModelCatalog.kt`, added `CharacterProfile.bibi()`, and added Bibi to the temporary roster in `CharacterRepository.kt`. New installations currently select Bibi as the active temporary model. This is a code registration only: the catalog points to the handy.moe direct URL, whose reachability has not been verified, and the actual VRM binary is not stored in this repository. Therefore first launch/download can still fail until the binary is committed or its URL is independently verified.\n\nThe AIAvatar SDK's public API documents:
- VRM/GLB loading from local files;
- expression discovery and `setExpression`;
- VRMA file loading/playback;
- VRM 0.x / 1.0 rendering and MToon support.

This means the model formats are a reasonable match for the renderer already wired into the overlay. It does **not** prove the current branch builds or that either candidate renders correctly on the OPPO phone.

### Build blocker

The previous configuration used compileSdk 35 with SDK 0.1.6 / Filament 1.81. The last confirmed failing CI run (52933295903, commit `c5e8325`) failed at `:app:checkDebugAarMetadata`: Filament 1.81.0 requires compileSdk 37, but AGP 8.13.2 recommends at most API 36. The corrective patch in commit `dae3e61` changes the app to compileSdk 36 and corelib 0.1.5. The upstream AIAvatar SDK v1.3 source declares Filament 1.68.3 and compileSdk 36. The next CI run passed AAR metadata validation but exposed two app calls absent from corelib 0.1.5 (`clearModel()` and `rendererAttached`). Commit `3b8ca70` replaced model switching with SurfaceView recreation and commit `97375cb` changed renderer readiness handling to retry `loadModelFromFile()` when the controller reports `Renderer not attached`. CI for `97375cb` is currently running; no successful build or APK is confirmed yet. Resolve and verify the build-tool / compileSdk compatibility before treating any model integration as complete.

## 4. Next acceptance steps

1. Retrieve and retain the exact Momoka VRM binary, then parse its GLB header, VRM version, bones, blend shapes, spring bones, and embedded terms.
2. Store both binaries with provenance and SHA-256 checksums in an asset location that is intentionally tracked; do not add unverified binary data.
3. Add Bibi and Momoka to the model catalog only after the files are present and validated.
4. Build the Android app with the SDK version/compileSdk compatibility issue resolved.
5. Test both models on the OPPO Android 12 target: initial load, material appearance, idle breathing, spring bones, blink, each emotion, mouth visemes, screen overlay lifecycle, memory, and frame rate.
6. Only after those tests should either be marked as an integrated Chibi Pet character.

## Honest status

Bibi's actual binary structure and embedded metadata were inspected from a public mirror. Bibi is now registered in the Android catalog and temporary roster, but the actual VRM binary is not committed to the Chibi Pet repository and the configured direct download URL is not verified. Momoka is source-documented but its binary has not been retrieved. The previous compileSdk blocker is resolved at the dependency metadata stage by commit `dae3e61`. CI then exposed SDK API mismatches; those were patched in commits `3b8ca70` and `97375cb`. Latest CI run `52933975879` is still in progress at unit-test compilation; APK output has not been confirmed. The Bibi binary remains uncommitted: a 17,936,516-byte binary was inspected from a public mirror (Git blob SHA `d0bb178b8acb517d7bef936730df08cb5fbedf3e`), but transferring the 24.3 MB base64 payload into the project failed. The direct handy.moe download endpoint was identified from its download link, but external fetch attempts in this environment failed; that does not prove the endpoint itself is offline. Neither candidate has been rendered or tested on the target phone.


## 5. Update — 2026-12-31 (supersedes earlier status notes above)

- Bibi is registered in the app catalog and selected for new installations. The VRM binary itself is still downloaded from the external handy.moe endpoint; it is **not** bundled in this repository.
- The app now bundles the ChatVRM `idle_loop.vrma` animation as Base64 text at `app/src/main/assets/animations/idle_loop.vrma.b64`, then decodes it into private app storage and passes it to `AvatarController.setVrmaIdleAnimationFromFile()` after the model reaches `AvatarState.Ready`.
- The source animation was inspected from pixiv/ChatVRM. It is a GLB-based VRMC_vrm_animation asset, 157,664 bytes, one animation with 28 channels and humanoid tracks including shoulders, upper/lower arms, hands, torso, legs, neck and head. Upstream file SHA: `26b28f4e4227c48eecdd29d25e3dc6f4c6ac3844`.
- The animation source repository is MIT-licensed (Copyright (c) 2023 pixiv Inc.). Attribution and license text are recorded in the root `THIRD_PARTY_NOTICES.md`.
- The SDK idle API starts the looping idle when `setVrmaIdleAnimationFromFile()` succeeds. This should replace the default rest/T-pose with a body idle, but the visual result on the target phone is **not yet device-verified**.
- A previous fake dance that rotated/bounced the entire 3D SurfaceView was removed for the VRM path. A real dance/greeting gesture pack has not yet been integrated.
- Download progress reporting was added to the model downloader.
- SurfaceView media-overlay ordering was adjusted, but this alone is **not a verified fix** for the black background. The SDK renderer still creates an opaque UiHelper and a Skybox; a complete Filament translucent setup (UiHelper.isOpaque=false, View.BlendMode.TRANSLUCENT, no skybox, and renderer clear options with alpha) still needs an SDK-level integration and target-device validation.
- CI run `52938530168` for commit `5fae55a` completed successfully: character engine unit tests, debug APK build, and artifact upload all passed. Artifact ID `18317664798`, name `ChibiPet-debug-apk`, size 34,483,162 bytes, expires 2027-03-31.
- Successful CI confirms compilation and packaging only. It does not prove that the idle clip visibly lowers Bibi's arms or that transparency works on the OPPO device.
