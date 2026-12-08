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

Not decided, left out for now: a crafting recipe (the chest is only found or taken from the creative tab), a large chest.

## Tasks

- [ ] T1 S1, S8: block entity (price, pose, opened flag, 27-slot container, NBT), its type registered through Architectury in common, `newBlockEntity` and ticker wired; remove `small_chest_item` (registry, models, textures, lang, tab icon, item tags).
- [ ] T2 S2, S3: payment, action bar price, insufficient funds feedback, item roll and pop-out, opening sound.
- [ ] T3 S3, S4: client renderer with the lid animation (paid lid stays open, then vanilla-like), registered on both loaders; opening the 27-slot menu with the vanilla chest screen.
- [ ] T4 S5: block loot table that keeps the price on the item, `mineable/pickaxe` tag, tooltip with the price, contents drop.
- [ ] T5 S6: random pose at generation, rendered by the renderer, lower box for half-buried chests, upright when placed by a player.
- [ ] T6 S7: configured and placed features for surface and caves, added on both loaders.
- [ ] T7 S9: changelog and lang.
- [ ] T8: build and both dedicated servers (rcon checks: a generated chest exists with a price, paying lowers it and opens it, breaking keeps the price).
- [ ] T9: fresh review.
- [ ] T10: user in-game test on Fabric and Forge.

Risk: item 6 (no automated tests), plus rendering and world generation, which only the in-game test can confirm.

## Log
