package ru.antoxa;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;

import net.minecraft.client.renderer.MultiBufferSource;

import net.minecraft.client.renderer.entity.RenderLayerParent;

import net.minecraft.client.renderer.entity.layers.RenderLayer;

import net.minecraft.client.renderer.texture.OverlayTexture;

import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class AntoxaFoodLayer
    extends RenderLayer<AntoxaEntity, AntoxaModel> {

    public AntoxaFoodLayer(
        RenderLayerParent<AntoxaEntity, AntoxaModel> parent
    ) {
        super(parent);
    }

    @Override
    public void render(
        PoseStack stack,
        MultiBufferSource buffers,
        int light,
        AntoxaEntity entity,
        float limbSwing,
        float limbSwingAmount,
        float partialTick,
        float age,
        float headYaw,
        float headPitch
    ) {

        if (!entity.isEatingFood()
            || entity.isInvisible()) {
            return;
        }

        ItemStack food =
            entity.getMainHandItem();

        if (food.isEmpty()) {
            return;
        }

        stack.pushPose();

        getParentModel().translateToFood(stack);

        stack.mulPose(
            Axis.ZP.rotationDegrees(180.0F)
        );

        stack.mulPose(
            Axis.XP.rotationDegrees(-18.0F)
        );

        stack.mulPose(
            Axis.YP.rotationDegrees(12.0F)
        );

        stack.scale(
            0.43F,
            0.43F,
            0.43F
        );

        Minecraft.getInstance()
            .getItemRenderer()
            .renderStatic(
                food,
                ItemDisplayContext.FIXED,
                light,
                OverlayTexture.NO_OVERLAY,
                stack,
                buffers,
                entity.level(),
                entity.getId()
            );

        stack.popPose();
    }
}
