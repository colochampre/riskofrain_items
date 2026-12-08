# Small Chest

Objective: finish the Small Chest block (backlog item 4) as a Risk of Rain style chest that spawns in the world, is paid with gold, gives one item and then works as a 27-slot storage chest.
Branch: `1.20.1-small-chest` from `1.20.1` (`479c623`). Delivery: ask-on-risk. Push, PR and merge are the user's.
Test runner: none in the project. Checks are `./gradlew build`, dedicated servers stopped through rcon, and the user's in-game test on Fabric and Forge.

## Starting point (2026-12-08)

Only the block exists: `SmallChestBlock` (facing, shape, model and texture) registered in `RoRBlocks` with its BlockItem. The block entity, its registry and `use()` are commented out and use Forge-only APIs (`ItemStackHandler`, `LazyOptional`, `NetworkHooks`); `newBlockEntity` returns null. No menu, renderer, sounds, block loot table, tool tags, recipe or world generation. A placeholder item `small_chest_item` is only the creative tab icon. `ItemUtils.getSmallChestItem()` (80% common, 20% uncommon) exists and is unused.

## Specs

User decisions (2026-12-08): Risk of Rain behavior for chests found in the world, then a vanilla-like 27-slot chest ("para que tenga una utilidad más allá de la original de RoR"); pay "hasta 0, como con los drones"; the lid stays open after the first payment "hasta que el jugador lo use, o lo recoja", then behaves like a vanilla chest lid; breaking keeps the price; 36 nuggets with the Hard surcharge; surface and caves ("Si no me convence luego, las sacamos o ajustamos"); half-buried with random tilts like the untamed Gunner Drone.

- S1 Sealed chest: a chest with a remaining price above 0 is sealed. Chests generated in the world start sealed at 36 gold nuggets, or 54 (x1.5) on Hard difficulty, decided when generated, like the drones (`AbstractDroneEntity.getInitialGoldPrice`).
- S2 Payment, as the drones (`AbstractDroneEntity.mobInteract`): each right-click with a gold item in hand consumes one (not in creative) and lowers the price by its value: nugget 1, raw gold 6, ingot 9, raw gold block 54, gold block 81. Overpaying is lost. Right-clicking a sealed chest with anything else plays the insufficient funds sound and shows a message. The remaining price shows on the action bar when the player pays or right-clicks it.
- S3 Opening: when the price reaches 0, the lid opens with an animation and a sound, and one item pops out: a random Risk of Rain item, 80% common and 20% uncommon (`ItemUtils.getSmallChestItem`), rolled at that moment (nothing is stored in advance). The lid stays open until the player first opens the chest's inventory or picks the chest up.
- S4 Storage: an open (paid) chest opens a 27-slot inventory with the vanilla chest screen. Its lid then opens and closes like a vanilla chest's (open while someone has it open, with the vanilla open and close sounds unless the mod has better ones).
- S5 Breaking: the chest can be broken with a pickaxe at any time, sealed or not. It drops itself; a sealed chest's item remembers its remaining price (and shows it in its tooltip), so placing it again gives a sealed chest at that price. Items with different remaining prices do not stack. The contents of an open chest drop like a vanilla chest's. A chest item without a price (creative tab, `/give`) places an open chest.
- S6 Half-buried pose: a chest generated in the world gets a random rotation around the vertical axis (any angle), a random tilt of up to 15 degrees on each horizontal axis, and sinks about 5 pixels into the ground (the untamed Gunner Drone uses a fixed 15 degree tilt and sinks 4.75 pixels, `GunnerDroneModel.getBuriedPosition`). The pose is stored in the chest and kept after paying, while it stays where it spawned. A chest placed by a player stands upright, facing like a vanilla chest. The collision and outline box cannot tilt: a half-buried chest uses a lower box that matches the part above the ground.
- S7 World generation: in the Overworld, on the surface of every biome except oceans and rivers, and on cave floors, both rare (about one per 32 chunks each to start; easy to tune later). The Risk of Rain items added to vanilla structure chests stay as they are.
- S8 The placeholder item `small_chest_item` goes away; the creative tab uses the chest's own item as its icon and lists it.
- S9 The changelog "Unreleased" section and the lang files (en_us, es_es, es_mx) cover the chest.

Out of scope (user, 2026-12-08): no crafting recipe, ever: chests are only found in the world (or taken from the creative tab). The large chest has no model yet and is a later task.

## Tasks

