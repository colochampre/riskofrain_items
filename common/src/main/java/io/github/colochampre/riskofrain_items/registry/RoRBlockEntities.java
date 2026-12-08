package io.github.colochampre.riskofrain_items.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.colochampre.riskofrain_items.RoRMod;
import io.github.colochampre.riskofrain_items.blocks.entity.SmallChestBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class RoRBlockEntities {
  public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
          DeferredRegister.create(RoRMod.MOD_ID, Registries.BLOCK_ENTITY_TYPE);

  public static final RegistrySupplier<BlockEntityType<SmallChestBlockEntity>> SMALL_CHEST =
          BLOCK_ENTITIES.register("small_chest", () ->
                  BlockEntityType.Builder.of(SmallChestBlockEntity::new, RoRBlocks.SMALL_CHEST.get()).build(null));

  public static void init() {
    BLOCK_ENTITIES.register();
  }
}
