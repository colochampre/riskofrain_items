package io.github.colochampre.riskofrain_items.items;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class SmallChestItem extends BlockItem {
  public SmallChestItem(Block block, Properties properties) {
    super(block, properties);
  }

  // A chest picked up while sealed keeps its remaining price in the block entity data
  @Override
  public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
    super.appendHoverText(stack, level, tooltip, flag);
    CompoundTag data = getBlockEntityData(stack);
    if (data != null && data.getInt("Price") > 0) {
      tooltip.add(Component.translatable("item.riskofrain_items.small_chest.tooltip_price", data.getInt("Price"))
              .withStyle(ChatFormatting.YELLOW));
    }
  }
}