- [x] T1 S1, S8: block entity (price, pose, opened flag, 27-slot container, NBT), its type registered through Architectury in common, `newBlockEntity` and ticker wired; remove `small_chest_item` (registry, models, textures, lang, tab icon, item tags).
- [x] T2 S2, S3: payment, action bar price, insufficient funds feedback, item roll and pop-out, opening sound.
- [x] T3 S3, S4: client renderer with the lid animation (paid lid stays open, then vanilla-like), registered on both loaders; opening the 27-slot menu with the vanilla chest screen.
- [x] T4 S5: block loot table that keeps the price on the item, `mineable/pickaxe` tag, tooltip with the price, contents drop.
- [x] T5 S6: random pose at generation, rendered by the renderer, lower box for half-buried chests, upright when placed by a player.
- [x] T6 S7: configured and placed features for surface and caves, added on both loaders.
- [x] T7 S9: changelog and lang.
- [x] T8: build and both dedicated servers: build, world generation (surface and caves) and boot on Forge and Fabric (L2). Paying, opening and breaking need a player and were covered by T10 (L4).
- [x] T9: fresh review.
- [x] T10: user in-game test on Fabric and Forge (L4).

Risk: item 6 (no automated tests), plus rendering and world generation, which only the in-game test can confirm.

## Log

### L1 (2026-12-08): T1-T5 implemented, not yet run in game

Commits: `feat: pay gold to open the small chest and use it as storage`, `feat: render the small chest with an animated lid and its pose`, `feat: keep the remaining price when the small chest is broken`. `./gradlew build` passes.

