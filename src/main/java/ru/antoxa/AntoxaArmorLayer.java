package ru.antoxa;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;

import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

import net.minecraft.client.renderer.texture.OverlayTexture;

import net.minecraft.resources.ResourceLocation;

import net.minecraft.world.entity.EquipmentSlot;

import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;

public class AntoxaArmorLayer
    extends RenderLayer<AntoxaEntity, AntoxaModel> {

    private final ModelPart helmet;
    private final ModelPart chest;
    private final ModelPart sleeve;
    private final ModelPart waistband;
    private final ModelPart thigh;
    private final ModelPart lowerLeg;
    private final ModelPart boots;

    public AntoxaArmorLayer(
        RenderLayerParent<
            AntoxaEntity,
            AntoxaModel
        > parent
    ) {
        super(parent);

        helmet = cube(
            0, 0,
            -4, -8, -4,
            8, 8, 8,
            0.55F
        );

        chest = cube(
            16, 16,
            -4, -12, -2,
            8, 12, 4,
            0.48F
        );

        sleeve = cube(
            40, 16,
            -2, -1, -2,
            4, 6, 4,
            0.24F
        );

        waistband = cube(
            16, 16,
            -4, -3, -2,
            8, 3, 4,
            0.24F
        );

        thigh = cube(
            0, 16,
            -2, 0, -2,
            4, 6, 4,
            0.18F
        );

        lowerLeg = cube(
            0, 22,
            -2, 0, -2,
            4, 6, 4,
            0.17F
        );

        boots = cube(
            0, 23,
            -2, 0, -2,
            4, 5, 4,
            0.36F
        );
    }

    private static ModelPart cube(
        int u,
        int v,
        float x,
        float y,
        float z,
        int width,
        int height,
        int depth,
        float expansion
    ) {

        MeshDefinition mesh = new MeshDefinition();

        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild(
            "armor",
            CubeListBuilder.create()
                .texOffs(u, v)
                .addBox(
                    x, y, z,
                    width,
                    height,
                    depth,
                    new CubeDeformation(expansion)
                ),
            PartPose.ZERO
        );

        return LayerDefinition.create(
            mesh,
            64,
            32
        ).bakeRoot().getChild("armor");
    }

    private ResourceLocation texture(
        ArmorItem armor,
        EquipmentSlot slot,
        boolean overlay
    ) {

        String material =
            armor.getMaterial().getName();

        String namespace = "minecraft";

        int separator = material.indexOf(':');

        if (separator >= 0) {

            namespace = material.substring(
                0,
                separator
            );

            material = material.substring(
                separator + 1
            );
        }

        int layer =
            slot == EquipmentSlot.LEGS
                ? 2
                : 1;

        String path =
            "textures/models/armor/"
            + material
            + "_layer_"
            + layer
            + (overlay ? "_overlay" : "")
            + ".png";

        ResourceLocation location =
            ResourceLocation.tryBuild(
                namespace,
                path
            );

        if (location == null) {

            return new ResourceLocation(
                "minecraft",
                "textures/models/armor/iron_layer_"
                    + layer
                    + ".png"
            );
        }

        return location;
    }

    private void draw(
        ModelPart part,
        PoseStack pose,
        VertexConsumer consumer,
        int light,
        float red,
        float green,
        float blue
    ) {

        part.render(
            pose,
            consumer,
            light,
            OverlayTexture.NO_OVERLAY,
            red,
            green,
            blue,
            1.0F
        );
    }

    private void renderEquipment(
        PoseStack pose,
        MultiBufferSource buffers,
        int light,
        AntoxaEntity entity,
        EquipmentSlot slot,
        ArmorItem armor,
        boolean overlay,
        int color
    ) {

        ResourceLocation texture = texture(
            armor,
            slot,
            overlay
        );

        VertexConsumer buffer =
            buffers.getBuffer(
                RenderType.armorCutoutNoCull(
                    texture
                )
            );

        float red =
            ((color >> 16) & 255) / 255.0F;

        float green =
            ((color >> 8) & 255) / 255.0F;

        float blue =
            (color & 255) / 255.0F;

        ModelPart root =
            getParentModel().getRootPart();

        ModelPart body =
            root.getChild("body");

        pose.pushPose();

        root.translateAndRotate(pose);

        if (slot == EquipmentSlot.HEAD) {

            pose.pushPose();

            body.translateAndRotate(pose);

            ModelPart head =
                body.getChild("head");

            head.translateAndRotate(pose);

            // The Antoxa head uses a 0.5 scale.

            pose.scale(2.0F, 2.0F, 2.0F);

            draw(
                helmet,
                pose,
                buffer,
                light,
                red,
                green,
                blue
            );

            pose.popPose();
        }

        if (slot == EquipmentSlot.CHEST) {

            pose.pushPose();

            body.translateAndRotate(pose);

            pose.pushPose();

            pose.scale(
                0.90F,
                14.0F / 12.0F,
                1.02F
            );

            draw(
                chest,
                pose,
                buffer,
                light,
                red,
                green,
                blue
            );

            pose.popPose();

            for (String side :
                new String[]{"right", "left"}) {

                ModelPart arm =
                    body.getChild(side + "_arm");

                pose.pushPose();

                arm.translateAndRotate(pose);

                pose.scale(
                    0.85F,
                    1.15F,
                    0.85F
                );

                draw(
                    sleeve,
                    pose,
                    buffer,
                    light,
                    red,
                    green,
                    blue
                );

                pose.popPose();
            }

            pose.popPose();
        }

        if (slot == EquipmentSlot.LEGS) {

            pose.pushPose();

            body.translateAndRotate(pose);

            pose.scale(
                0.91F,
                1.0F,
                1.05F
            );

            draw(
                waistband,
                pose,
                buffer,
                light,
                red,
                green,
                blue
            );

            pose.popPose();

            for (String side :
                new String[]{"right", "left"}) {

                ModelPart leg =
                    root.getChild(side + "_leg");

                pose.pushPose();

                leg.translateAndRotate(pose);

                pose.pushPose();

                pose.scale(
                    0.83F,
                    8.0F / 6.0F,
                    0.83F
                );

                draw(
                    thigh,
                    pose,
                    buffer,
                    light,
                    red,
                    green,
                    blue
                );

                pose.popPose();

                ModelPart shin =
                    leg.getChild("shin");

                shin.translateAndRotate(pose);

                pose.scale(
                    0.83F,
                    8.0F / 6.0F,
                    0.83F
                );

                draw(
                    lowerLeg,
                    pose,
                    buffer,
                    light,
                    red,
                    green,
                    blue
                );

                pose.popPose();
            }
        }

        if (slot == EquipmentSlot.FEET) {

            for (String side :
                new String[]{"right", "left"}) {

                ModelPart leg =
                    root.getChild(side + "_leg");

                pose.pushPose();

                leg.translateAndRotate(pose);

                leg.getChild("shin")
                    .translateAndRotate(pose);

                pose.translate(
                    0.0F,
                    3.0F / 16.0F,
                    -0.40F / 16.0F
                );

                pose.scale(
                    0.87F,
                    1.0F,
                    1.04F
                );

                draw(
                    boots,
                    pose,
                    buffer,
                    light,
                    red,
                    green,
                    blue
                );

                pose.popPose();
            }
        }

        pose.popPose();
    }

    @Override
    public void render(
        PoseStack pose,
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

        for (EquipmentSlot slot :
            AntoxaPocketMenu.EQUIPMENT) {

            ItemStack stack =
                entity.getItemBySlot(slot);

            if (!(stack.getItem()
                instanceof ArmorItem armor)) {
                continue;
            }

            if (armor.getEquipmentSlot() != slot) {
                continue;
            }

            if (stack.getItem()
                instanceof DyeableLeatherItem dyed) {

                renderEquipment(
                    pose,
                    buffers,
                    light,
                    entity,
                    slot,
                    armor,
                    false,
                    dyed.getColor(stack)
                );

                renderEquipment(
                    pose,
                    buffers,
                    light,
                    entity,
                    slot,
                    armor,
                    true,
                    0xFFFFFF
                );

            } else {

                renderEquipment(
                    pose,
                    buffers,
                    light,
                    entity,
                    slot,
                    armor,
                    false,
                    0xFFFFFF
                );
            }
        }
    }
}
