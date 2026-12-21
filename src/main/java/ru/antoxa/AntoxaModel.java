package ru.antoxa;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;

import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import net.minecraft.util.Mth;

public class AntoxaModel extends EntityModel<AntoxaEntity> {

    private final ModelPart root;

    private final ModelPart palm;

    public ModelPart getRootPart() {
        return root;
    }
    private final ModelPart body;
    private final ModelPart head;

    private final ModelPart rightArm;
    private final ModelPart leftArm;

    private final ModelPart rightForearm;
    private final ModelPart leftForearm;

    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    private final ModelPart rightShin;
    private final ModelPart leftShin;

    private final ModelPart rightEye;
    private final ModelPart leftEye;

    public AntoxaModel() {
        root = createLayer().bakeRoot();

        body = root.getChild("body");
        head = body.getChild("head");

        rightArm = body.getChild("right_arm");
        leftArm = body.getChild("left_arm");

        rightForearm = rightArm.getChild("forearm");
        leftForearm = leftArm.getChild("forearm");

        palm = rightForearm.getChild("palm");

        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");

        rightShin = rightLeg.getChild("shin");
        leftShin = leftLeg.getChild("shin");

        rightEye = head.getChild("right_eye");
        leftEye = head.getChild("left_eye");
    }

    private static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = root.addOrReplaceChild(
            "body",
            CubeListBuilder.create()
                .texOffs(0, 32)
                .addBox(-3.5F, -14, -2, 7, 14, 4)
                .texOffs(56, 32)
                .addBox(-1.5F, -16, -1.5F, 3, 2, 3),
            PartPose.offset(0, 8, 0)
        );

        PartDefinition head = body.addOrReplaceChild(
            "head",
            CubeListBuilder.create()
                .texOffs(0, 0)
                .addBox(-8, -16, -8, 16, 16, 16)
                .texOffs(90, 0)
                .addBox(-1, -7, -9, 2, 2, 1),
            PartPose.offset(0, -16, 0)
        );

        head.addOrReplaceChild(
            "right_eye",
            CubeListBuilder.create()
                .texOffs(64, 0)
                .addBox(-2, -1, -0.3F, 4, 2, 1),
            PartPose.offset(-4, -7, -8)
        );

        head.addOrReplaceChild(
            "left_eye",
            CubeListBuilder.create()
                .texOffs(76, 0)
                .addBox(-2, -1, -0.3F, 4, 2, 1),
            PartPose.offset(4, -7, -8)
        );

