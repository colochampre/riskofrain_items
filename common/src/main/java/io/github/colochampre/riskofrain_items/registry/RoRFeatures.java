package io.github.colochampre.riskofrain_items.registry;

import dev.architectury.registry.level.biome.BiomeModifications;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.colochampre.riskofrain_items.RoRMod;
import io.github.colochampre.riskofrain_items.worldgen.SmallChestFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

public class RoRFeatures {
  public static final DeferredRegister<Feature<?>> FEATURES =
          DeferredRegister.create(RoRMod.MOD_ID, Registries.FEATURE);

  public static final RegistrySupplier<Feature<NoneFeatureConfiguration>> SMALL_CHEST =
          FEATURES.register("small_chest", () -> new SmallChestFeature(NoneFeatureConfiguration.CODEC));

  // Placed features live in data/riskofrain_items/worldgen/placed_feature
  public static final ResourceKey<PlacedFeature> SMALL_CHEST_SURFACE = placed("small_chest_surface");
  public static final ResourceKey<PlacedFeature> SMALL_CHEST_CAVE = placed("small_chest_cave");

  private static ResourceKey<PlacedFeature> placed(String name) {
    return ResourceKey.create(Registries.PLACED_FEATURE, new ResourceLocation(RoRMod.MOD_ID, name));
  }

  public static void init() {
    FEATURES.register();

    // Overworld only. Architectury applies this on Fabric and Forge, so no per-loader biome modifier is needed
    BiomeModifications.addProperties(
            context -> context.hasTag(BiomeTags.IS_OVERWORLD) && !context.hasTag(BiomeTags.IS_OCEAN)
                    && !context.hasTag(BiomeTags.IS_RIVER),
            (context, properties) -> properties.getGenerationProperties()
                    .addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, SMALL_CHEST_SURFACE));
    // Caves also run under oceans and rivers
    BiomeModifications.addProperties(
            context -> context.hasTag(BiomeTags.IS_OVERWORLD),
            (context, properties) -> properties.getGenerationProperties()
                    .addFeature(GenerationStep.Decoration.UNDERGROUND_DECORATION, SMALL_CHEST_CAVE));
  }
}