What was done:
- `SmallChestBlockEntity` extends `RandomizableContainerBlockEntity` (27 slots, vanilla `ChestMenu.threeRows`, `ContainerOpenersCounter` for lid events and sounds). NBT: `Price` (only written while above 0, so a paid chest copies nothing to its item), `KeepOpen`, `Posed`/`Yaw`/`TiltX`/`TiltZ`, items. `getUpdateTag` sends price, keep-open and pose, never the inventory. Registered in `RoRBlockEntities` through Architectury and initialized from `RoRMod`.
- Payment in `pay()` (server): values nugget 1, raw gold 6, ingot 9, raw gold block 54, gold block 81; one item per click, not consumed in creative; overpaying is lost. Non-gold right click (including an empty hand): insufficient funds sound plus action bar message with the price. At 0: lid forced open (`KeepOpen`), one `ItemUtils.getSmallChestItem()` item pops out, rolled then. `startOpen` clears `KeepOpen` the first time the menu is opened.
- Block: `ENTITYBLOCK_ANIMATED`, ticker, `onRemove` drops contents, hitbox now follows the facing (before it ignored it: east/west used the north/south box) and posed chests use a box 7 px high (12 - 5).
- Renderer: draws the cuboids of `models/block/small_chest.json` by hand (`SmallChestModel` parses the JSON; the "cover" group is the lid, its rotation origin is the hinge). Deviation from the suggested `LayerDefinition`/`EntityModelLayerRegistry`: that avoids box-UV and flip conventions, keeps the Blockbench file as the only source, and needs no model layer registration. The item and particles still use the JSON block model. Registered in `SmallChestClient` (called from `RoRMod` with `EnvExecutor`) inside `ClientLifecycleEvent.CLIENT_SETUP`; the model cache is invalidated by a client reload listener and parsed lazily.
- Pose: `initWorldGenerated(RandomSource, Difficulty)` sets price 36 (54 on Hard) and a random yaw (0-360) and tilt (+-15 on x and z); the renderer sinks 5 px and pivots at the middle of the chest. Placed chests are upright and face like a vanilla chest. A chest item whose `BlockEntityTag` has the pose/price loads it as is.
- Item: `SmallChestItem` shows the remaining price in the tooltip. Loot table copies only `Price` into `BlockEntityTag`. `mineable/pickaxe` tag. `small_chest_item` removed (registry, model, texture, lang); creative tab icon and entry use the chest item. The item id is now `riskofrain_items:small_chest` (the block's own item, as before).
- Sounds: the mod has `interactive.coin.proc` and `interactive.insufficient_founds.proc` (the latter existed in `sounds.json` but was not registered; now `RoRSounds.INSUFFICIENT_FOUNDS`). No chest open/close sounds in the mod: vanilla `CHEST_OPEN`/`CHEST_CLOSE` are used.
- Lang: `item...small_chest.tooltip_price`, `message...small_chest.price`, `message...small_chest.gold_only` in en_us, es_es, es_mx; the block name is now translated in es_es and es_mx.

For T6: call `chest.initWorldGenerated(random, level.getDifficulty())` on the block entity right after placing the block (it does not sync or call `setChanged`, the chunk carries it).

For T8 and the in-game test, check:
- Lid direction: the front should rise around the back hinge; if it opens the wrong way, flip the sign in `SmallChestRenderer`. Chest faces: all four facings must match the item model; upright chests must look like the old block model.
- Texture mapping of every face (the quads follow the vanilla baker's vertex order but nothing was seen in game); lighting of a tilted chest.
- Posed chest: sunk and tilted correctly, hitbox matches roughly (it cannot follow any angle), no flicker when walking on it.
- A paid chest stays open after reloading the world (it animates open once on load) until its menu is opened or it is picked up; a chest picked up sealed keeps its price and places sealed and upright, with a paid pick-up placed as an open chest.
- Menu opens on both loaders, hoppers cannot insert into a sealed chest, contents drop on break, only a pickaxe drops the chest.
- Dedicated server: the client classes must not load (`SmallChestClient` is only reached through `EnvExecutor`).

### L2 (2026-12-08): T6 and T7 implemented, verified on dedicated servers

Commits: `feat: generate small chests on the surface and in caves`, `docs: add the small chest to the changelog and the task log`. `./gradlew build` passes.

Design:
- `SmallChestFeature` (`Feature<NoneFeatureConfiguration>`, registered in `RoRFeatures` through Architectury `DeferredRegister`): places one chest at the origin if the block is air or replaceable, has no fluid, rests on a sturdy top face that is not a log, leaves or fluid, and has no fluid on its other sides. It sets a random FACING (the renderer only uses the stored yaw) and calls `initWorldGenerated(random, level.getDifficulty())` on the block entity (`LevelAccessor.getDifficulty()` works on a `WorldGenLevel`; verified: Hard gives 54).
- JSON: `configured_feature/small_chest`, `placed_feature/small_chest_surface` (rarity_filter 32, in_square, heightmap `MOTION_BLOCKING_NO_LEAVES`, biome) and `placed_feature/small_chest_cave` (rarity_filter 2, in_square, height_range from bottom+8 to y=50, environment_scan down to a solid floor through air or cave air up to 32 blocks, random_offset y+1 because the scan returns the floor block, biome).
- Biomes: Architectury `BiomeModifications.addProperties` from `RoRFeatures.init()` (common), no per-loader code. Surface: `#minecraft:is_overworld` minus `is_ocean` and `is_river` (beaches included), step `VEGETAL_DECORATION`. Caves: all `is_overworld` biomes, step `UNDERGROUND_DECORATION`. The surface heightmap ignores leaves, and the feature rejects a log or leaf floor, so chests do not sit on trees. Works on Forge (Architectury ships its own biome modifier) and Fabric.
- Rates measured on 256 chunk samples (seed 424242): the first cave config (rarity_filter 32) gave 0 cave chests, because a random position is rarely open air. Without a rarity filter it gave about 1 per 16 chunks, so the final config uses chance 2, about 1 per 30. Fabric run, 512 chunks: 32 chests, 18 of them below y=56 (caves) and 14 on the surface (some of the chunks are ocean, where there is no surface chest). Easy to tune in the JSON.

Server results (Forge 47.4.3 and Fabric, `runServer`, rcon): the `forge/run` and `fabric/run` worlds are flat (no biome features), so a temporary normal world `worldgen_test` with seed 424242 was used (server.properties restored, the folder removed). Forced chunks 256..511 / -256..-1 and 4000..4255 / 0..255, counted and located chests with a `/clone ... filtered` bisection into a throwaway chunk (non-destructive). Chests at y 12 to 119 found, each with `Price: 36`, `Posed: 1b`, `Yaw`, `TiltX`, `TiltZ` (checked with `/data get block`); `/place feature riskofrain_items:small_chest` gives 36 on Normal and 54 on Hard on both loaders. No error from the mod in either log (other mods log their own). Test blocks removed, chunks unforced, servers stopped through rcon. A manual test chest left in the flat `forge/run/world` was removed.

Not covered by the servers (needs a player): paying, opening, breaking, rendering.

For the in-game test, also check:
- Surface chests sit on the ground, half-buried, not on trees, not in water, and appear in plains, forests, deserts, snow, mountains and beaches but not in oceans or rivers; caves chests are on cave floors and not in lava or water, and can show up under oceans.
- Frequency feels right (roughly one per 30 chunks each); retune `rarity_filter` chances in the two placed features otherwise. An existing world only gets chests in newly generated chunks.
- A tilted chest on a slope or at a block edge: the visual may float or clip (the pose does not follow the terrain); the hitbox is the lower box.
- In a cave, the chest next to a wall or low ceiling does not clip too badly.

### L3 (2026-12-08): in-game results, fixes after the first test, unlock and item sounds

In-game test so far (user): Forge and Fabric passed T10 except one bug, the lid; the fix was confirmed on Fabric.

Commits before this slice:
- `d09fe2d`: a paid upright chest's lid never closed. The block entity data packet drops an empty tag, so the client never learned `KeepOpen` was gone; `getUpdateTag` now always writes `KeepOpen`.
- `7a422a1`: the half-buried render sink goes from 5 to 4 pixels (`SINK_PIXELS`), hitbox unchanged (user request).
- `9e81634`: new setting `VANILLA_CHEST_LOOT`, default true, applied when the loot tables load; turns the Risk of Rain items in vanilla chests off.
- `5be6c66`: 12 positional stereo sounds (coin, insufficient funds, lens crit, repulsion armor plate) converted to mono with ffmpeg. Minecraft only positions and fades mono sounds; the chat sounds stay stereo.

This slice (commit `feat: add unlock, item spawn and item land sounds to the small chest`):
- 7 sounds registered in `sounds.json` and `RoRSounds` (`interactive.chest_unlock`, `interactive.item_spawn_tier1..3`, `interactive.item_land_tier1..3`), category block. Subtitles in this mod are plain strings in `sounds.json`, not lang keys, so no lang change.
- When the price reaches 0 the chest plays `chest_unlock` (no longer vanilla `CHEST_OPEN`) and the lid opens at once. The item pops `POP_DELAY_TICKS` (20) later, rolled then; the spawn sound depends on the tier from the `ItemUtils` lists (`ItemUtils.getTier`: common 1, uncommon 2, legendary 3; the legendary list is now an empty real list, the chest still never gives one).
- The countdown (`popDelay`) is saved as `PopDelay` in `saveAdditional` only: not in the loot table copy (only `Price`), not in the update tag. Chest broken during the delay: `SmallChestBlock.onRemove` calls `popPendingItem`, so the item pops at the chest. Right-clicking during the delay opens the inventory (price is 0); there is a single counter, so nothing pops twice.
- After popping, the chest follows the ItemEntity for `LAND_TRACKING_TICKS` (100): the first tick with `onGround()` it plays `item_land_tierN` at the item and stops; it also stops if the entity is removed. Server side, not persisted.
- `./gradlew build` passes.

For the in-game test, check: timing of the pop against the unlock sound (tune `POP_DELAY_TICKS`), the spawn and landing sounds for common and uncommon, breaking the chest within the second after paying (item pops, sound plays once), saving and quitting during that second (item still pops after loading), the landing sound when the item falls on a slope or is picked up before landing (no sound).
- L4 (2026-12-08) T10 and the tuning that followed, all from the user's in-game tests on Forge and Fabric, every check passed:
  - The half-buried render sink went 5, 4, then 3 pixels (`33dc600`); the posed hitbox is unchanged.
  - Some `chest_unlock` sounds were cut when opening several chests quickly: every sound in `sounds.json` (47) was `"stream": true`, and Minecraft plays at most 8 streamed sounds at once and drops the rest. All are short (longest 4.73 s), so the flag was removed (`67afcb8`). riskofrain_mobs has the same issue (backlog 3e).
  - Item icon (`f32e6c9`): inventories show the chest isometric like the vanilla chest (`gui` rotation `[30, 225, 0]`, scale 0.625 in `models/item/small_chest.json`). The creative tab icon is a stack tagged `RoRTabIcon`; the `riskofrain_items:tab_icon` item property switches it to `small_chest_tab_icon.json`, front-on with `gui_light: front`, since the side GUI light left the front face dark.
  - The inventory lid uses the shulker box open and close sounds (`0533a74`), and the lid opens to 78 degrees instead of 90 (`LID_OPEN_DEGREES`, `7f74e2a`).
  - The new `VANILLA_CHEST_LOOT` setting: with it off, the user found no Risk of Rain items in vanilla structure chests.
- L5 (2026-12-08) T9 fresh review:
  - No HIGH findings.
  - MEDIUM fixed: the feature no longer places on or under a double plant half (it left the other half floating); the model load failure is cached until the next resource reload instead of retrying and logging every frame.
  - LOW fixed: payment works from the off hand (main hand passes when only the off hand holds gold); picked (creative middle-click) chests are placed upright, without pose, held-open lid or pending pop; the loot table now has `copy_name`, so a renamed chest keeps its name when broken.
  - LOW accepted: `/clone` or structure copies during the 20-tick pop delay can pop the item twice (needs op and exact timing); spectators can open the empty read-only menu of a sealed chest.
  - Residual risks: the Forge reload listener is registered in CLIENT_SETUP; the feature order can cycle with other mods' biome modifications.
- L6 (2026-12-08) User test of the review fixes on Forge: picked chests place upright and renamed chests keep their name. Off-hand payment failed at first: the client answered SUCCESS for the main hand before checking the hands, so the off hand was never tried; the hand check now runs on both sides (`35928d5`), confirmed. Generation was too clustered at times (each chunk rolls on its own, so neighbours can both roll a chest): surface rarity 32 to 64 and cave rarity 2 to 4 (`05912d5`); the user found the new rate better. A per-region grid (one chest per NxN chunks, like structure spacing) stays as an option if clusters still bother.