        for (int side : new int[]{-1, 1}) {

            String prefix =
                side == -1 ? "right" : "left";

            PartDefinition arm = body.addOrReplaceChild(
                prefix + "_arm",
                CubeListBuilder.create()
                    .texOffs(24, 32)
                    .addBox(-1.5F, -1, -1.5F, 3, 7, 3),
                PartPose.offset(side * 5.0F, -13, 0)
            );

            PartDefinition forearm =
                arm.addOrReplaceChild(
                "forearm",
                CubeListBuilder.create()
                    .texOffs(40, 32)
                    .addBox(-1.25F, 0, -1.25F,
                            2.5F, 9, 2.5F),
                PartPose.offset(0, 6, 0)
            );


            if (side == -1) {

                forearm.addOrReplaceChild(
                    "palm",
                    CubeListBuilder.create()
                        .texOffs(40, 32)
                        .addBox(
                            -1.5F,
                            -0.2F,
                            -0.65F,
                            3,
                            2.5F,
                            1.3F
                        )
                        .texOffs(40, 32)
                        .addBox(
                            1.1F,
                            0.05F,
                            -0.55F,
                            1.1F,
                            1.3F,
                            1.0F
                        ),
                    PartPose.offset(
                        0,
                        8.4F,
                        0
                    )
                );
            }

            PartDefinition leg = root.addOrReplaceChild(
                prefix + "_leg",
                CubeListBuilder.create()
                    .texOffs(0, 56)
                    .addBox(-1.5F, 0, -1.5F, 3, 8, 3),
                PartPose.offset(side * 1.75F, 8, 0)
            );

            leg.addOrReplaceChild(
                "shin",
                CubeListBuilder.create()
                    .texOffs(16, 56)
                    .addBox(-1.5F, 0, -1.5F, 3, 8, 3)
                    .texOffs(32, 56)
                    .addBox(-1.55F, 6, -2.5F,
                            3.1F, 2, 4.1F),
                PartPose.offset(0, 8, 0)
            );
        }

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(
        AntoxaEntity entity,
        float limbSwing,
        float limbSwingAmount,
        float age,
        float headYaw,
        float headPitch
    ) {
        root.getAllParts().forEach(ModelPart::resetPose);

        palm.visible = false;

        float partialTick = Mth.clamp(
            age - entity.tickCount,
            0.0F,
            1.0F
        );

        float request =
            entity.getRequestProgress(partialTick);

        float eating =
            entity.getEatingProgress(partialTick);

        request = request * request
            * (3.0F - 2.0F * request);

        eating = eating * eating
            * (3.0F - 2.0F * eating);

        head.xScale = 0.5F;
        head.yScale = 0.5F;
        head.zScale = 0.5F;

        float speed = Mth.clamp(
            limbSwingAmount * 1.4F, 0, 1
        );

        float phase = limbSwing * 0.62F;

        float step = Mth.cos(phase) * speed;

        float breathe =
            Mth.sin(age * 0.085F);

        float sway =
            Mth.sin(age * 0.045F);

        // Head tracking

        head.yRot = Mth.clamp(
            headYaw * Mth.DEG_TO_RAD,
            -1.25F, 1.25F
        );

        head.xRot = Mth.clamp(
            headPitch * Mth.DEG_TO_RAD,
            -0.80F, 0.80F
        ) + breathe * 0.012F;

        head.zRot = sway * 0.018F;

        // Breathing and torso motion

        body.xRot =
            0.025F
            + breathe * 0.015F
            + speed * 0.085F;

        body.yRot = step * 0.105F;

        body.zRot =
            Mth.sin(phase) * speed * 0.035F
            + sway * 0.009F;

        float bob =
            Mth.abs(Mth.sin(phase))
            * speed * 0.48F;

        body.y = 8.0F
            - bob
            - breathe * 0.065F;

        // Hip motion

        rightLeg.xRot = step * 0.77F;
        leftLeg.xRot = -step * 0.77F;

        rightLeg.y = 8.0F - bob;
        leftLeg.y = 8.0F - bob;

        // Knee bending

        rightShin.xRot =
            0.025F
            + Mth.clamp(
                Mth.sin(phase), 0.0F, 1.0F
            ) * speed * 0.88F;

        leftShin.xRot =
            0.025F
            + Mth.clamp(
                -Mth.sin(phase), 0.0F, 1.0F
            ) * speed * 0.88F;

        // Shoulder motion

        rightArm.xRot =
            -step * 0.68F
            + breathe * 0.025F;

        leftArm.xRot =
            step * 0.68F
            - breathe * 0.025F;

        rightArm.zRot =
            0.065F + sway * 0.018F;

        leftArm.zRot =
            -0.065F - sway * 0.018F;

        // Elbow bending

        rightForearm.xRot =
            -0.09F
            - speed * 0.25F
            - Math.max(0.0F, step) * 0.22F;

        leftForearm.xRot =
            -0.09F
            - speed * 0.25F
            - Math.max(0.0F, -step) * 0.22F;

        // Smooth blinking

        float blinkTime =
            (age + entity.getId() * 19.0F)
            % 87.0F;

        float closed = Mth.clamp(
            1.0F - Math.abs(blinkTime - 3.0F)
            / 2.5F,
            0.0F,
            1.0F
        );

        closed = closed * closed
            * (3.0F - 2.0F * closed);

        rightEye.yScale =
            1.0F - closed * 0.97F;

        leftEye.yScale =
            1.0F - closed * 0.97F;

        // Punch animation

        if (attackTime > 0.0F) {
            float punch =
                Mth.sin(attackTime * Mth.PI);

            float windup =
                Mth.sin(
                    attackTime * Mth.PI * 2.0F
                );

            rightArm.xRot -= punch * 1.55F;
            rightArm.yRot = -punch * 0.20F;

            rightForearm.xRot =
                -0.15F
                - Math.max(0.0F, windup)
                * 0.95F;

            body.yRot -= punch * 0.26F;

            leftArm.xRot -= punch * 0.35F;
            leftForearm.xRot -= punch * 0.40F;
        }


        // Antoxa 0.2.0 - food animations

        if (request > 0.001F
            || eating > 0.001F) {

            float poseWeight = Math.max(
                request,
                eating
            );

            float requestWave =
                Mth.sin(age * 0.14F) * 0.045F;

            float chew =
                Mth.sin(age * 0.78F);

            float bite =
                Mth.sin(age * 0.42F);

            float facing =
                headYaw * Mth.DEG_TO_RAD
                * poseWeight;

            root.yRot = facing;

            head.yRot = Mth.lerp(
                poseWeight,
                head.yRot,
                0.0F
            );

            body.yRot = Mth.lerp(
                poseWeight,
                body.yRot,
                0.0F
            );

            body.zRot = Mth.lerp(
                poseWeight,
                body.zRot,
                0.0F
            );

            body.xRot = Mth.lerp(
                poseWeight,
                body.xRot,
                0.025F
            );

            // Both arms reaching toward the player

            float shoulder = Mth.lerp(
                eating,
                -0.82F + requestWave,
                -0.79F + bite * 0.045F
            );

            float elbow = Mth.lerp(
                eating,
                -0.56F - requestWave,
                -1.76F + chew * 0.055F
            );

            float inward = Mth.lerp(
                eating,
                0.29F,
                0.39F
            );

            rightArm.xRot = Mth.lerp(
                poseWeight,
                rightArm.xRot,
                shoulder
            );

            leftArm.xRot = Mth.lerp(
                poseWeight,
                leftArm.xRot,
                shoulder
            );

            rightArm.yRot = Mth.lerp(
                poseWeight,
                rightArm.yRot,
                -inward
            );

            leftArm.yRot = Mth.lerp(
                poseWeight,
                leftArm.yRot,
                inward
            );

            rightArm.zRot = Mth.lerp(
                poseWeight,
                rightArm.zRot,
                0.0F
            );

            leftArm.zRot = Mth.lerp(
                poseWeight,
                leftArm.zRot,
                0.0F
            );

            // Both forearms

            rightForearm.xRot = Mth.lerp(
                poseWeight,
                rightForearm.xRot,
                elbow
            );

            leftForearm.xRot = Mth.lerp(
                poseWeight,
                leftForearm.xRot,
                elbow
            );

            // Head movement while eating

            head.xRot = Mth.lerp(
                eating,
                head.xRot,
                0.24F + chew * 0.055F
            );

            head.zRot = Mth.lerp(
                eating,
                head.zRot,
                bite * 0.025F
            );

            // Small breathing motion

            body.y +=
                Mth.sin(age * 0.13F)
                * 0.07F
                * poseWeight;
        }

        // Jump pose

        if (!entity.onGround()
            && !entity.isInWater()) {

            rightLeg.xRot -= 0.23F;
            leftLeg.xRot += 0.18F;

            rightShin.xRot += 0.30F;
            leftShin.xRot += 0.20F;

            rightArm.zRot += 0.17F;
            leftArm.zRot -= 0.17F;
        }

        // ==========================================
        // ANTOXA 0.3.0
        // SITTING ANIMATION
        // ==========================================

        float sitting =
            entity.getSitProgress(partialTick);

        sitting = sitting * sitting
            * (3.0F - 2.0F * sitting);

        if (sitting > 0.001F) {

            float calm =
                Mth.sin(age * 0.065F);

            body.y = Mth.lerp(
                sitting,
                body.y,
                20.5F - calm * 0.06F
            );

            body.xRot = Mth.lerp(
                sitting,
                body.xRot,
                -0.075F + calm * 0.018F
            );

            body.zRot = Mth.lerp(
                sitting,
                body.zRot,
                calm * 0.012F
            );

            body.yRot = Mth.lerp(
                sitting,
                body.yRot,
                0.0F
            );

            rightLeg.y = Mth.lerp(
                sitting,
                rightLeg.y,
                20.5F
            );

            leftLeg.y = Mth.lerp(
                sitting,
                leftLeg.y,
                20.5F
            );

            rightLeg.xRot = Mth.lerp(
                sitting,
                rightLeg.xRot,
                -1.62F
            );

            leftLeg.xRot = Mth.lerp(
                sitting,
                leftLeg.xRot,
                -1.62F
            );

            rightLeg.yRot = Mth.lerp(
                sitting,
                rightLeg.yRot,
                0.16F
            );

            leftLeg.yRot = Mth.lerp(
                sitting,
                leftLeg.yRot,
                -0.16F
            );

            rightShin.xRot = Mth.lerp(
                sitting,
                rightShin.xRot,
                0.25F
            );

            leftShin.xRot = Mth.lerp(
                sitting,
                leftShin.xRot,
                0.25F
            );

            rightArm.xRot = Mth.lerp(
                sitting,
                rightArm.xRot,
                -0.24F + calm * 0.015F
            );

            leftArm.xRot = Mth.lerp(
                sitting,
                leftArm.xRot,
                -0.24F - calm * 0.015F
            );

            rightArm.zRot = Mth.lerp(
                sitting,
                rightArm.zRot,
                0.09F
            );

            leftArm.zRot = Mth.lerp(
                sitting,
                leftArm.zRot,
                -0.09F
            );

            rightForearm.xRot = Mth.lerp(
                sitting,
                rightForearm.xRot,
                -0.56F
            );

            leftForearm.xRot = Mth.lerp(
                sitting,
                leftForearm.xRot,
                -0.56F
            );

            head.xRot += sitting * 0.055F;
        }

        // ==========================================
        // HIGH FIVE ANIMATION
        // ==========================================

        float five =
            entity.getFiveProgress(partialTick);

        float slap =
            entity.getSlapProgress(partialTick);

        five = five * five
            * (3.0F - 2.0F * five);

        five = Math.max(five, slap);

        if (five > 0.001F) {

            float wave =
                Mth.sin(age * 0.15F) * 0.022F;

            palm.visible = five > 0.12F;

            root.yRot =
                headYaw * Mth.DEG_TO_RAD * five;

            head.yRot = Mth.lerp(
                five,
                head.yRot,
                0.0F
            );

            body.yRot = Mth.lerp(
                five,
                body.yRot,
                -0.025F
            );

            body.xRot = Mth.lerp(
                five,
                body.xRot,
                0.025F - slap * 0.06F
            );

            rightArm.xRot = Mth.lerp(
                five,
                rightArm.xRot,
                -1.47F + wave + slap * 0.24F
            );

            rightArm.yRot = Mth.lerp(
                five,
                rightArm.yRot,
                -0.18F
            );

            rightArm.zRot = Mth.lerp(
                five,
                rightArm.zRot,
                0.025F
            );

            rightForearm.xRot = Mth.lerp(
                five,
                rightForearm.xRot,
                -1.52F
                    - wave
                    + slap * 0.35F
            );

            palm.xRot = -slap * 0.36F;

            leftArm.xRot = Mth.lerp(
                five,
                leftArm.xRot,
                0.04F
            );

            leftForearm.xRot = Mth.lerp(
                five,
                leftForearm.xRot,
                -0.22F
            );

            head.zRot += five * 0.055F;
        }

    }


