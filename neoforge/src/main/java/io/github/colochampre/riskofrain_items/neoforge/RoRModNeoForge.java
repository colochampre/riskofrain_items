package io.github.colochampre.riskofrain_items.neoforge;

import io.github.colochampre.riskofrain_items.RoRMod;
import io.github.colochampre.riskofrain_items.carrier.CarrierSync;
import io.github.colochampre.riskofrain_items.client.GoatHoofFov;
import io.github.colochampre.riskofrain_items.neoforge.config.NeoForgeConfigIntegration;
import io.github.colochampre.riskofrain_items.events.ModEvents;
import io.github.colochampre.riskofrain_items.events.PassiveItemEffects;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(RoRMod.MOD_ID)
public final class RoRModNeoForge {
  public RoRModNeoForge() {
    // Architectury finds the mod event bus on its own on NeoForge, so there is no EventBuses call.
    // Run our common setup.
    RoRMod.init();

    NeoForge.EVENT_BUS.addListener(RoRModNeoForge::onLivingDamage);
    NeoForge.EVENT_BUS.addListener(RoRModNeoForge::onLivingTick);
    NeoForge.EVENT_BUS.addListener(RoRModNeoForge::onStartTracking);
    if (FMLEnvironment.dist == Dist.CLIENT) {
      NeoForge.EVENT_BUS.addListener(RoRModNeoForge::onComputeFov);
      NeoForgeConfigIntegration.register();
    }
  }

  private static void onStartTracking(PlayerEvent.StartTracking event) {
    if (event.getEntity() instanceof ServerPlayer player) {
      CarrierSync.onStartTracking(event.getTarget(), player);
    }
  }

  private static void onComputeFov(ComputeFovModifierEvent event) {
    event.setNewFovModifier(GoatHoofFov.adjust(event.getPlayer(), event.getNewFovModifier()));
  }

  // Players are ticked through Architectury, so only the item holders get through the check inside
  private static void onLivingTick(LivingEvent.LivingTickEvent event) {
    PassiveItemEffects.onHolderTick(event.getEntity());
  }

  private static void onLivingDamage(LivingDamageEvent event) {
    event.setAmount(ModEvents.onLivingDamage(event.getEntity(), event.getSource(), event.getAmount()));
  }
}
