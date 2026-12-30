# Shiranui Character Animation Blueprint

Status: production design specification; not a shipped character model or animation asset.

## Visual identity gate

The playable character must be recognizably based on Shiranui from Onmyoji Arena. The current procedural Canvas drawing is only a temporary technical placeholder and must not be treated as the final Shiranui design. Preserve the recognizable silhouette, face, hair arrangement, costume layers, ornaments, fan and color language from an approved reference. Do not invent game-accurate details that have not been checked against a reference.

For a distributable build, use licensed assets or an original design with permission. A personal fan prototype does not grant redistribution rights to extracted game assets.

## Target rendering approach

Use a rigged, layered 2D character as the first production milestone unless a properly authored and optimized GLB model becomes available. This is the best path to expressive face and body animation on the target Android 12 device without pretending that the current Canvas artwork is 3D.

The renderer must be replaceable so a later 3D/GLB implementation can use the same animation-state interface. Keep gallery preview and floating overlay on the same character renderer and asset package.

## Required character layers / rig

Suggested layer hierarchy (front-to-back ordering is defined by the asset author):

- root: global position, scale and orientation
- body: torso, neck, shoulders, hips
- head: head pivot, face, ears
- face: left/right eye whites, iris, pupils, eyelids, brows, mouth, blush
- hair: back hair, left/right side locks, fringe groups, individual tips
- costume: inner collar, outer kimono, obi, sleeves, skirt panels
- ornaments: hair ornaments, ribbons, jewelry
- fan: base, ribs, leaf, hand attachment
- effects: subtle foxfire / aura particles, optional and low-cost

Rig pivots should be placed at neck, shoulders, elbows, wrists, hips, knees, hair roots and fan grip. Avoid deforming the face or costume with a single full-body squash.

## Animation library

| ID | State | Duration / loop | Required motion |
|---|---|---|---|
| idle | Idle | 4–6 s loop | subtle breathing, natural blink, slight head sway, hair-tip and sleeve follow-through |
| greet | Greeting | 1.0–1.6 s | turn attention toward user, small hand/fan wave, warm smile |
| listen | Listening | held | attentive head tilt, blink, small breathing; no speaking mouth |
| talk_soft | Soft speech | driven by speech | syllable/viseme mouth changes, subtle head and hand motion |
| happy | Happy | 0.8–1.4 s | bright eyes, smile, small buoyant body motion |
| surprised | Surprised | 0.5–0.9 s | brief eye widen, recoil, then settle |
| shy | Shy | 1.0–1.8 s | softened gaze, blush, small shoulder/head movement |
| sad | Sad | 1.2–2.0 s | lowered gaze and shoulders, restrained motion |
| touch | Touch reaction | 0.5–0.9 s | localized recoil at touch point, playful expression, cooldown |
| dance | Dance | music-tempo driven | coordinated upper body, sleeves, hair and fan; return cleanly to idle |
| sleep | Sleep | loop | closed eyes, slow breathing, minimal movement |
| transition | State transition | 0.2–0.4 s | blend pose/expression without snapping |

All durations are initial authoring targets, not promises about completed assets. Animation curves should use smooth ease-in/ease-out and secondary motion; avoid constant robotic oscillation.

## Response synchronization contract

A single PetResponse event should drive all output channels so voice, face, body and action cannot contradict one another.

Fields:
- responseId: unique event identifier
- intent: greet, answer, listen, confirm, cancel, success, failure, touch, music
- text: optional spoken/display text
- emotion: neutral, happy, surprised, shy, sad, focused
- animation: animation ID
- speech: optional speech request and voice profile
- action: optional device action result
- priority: interrupt priority

Rules:
1. Listening uses the listening pose and does not animate speech.
2. Speech starts the talk state and mouth motion; speech completion returns to the emotion's resting expression.
3. Success, cancellation and failure each have distinct expression/gesture mappings.
4. A new high-priority response cancels or blends the previous response; stale callbacks with an older responseId are ignored.
5. Touch reactions have a short cooldown and do not interrupt critical confirmations.
6. Music dance is a low-priority background layer and yields to conversation or touch.
7. If TTS is unavailable, show text and animate a silent response; never leave the mouth in a talking pose.

## Acceptance criteria

- Shiranui is recognizable from the approved reference before animation polish begins.
- Idle loop has no visible jump at the loop boundary.
- Blink timing is not perfectly periodic.
- Hair, sleeves and ornaments have delayed secondary motion.
- Face states are visibly distinct at phone scale.
- Speech mouth movement is synchronized to speech lifecycle, with a non-speaking listening state.
- Touch reaction returns to idle and respects cooldown.
- Gallery and overlay render the same selected character and animation state.
- Animation is paused or reduced when not visible to protect battery.
- A low-memory fallback can reduce particles and secondary motion without changing character identity.
- Verify on OPPO CPH2477 / Android 12; CI compilation alone is not device QA.

## Implementation order

1. Obtain or author an approved Shiranui reference sheet and layered source art. Do not replace this with a generic recolor.
2. Build and validate the rig and idle / blink / greet / touch animations.
3. Implement the shared animation-state controller and response synchronization.
4. Connect the same renderer to gallery and overlay.
5. Add speech visemes, emotion set, dance and sleep.
6. Profile battery, memory and frame pacing on the target phone.
7. Consider GLB/3D only when a properly rigged, optimized and legally usable model is available.