    public void translateToFood(
        PoseStack stack
    ) {

        root.translateAndRotate(stack);
        body.translateAndRotate(stack);

        PoseStack right = new PoseStack();
        PoseStack left = new PoseStack();

        rightArm.translateAndRotate(right);
        rightForearm.translateAndRotate(right);

        leftArm.translateAndRotate(left);
        leftForearm.translateAndRotate(left);

        org.joml.Vector3f rightHand =
            new org.joml.Vector3f(
                0.0F,
                8.1F / 16.0F,
                0.0F
            );

        org.joml.Vector3f leftHand =
            new org.joml.Vector3f(
                0.0F,
                8.1F / 16.0F,
                0.0F
            );

        right.last().pose()
            .transformPosition(rightHand);

        left.last().pose()
            .transformPosition(leftHand);

        float x = (rightHand.x + leftHand.x)
            * 0.5F;

        float y = (rightHand.y + leftHand.y)
            * 0.5F;

        float z = (rightHand.z + leftHand.z)
            * 0.5F;

        stack.translate(
            x,
            y - 0.045F,
            z - 0.035F
        );
    }

    @Override
    public void renderToBuffer(
        PoseStack stack,
        VertexConsumer consumer,
        int light,
        int overlay,
        float red,
        float green,
        float blue,
        float alpha
    ) {
        root.render(
            stack, consumer,
            light, overlay,
            red, green, blue, alpha
        );
    }
}
