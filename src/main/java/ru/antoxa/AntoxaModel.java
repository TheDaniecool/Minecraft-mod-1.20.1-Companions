package ru.antoxa;

import java.util.EnumSet;
import net.minecraft.core.Direction;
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

    }

    private static final EnumSet<Direction> FRONT = EnumSet.of(Direction.NORTH);

    private static void pixel(PartDefinition parent, String name, int u, int v,
                              float x, float y, float z) {
        parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u,v)
            .addBox(-.5F,-.5F,0,1,1,0,FRONT),PartPose.offset(x,y,z));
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

        // The front is tiled once. Reuse nearby skin pixels where the original
        // atlas has painted brows or lips, leaving those features to the bones.
        CubeListBuilder skull = CubeListBuilder.create().texOffs(0,0)
            .addBox(-8,-16,-8,16,16,16,EnumSet.complementOf(FRONT))
            .texOffs(90,0).addBox(-1,-7,-9,2,2,1,EnumSet.complementOf(EnumSet.of(Direction.SOUTH)));
        for (int row=0; row<16; row++) {
            for (int col=0; col<16; col++) {
                int u=16+col, v=16+row;
                boolean brow = (row==5 && col>=10 && col<=13)
                    || (row==6 && (col>=2 && col<=5 || col>=10 && col<=14))
                    || (row==7 && col>=1 && col<=5);
                boolean lip = row==11 && col==13 || row==12 && (col==3 || col==4 || col==11 || col==12)
                    || row==13 && col>=5 && col<=10 || row==14 && col>=6 && col<=9;
                if (brow || lip || (row==8 || row==9) && (col>=2 && col<=5 || col>=10 && col<=13)) {
                    u = 22 + (col+row)%4;
                    v = 23 + (col*3+row)%2;
                }
                int width = row < 5 || row == 10 || row == 15 ? 16 : 1;
                skull.texOffs(u,v).addBox(col-8,row-16,-8,width,1,0,FRONT);
                col += width-1;
            }
        }
        PartDefinition head = body.addOrReplaceChild("head",skull,PartPose.offset(0,-16,0));
        pixel(head,"mouth",21,29,0,-2.5F,-8.12F);
        for (int d : new int[]{-1,1}) {
            pixel(head,"brow"+d,19,23,d*4,-9.6F,-8.12F);
            pixel(head,"corner"+d,21,29,d*2.6F,-2.5F,-8.21F);
            pixel(head,"white"+d,65,1,d*4,-7,-8.12F);
            pixel(head,"pupil"+d,67,1,d*4,-7,-8.25F);
        }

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

                forearm.addOrReplaceChild("thumb", CubeListBuilder.create().texOffs(40,32)
                    .addBox(-.6F,-2.6F,-.6F,1.2F,3,1.2F), PartPose.offset(1,8,0));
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

        float bend = entity.bend(partialTick) * (1 - sitting);
        body.y += 5.8F * bend;
        rightLeg.y += 5.8F * bend;
        leftLeg.y += 5.8F * bend;
        rightLeg.xRot -= .87F * bend;
        leftLeg.xRot -= .87F * bend;
        rightShin.xRot += 1.74F * bend;
        leftShin.xRot += 1.74F * bend;
        body.xRot += .34F * bend;
        head.xRot -= .30F * bend;
        animate(entity,age,partialTick,eating);
    }

    private ModelPart face(String name, float w, float h) {
        ModelPart part = head.getChild(name);
        part.xScale = w;
        part.yScale = h;
        return part;
    }

    private void animate(AntoxaEntity e, float age, float partial, float eating) {
        var f = e.expression;
        float scowl = Math.max(f.anger, f.sick);
        float closed = Math.max(f.blink,Math.max(f.sleep,f.yawn*.88F));
        float eye = (1-closed)*(2 + .44F*f.alert - .45F*scowl);
        face("mouth",4.5F+f.smile-f.yawn, .65F + 2.45F*f.yawn + 1.8F*f.sick
            + eating*(.65F+.5F*Mth.sin(age*.78F)));
        for (int d : new int[]{-1,1}) {
            ModelPart brow = face("brow"+d,4.6F,.9F);
            brow.y -= f.alert*.65F;
            brow.zRot = d*(.12F*f.smile - .36F*scowl - .19F*f.alert);
            ModelPart corner = face("corner"+d,1.4F,.7F);
            corner.x = d*(2.45F + .5F*(f.smile-f.yawn));
            corner.y += .76F*(scowl-f.smile);
            corner.zRot = d*(scowl-f.smile)*.67F;
            face("white"+d,4,Math.max(.01F,eye));
            ModelPart pupil = face("pupil"+d,1.55F+closed*2.4F,Math.max(.24F,eye));
            pupil.x -= (1-closed)*(f.gaze + head.yRot*.42F);
        }
        head.yRot += f.glance;
        head.xRot += .14F*scowl - .31F*f.yawn - .08F*f.alert;
        float hands = e.strike()!=0 || e.isHighFive() || e.isAskingForFood() || e.isEatingFood() ? 0 : 1;
        float happy = f.smile * hands;
        var thumb = rightForearm.getChild("thumb");
        thumb.visible = happy > .35F;
        thumb.xRot = 2.9F;
        rightArm.xRot = Mth.lerp(happy,rightArm.xRot,-1.1F);
        rightForearm.xRot = Mth.lerp(happy,rightForearm.xRot,-1.92F);
        rightArm.yRot -= happy*.2F;
        float sick = f.sick*hands;
        body.xRot += sick*(.68F+.09F*Mth.sin(age*.56F));
        head.xRot += sick*.32F;
        float activity = f.action*hands;
        if (f.pose==AntoxaHomeGoal.CHEST || f.pose==AntoxaHomeGoal.CROPS) {
            body.xRot += activity*(f.pose==AntoxaHomeGoal.CROPS ? .44F : .22F);
            head.yRot += activity*.19F*Mth.sin(age*.08F);
        }
        for (int side : new int[]{-1,1}) {
            ModelPart arm = side < 0 ? rightArm : leftArm;
            ModelPart elbow = side < 0 ? rightForearm : leftForearm;
            if (f.pose==AntoxaHomeGoal.CRAFT || f.pose==AntoxaHomeGoal.WARM) {
                boolean craft = f.pose==AntoxaHomeGoal.CRAFT;
                float wave = side*Mth.sin(age*(craft?.48F:.13F));
                arm.xRot = Mth.lerp(activity,arm.xRot,-.74F+wave*(craft?.4F:.09F));
                elbow.xRot = Mth.lerp(activity,elbow.xRot,-.58F+wave*.12F);
                arm.yRot += activity*side*.26F;
            }
            arm.xRot = Mth.lerp(sick,arm.xRot,-.26F);
            arm.yRot = Mth.lerp(sick,arm.yRot,side*1.05F);
            elbow.xRot = Mth.lerp(sick,elbow.xRot,-1.55F);
        }
        if (e.strike()>0) {
            float t = e.strike()-1+partial;
            float weight = Mth.clamp(Math.min(t,8-t)/2,0,1);
            float hit = Mth.clamp((t-2)/2,0,1);
            rightArm.xRot = Mth.lerp(weight,rightArm.xRot,-2.85F+hit*1.85F);
            rightForearm.xRot = Mth.lerp(weight,rightForearm.xRot,-.8F+.65F*hit);
            body.yRot += weight*(.32F-.65F*hit);
        }
        root.xRot = f.sleep*Mth.HALF_PI;
        root.y = f.sleep*20;
        root.z = -f.sleep*14;
        head.xRot *= 1-f.sleep;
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
