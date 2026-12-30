# Chibi Pet — Architecture and Product Plan

## Product principles
- Offline-first for character identity, collection, progression, settings, and local memories.
- Character identity is independent from the active overlay. Switching characters must never merge or erase another character's relationship history.
- Game systems use stable character IDs, not display names.
- Breeding creates a descendant and keeps both parents. Jogress creates a distinct fusion result and records both sources.
- Core systems (collection, basic breeding, Jogress, world progression, and basic customization) are not designed around paywalls.
- Sensitive device actions require explicit confirmation. Financial apps are excluded from Accessibility automation.

## Implemented foundation
- `CharacterProfile`: stable ID, name, personality, voice profile ID, life stage, generation, parent IDs, relationship score, memory summary, and base appearance colors.
- `CharacterRepository`: local persistent roster and active-character selection.
- Home screen can create and cycle between characters.
- Overlay reads the active saved profile and updates when the active character changes.
- Overlay movement is clamped to the visible display area.
- Media observer listens for active-session lifecycle changes and reads media-session metadata/playback state only; it does not capture audio or read notification text.
- Android notification access is a broad OS permission; the app's code path must remain limited to media-session state and title.

## Domain model boundaries to build next
1. **Character and appearance**
   - CharacterProfile, CharacterTrait, Ability, LifeStage, CharacterOutfit, CosmeticItem, equipped slots, saved loadouts.
   - Appearance is data-driven: hair, body palette, outfit, armor, headwear, accessories, wings, aura, and visual effects.
   - Cosmetics must not overwrite personality, lineage, or core abilities.
2. **Memory and personality**
   - Per-character memory store keyed by character ID.
   - Memory entries have timestamps, categories, and optional importance; summaries are derived and can be edited/deleted by the owner.
   - Personality/voice configuration is independent per character; TTS and speech recognition are replaceable providers.
3. **Breeding**
   - Compatibility rules, pairing record, egg, incubation/care state, hatch event, inherited traits, mutation seed, generation, and lineage.
   - Parents remain unchanged; offspring gets a new ID and references both parent IDs.
   - Add population/storage limits and user-controlled archive/delete/export.
4. **Jogress**
   - Separate fusion record and recipe resolver.
   - Fusion output gets a new ID and references both source IDs; it must not silently consume/overwrite a source character.
   - Rare outcomes are explicit data-driven recipes, not hard-coded UI behavior.
5. **World and progression**
   - Shared world state, zones, missions, inventory, resources, and unlocks.
   - Character progression remains per character; world progression remains account-wide where appropriate.
6. **AI conversation and device actions**
   - Chat interface first; provider abstraction and user-controlled API configuration.
   - Offline Android TTS as a baseline; online AI and voice costs are opt-in and budget-aware.
   - Accessibility automation uses an explicit allowlist, a hard denylist for financial apps, visible status, and confirmation for consequential actions.

## Reliability and privacy gates
- Version every persisted schema and migrate forward without deleting unknown fields or old backups.
- Keep rolling local backups before writing roster or world state.
- Add unit tests for serialization, migration, breeding inheritance, Jogress lineage, and app denylist.
- CI runs the character-engine unit tests before assembling the debug APK; passing tests and compilation still require separate physical-device QA.
- Add instrumentation/manual QA for overlay permission, notification access revocation, Android 12/Oppo background behavior, screen rotation, and Android 14+ foreground-service behavior.
- A successful CI build proves compilation and artifact creation only; it does not prove runtime behavior on a physical phone.
- Never claim to understand the content of a video or music stream from its title alone.
- Do not enable microphone/audio capture or Accessibility until the user sees and grants the relevant permission.

## Release approach
1. Stabilize data and service foundations.
2. Build character collection, customization, and independent memory.
3. Add chat and offline voice; then optional online AI.
4. Add breeding and lineage, then Jogress and recipes.
5. Add world progression and optional content.
6. Perform device QA and privacy review before any public distribution.
