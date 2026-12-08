package io.github.colochampre.riskofrain_items.blocks.entity;

import io.github.colochampre.riskofrain_items.registry.RoRBlockEntities;
import io.github.colochampre.riskofrain_items.registry.RoRSounds;
import io.github.colochampre.riskofrain_items.utils.ItemUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionResult;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * State of a Small Chest: the remaining price (sealed while above 0), the half-buried pose it spawned with, and the
 * 27 slots it works with once paid. A placed chest item with this block entity data loads it as is, so the
 * remaining price travels in the item's BlockEntityTag.
 */
public class SmallChestBlockEntity extends RandomizableContainerBlockEntity {
  public static final int SIZE = 27;
  public static final int WORLD_PRICE = 36;
  public static final float MAX_TILT = 15.0F;
  // Render only: the posed box in SmallChestBlock keeps its own height
  public static final float SINK_PIXELS = 3.0F;
  // The unlock sound has an opening and then an ejection: the item pops out this many ticks after the last payment
  public static final int POP_DELAY_TICKS = 20;
  // How long the chest follows its popped item, waiting for it to land
  public static final int LAND_TRACKING_TICKS = 100;

  // Same values as the drones' taming prices (AbstractDroneEntity)
  private static final Map<Item, Integer> GOLD_VALUES = Map.of(
          Items.GOLD_NUGGET, 1,
          Items.RAW_GOLD, 6,
          Items.GOLD_INGOT, 9,
          Items.RAW_GOLD_BLOCK, 54,
          Items.GOLD_BLOCK, 81);

  private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
  private int price;
  // Paid but not used yet: the lid stays open until the inventory is first opened (not saved on the item)
  private boolean keepOpen;
  // Ticks left until the item pops out, 0 when none is pending (saved, so a reload does not lose the item)
  private int popDelay;
  // The popped item the chest follows to play its landing sound (not saved)
  @Nullable
  private ItemEntity trackedItem;
  private int trackingTicks;
  private boolean posed;
  private float yaw;
  private float tiltX;
  private float tiltZ;

  // Client side animation state
  private final ChestLidController lidController = new ChestLidController();
  private int clientOpeners;

  private final ContainerOpenersCounter openersCounter = new ContainerOpenersCounter() {
    @Override
    protected void onOpen(Level level, BlockPos pos, BlockState state) {
      playLidSound(level, pos, SoundEvents.SHULKER_BOX_OPEN);
    }

    @Override
    protected void onClose(Level level, BlockPos pos, BlockState state) {
      playLidSound(level, pos, SoundEvents.SHULKER_BOX_CLOSE);
    }

    @Override
    protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int oldCount, int newCount) {
      level.blockEvent(pos, state.getBlock(), 1, newCount);
    }

