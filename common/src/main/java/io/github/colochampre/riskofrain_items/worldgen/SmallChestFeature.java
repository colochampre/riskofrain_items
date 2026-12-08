package io.github.colochampre.riskofrain_items.worldgen;

import com.mojang.serialization.Codec;
import io.github.colochampre.riskofrain_items.blocks.custom.SmallChestBlock;
import io.github.colochampre.riskofrain_items.blocks.entity.SmallChestBlockEntity;
import io.github.colochampre.riskofrain_items.registry.RoRBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Places one sealed, half-buried Small Chest at the origin when the spot is a free block resting on solid ground.
 * Where and how often is decided by the placed features (JSON), so it can be tuned without code.
 */
public class SmallChestFeature extends Feature<NoneFeatureConfiguration> {
  public SmallChestFeature(Codec<NoneFeatureConfiguration> codec) {
    super(codec);
  }

  @Override
  public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
    WorldGenLevel level = context.level();
    BlockPos pos = context.origin();
    BlockState here = level.getBlockState(pos);
    // Free block, not in a fluid (air and replaceable plants have no fluid)
    if (!(here.isAir() || here.canBeReplaced()) || !here.getFluidState().isEmpty()) {
      return false;
    }
    // A double plant half here would leave its other half floating
    if (here.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
            || level.getBlockState(pos.above()).hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
      return false;
    }
    BlockPos below = pos.below();
    BlockState floor = level.getBlockState(below);
    // Solid ground: not a log or leaves (the surface heightmap can end on a tree), not under a fluid
    if (!floor.isFaceSturdy(level, below, Direction.UP) || floor.is(BlockTags.LOGS) || floor.is(BlockTags.LEAVES)
            || !floor.getFluidState().isEmpty()) {
      return false;
    }
    // Fluid at the sides or above would flow into or cover the chest
    for (Direction side : Direction.values()) {
      if (side != Direction.DOWN && !level.getFluidState(pos.relative(side)).isEmpty()) {
        return false;
      }
    }

    // The renderer uses the stored yaw; FACING only matters for the block model and rotations
    Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(context.random());
    BlockState chestState = RoRBlocks.SMALL_CHEST.get().defaultBlockState().setValue(SmallChestBlock.FACING, facing);
    if (!level.setBlock(pos, chestState, Block.UPDATE_CLIENTS)) {
      return false;
    }
    if (level.getBlockEntity(pos) instanceof SmallChestBlockEntity chest) {
      chest.initWorldGenerated(context.random(), level.getDifficulty());
      return true;
    }
    return false;
  }
}
