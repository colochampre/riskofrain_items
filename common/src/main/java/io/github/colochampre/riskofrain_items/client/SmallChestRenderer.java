package io.github.colochampre.riskofrain_items.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.colochampre.riskofrain_items.RoRMod;
import io.github.colochampre.riskofrain_items.blocks.custom.SmallChestBlock;
import io.github.colochampre.riskofrain_items.blocks.entity.SmallChestBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

@Environment(EnvType.CLIENT)
public class SmallChestRenderer implements BlockEntityRenderer<SmallChestBlockEntity> {
  private static final ResourceLocation TEXTURE = new ResourceLocation(RoRMod.MOD_ID, "textures/block/small_chest.png");
  // Center of the chest volume in block units: the tilt pivots around it
  private static final float PIVOT_Y = 0.375F;
  // How far the lid swings back when fully open, short of upright
  private static final float LID_OPEN_DEGREES = 78.0F;

  public SmallChestRenderer(BlockEntityRendererProvider.Context context) {
  }

  @Override
  public void render(SmallChestBlockEntity chest, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
                     int light, int overlay) {
    SmallChestModel model = SmallChestModel.get();
    if (model == null) {
      return;
    }
    poseStack.pushPose();
    if (chest.isPosed()) {
      // Half-buried: sink into the ground, then turn and tilt around the middle of the chest
      poseStack.translate(0.5F, PIVOT_Y - SmallChestBlockEntity.SINK_PIXELS / 16.0F, 0.5F);
      poseStack.mulPose(Axis.YP.rotationDegrees(chest.getYaw()));
      poseStack.mulPose(Axis.XP.rotationDegrees(chest.getTiltX()));
      poseStack.mulPose(Axis.ZP.rotationDegrees(chest.getTiltZ()));
      poseStack.translate(-0.5F, -PIVOT_Y, -0.5F);
    } else {
      // The model faces north; the blockstate turns it clockwise, which is a negative rotation about Y
      Direction facing = chest.getBlockState().getValue(SmallChestBlock.FACING);
      float clockwise = (facing.toYRot() + 180.0F) % 360.0F;
      poseStack.translate(0.5F, 0.0F, 0.5F);
      poseStack.mulPose(Axis.YP.rotationDegrees(-clockwise));
      poseStack.translate(-0.5F, 0.0F, -0.5F);
    }
    VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
    model.renderBody(poseStack, consumer, light, overlay);

    // Opening raises the front of the lid around its back hinge
    poseStack.translate(model.hingeX(), model.hingeY(), model.hingeZ());
    poseStack.mulPose(Axis.XP.rotationDegrees(chest.getLidOpenness(partialTick) * LID_OPEN_DEGREES));
    poseStack.translate(-model.hingeX(), -model.hingeY(), -model.hingeZ());
    model.renderLid(poseStack, consumer, light, overlay);
    poseStack.popPose();
  }
}