    @Override
    protected boolean isOwnContainer(Player player) {
      return player.containerMenu instanceof ChestMenu menu && menu.getContainer() == SmallChestBlockEntity.this;
    }
  };

  public SmallChestBlockEntity(BlockPos pos, BlockState state) {
    super(RoRBlockEntities.SMALL_CHEST.get(), pos, state);
  }

  public static int initialPrice(Difficulty difficulty) {
    // Hard charges 50% more, like the drones
    return difficulty == Difficulty.HARD ? (int) (WORLD_PRICE * 1.5) : WORLD_PRICE;
  }

  /**
   * Gives a freshly generated chest its price and a random half-buried pose. For world generation: it does not
   * sync, because the chunk is sent with the data when a player loads it.
   */
  public void initWorldGenerated(RandomSource random, Difficulty difficulty) {
    this.price = initialPrice(difficulty);
    this.posed = true;
    this.yaw = random.nextFloat() * 360.0F;
    this.tiltX = (random.nextFloat() * 2.0F - 1.0F) * MAX_TILT;
    this.tiltZ = (random.nextFloat() * 2.0F - 1.0F) * MAX_TILT;
  }

  public static boolean isGold(ItemStack stack) {
    return GOLD_VALUES.containsKey(stack.getItem());
  }

  /** Clears the pose, held-open lid and pending pop that a picked block entity copy may carry. */
  public void resetPlaced() {
    this.posed = false;
    this.yaw = 0.0F;
    this.tiltX = 0.0F;
    this.tiltZ = 0.0F;
    this.keepOpen = false;
    this.popDelay = 0;
    this.setChanged();
    this.sync();
  }

  public boolean isSealed() {
    return this.price > 0;
  }

  public int getPrice() {
    return this.price;
  }

  public boolean isPosed() {
    return this.posed;
  }

  public float getYaw() {
    return this.yaw;
  }

  public float getTiltX() {
    return this.tiltX;
  }

  public float getTiltZ() {
    return this.tiltZ;
  }

  // The collision box cannot rotate, so a posed chest picks the axis closest to its yaw
  public boolean isWideAlongX() {
    return Math.abs(Mth.sin(this.yaw * Mth.DEG_TO_RAD)) < 0.7071F;
  }

  /** Lid openness for rendering, eased like the vanilla chest lid. */
  public float getLidOpenness(float partialTick) {
    float openness = 1.0F - this.lidController.getOpenness(partialTick);
    return 1.0F - openness * openness * openness;
  }

  // Payment (server)

  /** Right click on a sealed chest: pays with the held gold, or complains. */
  public InteractionResult pay(ServerLevel level, Player player, ItemStack held) {
    BlockPos pos = this.worldPosition;
    Integer value = GOLD_VALUES.get(held.getItem());
    if (value == null) {
      level.playSound(null, pos, RoRSounds.INSUFFICIENT_FOUNDS.get(), SoundSource.BLOCKS, 0.5F, pitch(level));
      player.displayClientMessage(Component.translatable("message.riskofrain_items.small_chest.gold_only",
              this.price).withStyle(ChatFormatting.YELLOW), true);
      return InteractionResult.SUCCESS;
    }
    if (!player.getAbilities().instabuild) {
      held.shrink(1);
    }
    level.playSound(null, pos, RoRSounds.COIN_PROC.get(), SoundSource.BLOCKS, 1.0F, pitch(level));
    // Overpaying is lost, as with the drones
    this.price = Math.max(0, this.price - value);
    this.setChanged();
    if (this.price > 0) {
      player.displayClientMessage(Component.translatable("message.riskofrain_items.small_chest.price",
              this.price).withStyle(ChatFormatting.YELLOW), true);
    } else {
      this.open(level);
    }
    this.sync();
    return InteractionResult.SUCCESS;
  }

  // The price is paid: the lid opens and stays open, and one item pops out after the delay
  private void open(ServerLevel level) {
    this.keepOpen = true;
    this.popDelay = POP_DELAY_TICKS;
    level.playSound(null, this.worldPosition, RoRSounds.CHEST_UNLOCK.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
  }

  /** Pops the pending item right now, if there is one (the delay ran out, or the chest is being broken). */
  public void popPendingItem(ServerLevel level) {
    if (this.popDelay <= 0) {
      return;
    }
    this.popDelay = 0;
    this.setChanged();
    BlockPos pos = this.worldPosition;
    // Rolled now, nothing is stored in advance
    Item reward = ItemUtils.getSmallChestItem();
    int tier = ItemUtils.getTier(reward);
    level.playSound(null, pos, spawnSound(tier), SoundSource.BLOCKS, 1.0F, 1.0F);
    ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5,
            new ItemStack(reward));
    item.setDeltaMovement((level.random.nextDouble() - 0.5) * 0.1, 0.3, (level.random.nextDouble() - 0.5) * 0.1);
    level.addFreshEntity(item);
    this.trackedItem = item;
    this.trackingTicks = LAND_TRACKING_TICKS;
  }

  private static SoundEvent spawnSound(int tier) {
    return switch (tier) {
      case 3 -> RoRSounds.ITEM_SPAWN_TIER3.get();
      case 2 -> RoRSounds.ITEM_SPAWN_TIER2.get();
      default -> RoRSounds.ITEM_SPAWN_TIER1.get();
    };
  }

  private static SoundEvent landSound(int tier) {
    return switch (tier) {
      case 3 -> RoRSounds.ITEM_LAND_TIER3.get();
      case 2 -> RoRSounds.ITEM_LAND_TIER2.get();
      default -> RoRSounds.ITEM_LAND_TIER1.get();
    };
  }

  // Follows the popped item for a while: the first tick on the ground it plays its landing sound
  private void trackLanding(ServerLevel level) {
    ItemEntity item = this.trackedItem;
    if (item == null) {
      return;
    }
    if (item.isRemoved() || --this.trackingTicks <= 0) {
      this.trackedItem = null;
    } else if (item.onGround()) {
      level.playSound(null, item.getX(), item.getY(), item.getZ(), landSound(ItemUtils.getTier(item.getItem().getItem())),
              SoundSource.BLOCKS, 1.0F, 1.0F);
      this.trackedItem = null;
    }
  }

  @Override
  public void setRemoved() {
    super.setRemoved();
    this.trackedItem = null;
  }

  private static float pitch(Level level) {
    return 1.0F + (level.random.nextFloat() - level.random.nextFloat()) * 0.2F;
  }

  private void sync() {
    if (this.level != null && !this.level.isClientSide) {
      this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
    }
  }

  // Inventory

  @Override
  public boolean canPlaceItem(int slot, ItemStack stack) {
    return !this.isSealed();
  }

  @Override
  public void startOpen(Player player) {
    if (this.level == null || this.remove || player.isSpectator()) {
      return;
    }
    if (this.keepOpen) {
      this.keepOpen = false;
      this.setChanged();
      this.sync();
    }
    this.openersCounter.incrementOpeners(player, this.level, this.worldPosition, this.getBlockState());
  }

  @Override
  public void stopOpen(Player player) {
    if (this.level != null && !this.remove && !player.isSpectator()) {
      this.openersCounter.decrementOpeners(player, this.level, this.worldPosition, this.getBlockState());
    }
  }

  private void playLidSound(Level level, BlockPos pos, SoundEvent sound) {
    level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound, SoundSource.BLOCKS, 0.5F,
            level.random.nextFloat() * 0.1F + 0.9F);
  }

  public static void tick(Level level, BlockPos pos, BlockState state, SmallChestBlockEntity chest) {
    if (level.isClientSide) {
      chest.lidController.shouldBeOpen(chest.keepOpen || chest.clientOpeners > 0);
      chest.lidController.tickLid();
    } else if (level instanceof ServerLevel serverLevel) {
      // The countdown ends in popPendingItem, which ignores a delay of 0 (nothing pending)
      if (chest.popDelay > 1) {
        chest.popDelay--;
      } else if (chest.popDelay == 1) {
        chest.popPendingItem(serverLevel);
      }
      chest.trackLanding(serverLevel);
      if (!chest.isSealed()) {
        chest.openersCounter.recheckOpeners(level, pos, state);
      }
    }
  }

  @Override
  public boolean triggerEvent(int id, int type) {
    if (id == 1) {
      this.clientOpeners = type;
      return true;
    }
    return super.triggerEvent(id, type);
  }

  @Override
  protected Component getDefaultName() {
    return Component.translatable("block.riskofrain_items.small_chest");
  }

  @Override
  protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
    return ChestMenu.threeRows(containerId, inventory, this);
  }

  @Override
  public int getContainerSize() {
    return SIZE;
  }

  @Override
  protected NonNullList<ItemStack> getItems() {
    return this.items;
  }

  @Override
  protected void setItems(NonNullList<ItemStack> items) {
    this.items = items;
  }

  // Data

  @Override
  public void load(CompoundTag tag) {
    super.load(tag);
    this.price = tag.getInt("Price");
    this.keepOpen = tag.getBoolean("KeepOpen");
    this.popDelay = tag.getInt("PopDelay");
    this.posed = tag.getBoolean("Posed");
    this.yaw = tag.getFloat("Yaw");
    this.tiltX = tag.getFloat("TiltX");
    this.tiltZ = tag.getFloat("TiltZ");
    this.items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    if (!this.tryLoadLootTable(tag)) {
      ContainerHelper.loadAllItems(tag, this.items);
    }
  }

  @Override
  protected void saveAdditional(CompoundTag tag) {
    super.saveAdditional(tag);
    // The price key is only written while sealed, so the loot table copies nothing from a paid chest
    if (this.price > 0) {
      tag.putInt("Price", this.price);
    }
    if (this.keepOpen) {
      tag.putBoolean("KeepOpen", true);
    }
    // Server save only: the loot table copies just Price, and the client update tag leaves it out
    if (this.popDelay > 0) {
      tag.putInt("PopDelay", this.popDelay);
    }
    this.writePose(tag);
    if (!this.trySaveLootTable(tag)) {
      ContainerHelper.saveAllItems(tag, this.items, false);
    }
  }

  private void writePose(CompoundTag tag) {
    if (this.posed) {
      tag.putBoolean("Posed", true);
      tag.putFloat("Yaw", this.yaw);
      tag.putFloat("TiltX", this.tiltX);
      tag.putFloat("TiltZ", this.tiltZ);
    }
  }

  // What the client needs to render and to size the box: no inventory. KeepOpen is always written: the packet drops
  // an empty tag, so a paid upright chest would never tell the client that its lid may close
  @Override
  public CompoundTag getUpdateTag() {
    CompoundTag tag = new CompoundTag();
    if (this.price > 0) {
      tag.putInt("Price", this.price);
    }
    tag.putBoolean("KeepOpen", this.keepOpen);
    this.writePose(tag);
    return tag;
  }

  @Nullable
  @Override
  public Packet<ClientGamePacketListener> getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }
}
