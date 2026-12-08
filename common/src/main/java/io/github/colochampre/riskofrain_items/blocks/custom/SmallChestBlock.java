package io.github.colochampre.riskofrain_items.blocks.custom;

import com.mojang.serialization.MapCodec;
import io.github.colochampre.riskofrain_items.blocks.entity.SmallChestBlockEntity;
import io.github.colochampre.riskofrain_items.registry.RoRBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class SmallChestBlock extends BaseEntityBlock {
  public static final MapCodec<SmallChestBlock> CODEC = simpleCodec(SmallChestBlock::new);
  public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
  // Facing north or south the chest is wide along x; east or west, along z
  private static final VoxelShape SHAPE_X = Block.box(0, 0, 2, 16, 12, 14);
  private static final VoxelShape SHAPE_Z = Block.box(2, 0, 0, 14, 12, 16);
  // Half-buried chests: the same boxes shifted down 5 pixels and clamped to the block
  private static final VoxelShape BURIED_SHAPE_X = Block.box(0, 0, 2, 16, 7, 14);
  private static final VoxelShape BURIED_SHAPE_Z = Block.box(2, 0, 0, 14, 7, 16);

  public SmallChestBlock(Properties props) {
    super(props);
    this.registerDefaultState(this.stateDefinition.any()
            .setValue(FACING, Direction.NORTH));
  }

  @Override
  protected MapCodec<? extends BaseEntityBlock> codec() {
    return CODEC;
  }

  @Override
  public VoxelShape getShape(BlockState state, BlockGetter getter, BlockPos pos, CollisionContext context) {
    // A tilted chest cannot have a tilted box: it uses the lower box along the axis closest to its yaw
    if (getter.getBlockEntity(pos) instanceof SmallChestBlockEntity chest && chest.isPosed()) {
      return chest.isWideAlongX() ? BURIED_SHAPE_X : BURIED_SHAPE_Z;
    }
    return state.getValue(FACING).getAxis() == Direction.Axis.Z ? SHAPE_X : SHAPE_Z;
  }

  @Nullable
  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
  }

  @Override
  public BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
  }

  @Override
  public BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation(state.getValue(FACING)));
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING);
  }

  // The lid animates, so the chest is drawn by its block entity renderer and not from the block model
  @Override
  public RenderShape getRenderShape(BlockState state) {
    return RenderShape.ENTITYBLOCK_ANIMATED;
  }

  @Override
  public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
    if (stack.hasCustomHoverName() && level.getBlockEntity(pos) instanceof BaseContainerBlockEntity chest) {
      chest.setCustomName(stack.getHoverName());
    }
    // A placed chest stands upright, even if the item carries a copied pose
    if (!level.isClientSide && level.getBlockEntity(pos) instanceof SmallChestBlockEntity chest) {
      chest.resetPlaced();
    }
  }

  @Override
  public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
    if (!state.is(newState.getBlock())) {
      if (level.getBlockEntity(pos) instanceof SmallChestBlockEntity chest) {
        // Broken during the unlock delay: the player paid, so the item pops out right now
        if (level instanceof ServerLevel serverLevel) {
          chest.popPendingItem(serverLevel);
        }
        Containers.dropContents(level, pos, chest);
        level.updateNeighbourForOutputSignal(pos, this);
      }
      super.onRemove(state, level, pos, newState, isMoving);
    }
  }

  @Override
  public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                               BlockHitResult hit) {
    if (!(level.getBlockEntity(pos) instanceof SmallChestBlockEntity chest)) {
      return InteractionResult.PASS;
    }
    ItemStack held = player.getItemInHand(hand);
    // Checked on both sides: if the client answered SUCCESS for the main hand, it would never try the off hand
    if (chest.isSealed()) {
      if (hand == InteractionHand.MAIN_HAND && !SmallChestBlockEntity.isGold(held)
              && SmallChestBlockEntity.isGold(player.getOffhandItem())) {
        return InteractionResult.PASS;
      }
      if (hand == InteractionHand.OFF_HAND && !SmallChestBlockEntity.isGold(held)) {
        return InteractionResult.PASS;
      }
    }
    if (level.isClientSide) {
      return InteractionResult.SUCCESS;
    }
    if (chest.isSealed()) {
      // Anything but gold plays the insufficient funds feedback
      return chest.pay((ServerLevel) level, player, held);
    }
    player.openMenu(chest);
    return InteractionResult.CONSUME;
  }

  @Nullable
  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new SmallChestBlockEntity(pos, state);
  }

  @Nullable
  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
    return createTickerHelper(type, RoRBlockEntities.SMALL_CHEST.get(), SmallChestBlockEntity::tick);
  }
}
