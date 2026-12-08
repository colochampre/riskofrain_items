# Port to 1.20.4

Objective: port the mod from 1.20.1 (Fabric + Forge) to 1.20.4 with Fabric and NeoForge.
Branch: `1.20.4` (from `1.20.1` at `33fa91d`); push, PR and the target branch are the user's decisions. Test runner: none (no unit-test harness); checks are `./gradlew build`, `:fabric:runServer` / `:neoforge:runServer` and in-game manual tests.

## Specs

User request (2026-12-08): "Hecho el merge, arrancá con el port a 1.20.4"

- S1. The mod builds for Minecraft 1.20.4 with two platforms: Fabric and NeoForge. The Forge platform is replaced by NeoForge, as in riskofrain_mobs.
- S2. Dependency versions for 1.20.4, the same as the sister mod: Architectury API 11.1.17, NeoForge 20.4.253, Fabric API 0.97.3+1.20.4, Cloth Config 13.0.138, Mod Menu 9.2.0, Parchment 1.20.4 2024.04.14, Fabric Loader 0.17.0. `mod_version` stays 2.1.0.
- S3. Same gameplay and behavior as the 1.20.1 version: item effects, the carriers API and mob item pickup, the Small Chest with its world generation, paintings, the config screen and the container support (shulker boxes, bundles, mod backpacks).
- S4. Metadata declares only 1.20.4 and the matching loader, Architectury and Cloth Config ranges, with Cloth Config required.

## Tasks

| ID | Specs | Route | Status | Evidence / commit |
|----|-------|-------|--------|-------------------|
| T1 | S1, S2, S4 | inline | done | Gradle setup: `forge/` -> `neoforge/`, versions, NeoForge metadata, per-version run dirs, biome modifier workaround (`44f7f50`). |
| T2 | S1, S3 | inline | done | Common API breaks fixed (`8f8f428`): block codec, `Properties.ofFullCopy`, `AttributeModifier.getName`. Build green. |
| T3 | S3 | inline | done | NeoForge entrypoint, events, config screen and `Capabilities.ItemHandler.ITEM` for backpacks (`44f7f50`). Mixin targets checked with javap against the 1.20.4 jar (L4). |
| T4 | S3 | inline | done | Fabric and NeoForge dedicated servers reach `Done` and stop cleanly; Small Chest, world generation and pet pickup pass on both (L5). In-game checks by the user pass on both loaders (L6). Backpack compat stays untested: no 1.20.4 backpack build at hand. |

## Log

- L1 (2026-12-08): "Hecho el merge, arrancá con el port a 1.20.4"
- L2 (2026-12-08): Build setup mirrors riskofrain_mobs `1.20.4`: `forge/` moved to `neoforge/` (`enabled_platforms = fabric,neoforge`), `mods.toml` with `type="required"` and `loaderVersion = "[2,)"` (the `forge:display_test` extension was dropped), `pack.mcmeta` format 22, no `EventBuses` on NeoForge, Mod Menu excluding `eu.pb4` (bundled in its jar), run dirs `run/<minecraft_version>` computed outside the `loom {}` block. `modLocalRuntime` of `fabric/libs` and `forge/libs` was removed: those jars are 1.20.1 builds (Alex's Mobs, Citadel, Sophisticated Backpacks, Useful Backpacks) and would not load on 1.20.4. The `libs/` folders stay git-ignored for when 1.20.4 builds are dropped in.
- L3 (2026-12-08): API breaks found, all compile-time. `BaseEntityBlock` now requires `codec()` (added `SmallChestBlock.CODEC = simpleCodec(...)`); `BlockBehaviour.Properties.copy` became `ofFullCopy`; `AttributeModifier.getName()` is gone, so the Infusion modifier check reads the name from `modifier.save().getString("Name")`; Forge `ForgeCapabilities.ITEM_HANDLER` (LazyOptional) became `Capabilities.ItemHandler.ITEM` (nullable). Nothing was dropped: the container support keeps working through the NeoForge capability. The Architectury 11 APIs used (events, networking, loot, registries, renderers, creative tab, reload listeners, AutoConfig 13) needed no change.
- L4 (2026-12-08): Mixin targets verified with javap on the 1.20.4 merged jar: `ClientLevel.removeEntity(int, RemovalReason)`, `Mob.getPickupReach/shouldDespawnInPeaceful/serverAiStep/interact/convertTo/wantsToPickUp/checkDespawn`, `EntityRenderDispatcher.render`, `EntityRenderer.shouldShowName`, `AbstractClientPlayer.getFieldOfViewModifier`, `AbstractHorse.inventory`, `ChunkMap.entityMap` and `TrackedEntity.seenBy` all exist with the same signatures. `ActuallyHurtMixin` (`LOAD` ordinal 6): in both `LivingEntity.actuallyHurt` and `Player.actuallyHurt` the seventh `fload_2` is still the `amount != 0` check. Client-only mixins cannot be exercised on a dedicated server.
- L5 (2026-12-08): User authorized the EULA for `fabric/run/1.20.4` and `neoforge/run/1.20.4`. Dedicated servers on a fresh normal world with rcon, `PETS_PICK_UP` on: Fabric and NeoForge reach `Done` (no mod errors, no mixin failure) and stop with "All dimensions are saved". `place feature riskofrain_items:small_chest` works and `data get block` shows `Price: 36` on both. A tamed wolf (Owner set) picks up a summoned crowbar on both (`riskofrain_items:CarriedItems` filled). Natural generation: after force-loading 225 chunks, the region files hold small chest blocks on both (Fabric 30 and NeoForge 42 mentions of `riskofrain_items:small_chest`, test chest included), so the Architectury biome modifier workaround (`data/architectury/neoforge/biome_modifier/impl.json`) makes `BiomeModifications` run on NeoForge. Temporary worlds, test config and `server.properties` were removed.
- L6 (2026-12-08): Changelog and README retargeted to 1.20.4 (Fabric & NeoForge) for the Unreleased entry; the 2.0.0 and 1.0 entries stay as 1.20.1 history.

## Pending

- In-game checks by the user: Small Chest rendering and payment, carried-item icons above mobs (client mixins), Goat Hoof field of view on both loaders, config screen (Mod Menu on Fabric, mods list on NeoForge), Infusion keeps working across death, and backpack counting once 1.20.4 builds of Sophisticated Backpacks (NeoForge) are available.
- L6 (2026-12-08): User in-game tests on 1.20.4: NeoForge "Todo ok!", Fabric "Todo ok en Fabric también" (Small Chest generation, rendering, payment, lid and sounds; carried-item icons; Goat Hoof field of view; config screen; Infusion across death; painting names).
