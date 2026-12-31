# Chibi Pet — VRMA Asset Collection

Status: source inventory prepared; binary downloads and in-app validation are still pending.
Target format: VRMA (VRM Animation), tested against the project's chosen VRM runtime before release.

## Priority A — 3D Retarget / Quaternius CC0 pack (12 clips)
Source: https://3dretarget.com/vrma-viewer
The source page identifies the bundled samples as Quaternius CC0 conversions and provides individual downloads plus a ZIP pack. Keep the source attribution/provenance with the files.

| File | Intended use |
|---|---|
| dance.vrma | Dance |
| idle.vrma | Idle |
| crouch-idle.vrma | Rest / crouched idle (optional) |
| idle-talking.vrma | Talking body idle |
| walk.vrma | Walk |
| crouch-forward.vrma | Crouched movement (optional) |
| jog.vrma | Jog |
| sprint.vrma | Run |
| walk-formal.vrma | Alternate walk |
| jump-land.vrma | Jump / land |
| punch-jab.vrma | Action (probably not core companion behavior) |
| roll.vrma | Roll / playful action (optional) |

License note: the source page states the bundled samples are CC0. Preserve the source URL and verify the downloaded archive's included notices.

## Priority B — Shapeweld free VRMA library (30 clips)
Source: https://shapeweld.com/tools/vrm-animations
Terms: https://shapeweld.com/terms
The terms state clips may be used on any avatar in any project, commercial or non-commercial; credit is welcome, not required; resale of clips as clips is prohibited.

| Group | Clips |
|---|---|
| Idle | Idle; Happy idle; Catwalk; Arms crossed; Weight shift; Sitting idle |
| Greetings | Wave; Wave with both hands; Bow; Salute |
| Reactions | Nod yes; Shake head no; Laugh; Clap; Surprised; Facepalm; Shrug; Thinking; Happy; Bashful |
| Dance | Samba; Wave dance; Hip hop; Disco; Uprock; Breakdance |
| Moves | Walk; Sit down; Backflip; Run and flip |

Use the 30-clip library as a source pool. Select clips after checking character scale, looping, motion intensity, and fit for a small floating companion.

## Priority C — Official VRoid Project pack (7 clips)
Source/download page: https://booth.pm/ja/items/5512385
Official announcement: https://vroid.com/en/news/6HozzBIV0KkcKf9dc1fZGW

| File | Motion |
|---|---|
| VRMA_01.vrma | Show full body |
| VRMA_02.vrma | Greeting |
| VRMA_03.vrma | Peace sign |
| VRMA_04.vrma | Shoot |
| VRMA_05.vrma | Spin |
| VRMA_06.vrma | Model pose |
| VRMA_07.vrma | Squat |

Important: copyright remains with pixiv Inc. Read the included English/Japanese README and comply with its credit and redistribution restrictions before bundling or distributing. Do not treat this as CC0.

## Additional candidate — Sachi VRMA 1
Source: https://booth.pm/en/items/6412084
The creator labels this pack CC0. Archive is 56.1 MB. Inspect its contents and quality before selection; do not bundle until files and provenance have been checked.

## Chibi Pet mapping / implementation notes
- Idle: use a low-amplitude looping idle; avoid excessive movement on the overlay.
- Greeting / summoned: Wave or VRoid Greeting.
- Listening: use a calm idle/attention pose; facial gaze and listening expression are separate runtime controls.
- Talking: use idle-talking only as subtle body motion; TTS lip-sync and vowel mouth shapes must be driven by the response system, not assumed to exist in every clip.
- Happy / success: Happy idle, Laugh, Clap, Peace sign.
- Shy: Bashful (validate the clip's facial data; the Shapeweld clip terms allow use, but actual clip contents still need inspection).
- Thinking: Thinking / weight shift.
- Sleep: Sitting idle or a separately sourced sleep animation; no dedicated sleep clip confirmed in these packs.
- Walk / run: Walk / Jog / Sprint; only play when product behavior calls for movement.
- Dance: choose one or more dance clips and ensure they yield immediately to speech or user interaction.

## Acceptance checks before adding to the APK
1. Download the original archive/file and retain its README/license text.
2. Verify file type and integrity; reject HTML error pages renamed as .vrma.
3. Inspect each clip on the actual target Shiranui/temporary VRM model.
4. Confirm VRM 1.0 / runtime compatibility with the Android renderer and verify playback API.
5. Check loop seams, root/hip displacement, facing direction, clipping, and animation duration.
6. Keep expressions, blink, gaze, and TTS lip-sync as independently synchronized channels unless a clip's expression tracks are verified.
7. Record filename, source URL, creator, license, attribution requirement, and SHA-256 in the asset ledger.
8. Do not redistribute source packs or individual files unless their terms explicitly permit it.

## Current honest status
This document is a source/rights inventory only. It does not mean the binary animation files have been downloaded, validated, copied into the Android project, or played by Chibi Pet yet.
