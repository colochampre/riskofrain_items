package io.github.colochampre.riskofrain_items.neoforge.config;

import io.github.colochampre.riskofrain_items.registry.RoRConfigs;
import me.shedaniel.autoconfig.AutoConfig;
import net.neoforged.neoforge.client.ConfigScreenHandler;
import net.neoforged.fml.ModLoadingContext;

// Client only: call it behind a dist check
public class NeoForgeConfigIntegration {
  public static void register() {
    ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class, () ->
        new ConfigScreenHandler.ConfigScreenFactory((client, parent) ->
            AutoConfig.getConfigScreen(RoRConfigs.class, parent).get()));
  }
}
