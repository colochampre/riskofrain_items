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
- [ ] T6 S7: configured and placed features for surface and caves, added on both loaders.
- [ ] T7 S9: changelog and lang.
- [ ] T8: build and both dedicated servers (rcon checks: a generated chest exists with a price, paying lowers it and opens it, breaking keeps the price).
- [ ] T9: fresh review.
- [ ] T10: user in-game test on Fabric and Forge.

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
