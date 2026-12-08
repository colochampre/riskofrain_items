package io.github.colochampre.riskofrain_items.client;

import dev.architectury.event.events.client.ClientLifecycleEvent;
import dev.architectury.registry.ReloadListenerRegistry;
import dev.architectury.registry.client.rendering.BlockEntityRendererRegistry;
import io.github.colochampre.riskofrain_items.RoRMod;
import io.github.colochampre.riskofrain_items.registry.RoRBlockEntities;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/** Client side of the Small Chest: its renderer and the reload of its model. Never loaded on a dedicated server. */
@Environment(EnvType.CLIENT)
public final class SmallChestClient {
  private SmallChestClient() {
  }

  public static void init() {
    // The block entity type is only resolved once the registries are filled, so this waits for the client setup
    ClientLifecycleEvent.CLIENT_SETUP.register(minecraft -> {
      BlockEntityRendererRegistry.register(RoRBlockEntities.SMALL_CHEST.get(), SmallChestRenderer::new);
      ReloadListenerRegistry.register(PackType.CLIENT_RESOURCES,
              (ResourceManagerReloadListener) manager -> SmallChestModel.invalidate(),
              new ResourceLocation(RoRMod.MOD_ID, "small_chest_model"));
    });
  }
}
