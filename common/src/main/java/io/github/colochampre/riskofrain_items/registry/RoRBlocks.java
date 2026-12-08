package io.github.colochampre.riskofrain_items.registry;

import io.github.colochampre.riskofrain_items.RoRMod;
import io.github.colochampre.riskofrain_items.blocks.custom.SmallChestBlock;
import io.github.colochampre.riskofrain_items.items.SmallChestItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import dev.architectury.registry.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;
import dev.architectury.registry.registries.RegistrySupplier;

public class RoRBlocks {
  public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(RoRMod.MOD_ID, Registries.BLOCK);

  public static final RegistrySupplier<Block> SMALL_CHEST = BLOCKS.register("small_chest",
          () -> new SmallChestBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)
                  .strength(6f).requiresCorrectToolForDrops().noOcclusion()));
  // Its item shows the remaining price, so it is not a plain BlockItem
  public static final RegistrySupplier<Item> SMALL_CHEST_ITEM = RoRItems.ITEMS.register("small_chest",
          () -> new SmallChestItem(SMALL_CHEST.get(), new Item.Properties()));

  public static void init() {
    BLOCKS.register();
  }
}
