from pathlib import Path
from datetime import datetime
import shutil
import os
import sys

ROOT = Path(__file__).resolve().parent

JAVA = ROOT / "src/main/java/ru/antoxa"

ENTITY = JAVA / "AntoxaEntity.java"
MODEL = JAVA / "AntoxaModel.java"
RENDERER = JAVA / "AntoxaRenderer.java"
LAYER = JAVA / "AntoxaFoodLayer.java"

GRADLE = ROOT / "build.gradle"

MODS = (
    ROOT
    / "src/main/resources/META-INF/mods.toml"
)

BACKUP = (
    ROOT
    / "backups"
    / ("Antoxa_" + datetime.now().strftime(
        "%Y-%m-%d_%H-%M-%S"
    ))
)


def pause():
    if os.name == "nt":
        input("\nPress Enter to exit...")


def fail(message):
    print()
    print("[ERROR]", message)
    pause()
    sys.exit(1)


def read(path):
    return path.read_text(encoding="utf-8")


def write(path, text):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")
    print("[UPDATED]", path.name)


def replace_once(text, old, new):
    if old not in text:
        fail(
            "Original code not found:\n"
            + old[:120]
            + "\nNo project files were changed."
        )

    return text.replace(old, new, 1)


print("==========================================")
print("     ANTOXA - LIVING COMPANION")
print("         UPDATE 0.2.0")
print("       FEED YOUR ANTOXA")
print("==========================================")

required = [
    ENTITY,
    MODEL,
    RENDERER,
    GRADLE,
    MODS
]

for path in required:
    if not path.exists():
        fail("File not found: " + str(path))

entity = read(ENTITY)
model = read(MODEL)
renderer = read(RENDERER)
gradle = read(GRADLE)
mods = read(MODS)

if "ANTOXA_FOOD_UPDATE" in entity:
    fail("Update 0.2.0 is already installed.")

if LAYER.exists():
    fail("AntoxaFoodLayer.java already exists.")

print()
print("[1/6] Checking source code...")

# ==========================================
# ENTITY IMPORTS
# ==========================================

entity = replace_once(
    entity,
    "package ru.antoxa;",
    """package ru.antoxa;

// ANTOXA_FOOD_UPDATE

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import net.minecraft.world.food.FoodProperties;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;

import net.minecraft.server.level.ServerLevel;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import net.minecraft.util.Mth;
import net.minecraft.nbt.CompoundTag;
"""
)

# ==========================================
# ENTITY ATTRIBUTES AND FOOD STATE
# ==========================================

entity = replace_once(
    entity,
    "    private Player companion;",
    """
    private Player companion;
    private Player foodPlayer;

    private static final int EATING_DURATION = 60;

    private static final EntityDataAccessor<Boolean> ASKING =
        SynchedEntityData.defineId(
            AntoxaEntity.class,
            EntityDataSerializers.BOOLEAN
        );

    private static final EntityDataAccessor<Boolean> EATING =
        SynchedEntityData.defineId(
            AntoxaEntity.class,
            EntityDataSerializers.BOOLEAN
        );

    private int eatingTicks = 0;

    private float requestProgress = 0.0F;
    private float oldRequestProgress = 0.0F;

    private float eatingProgress = 0.0F;
    private float oldEatingProgress = 0.0F;

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();

        entityData.define(ASKING, false);
        entityData.define(EATING, false);
    }

    public boolean isAskingForFood() {
        return entityData.get(ASKING);
    }

    public boolean isEatingFood() {
        return entityData.get(EATING);
    }

    private void setAskingForFood(boolean value) {
        entityData.set(ASKING, value);
    }

    private void setEatingFood(boolean value) {
        entityData.set(EATING, value);
    }

    public float getRequestProgress(float partialTick) {
        return Mth.lerp(
            partialTick,
            oldRequestProgress,
            requestProgress
        );
    }

    public float getEatingProgress(float partialTick) {
        return Mth.lerp(
            partialTick,
            oldEatingProgress,
            eatingProgress
        );
    }

    public boolean needsFood() {
        return isAlive()
            && getHealth() < getMaxHealth();
    }

    private static boolean isFood(
        ItemStack stack,
        LivingEntity eater
    ) {
        if (stack.isEmpty()) {
            return false;
        }

        FoodProperties food =
            stack.getFoodProperties(eater);

        return food != null
            && food.getNutrition() > 0;
    }

    private boolean holdsFood(Player player) {
        return isFood(
            player.getMainHandItem(), player
        ) || isFood(
            player.getOffhandItem(), player
        );
    }

    @Override
    public void tick() {
        super.tick();

        oldRequestProgress = requestProgress;
        oldEatingProgress = eatingProgress;

        float requestTarget =
            isAskingForFood() || isEatingFood()
            ? 1.0F : 0.0F;

        float foodTarget =
            isEatingFood() ? 1.0F : 0.0F;

        requestProgress = Mth.approach(
            requestProgress,
            requestTarget,
            0.10F
        );

        eatingProgress = Mth.approach(
            eatingProgress,
            foodTarget,
            0.10F
        );

        if (!level().isClientSide
            && isAlive()
            && isEatingFood()) {

            tickEating();
        }
    }
"""
)

# ==========================================
# AI GOALS
# ==========================================

entity = replace_once(
    entity,
    "        goalSelector.addGoal(2, new FollowPlayerGoal());",
    """
        goalSelector.addGoal(2, new FoodRequestGoal());

        goalSelector.addGoal(3, new FollowPlayerGoal());
"""
)

entity = replace_once(
    entity,
    """            3,
            new LookAtPlayerGoal(""",
    """            4,
            new LookAtPlayerGoal("""
)

entity = replace_once(
    entity,
    """            4,
            new RandomLookAroundGoal(this)""",
    """            5,
            new RandomLookAroundGoal(this)"""
)

entity = replace_once(
    entity,
    """        super.customServerAiStep();

        if (tickCount % 5 != 0) {""",
    """        super.customServerAiStep();

        if (isEatingFood()) {
            setTarget(null);
            getNavigation().stop();
            return;
        }

        if (tickCount % 5 != 0) {"""
)

# ==========================================
# FOOD MECHANICS
# ==========================================

new_entity_code = """
    private Player findFoodPlayer() {

        if (!needsFood()
            || isEatingFood()
            || getTarget() != null) {
            return null;
        }

        return level().players().stream()
            .filter(this::isValidPlayer)
            .filter(this::holdsFood)
            .filter(p -> distanceToSqr(p) <= 64.0D)
            .filter(this::hasLineOfSight)
            .min(Comparator.comparingDouble(
                p -> distanceToSqr(p)
            ))
            .orElse(null);
    }

    private boolean canRequestFoodFrom(Player player) {

        return isValidPlayer(player)
            && needsFood()
            && !isEatingFood()
            && getTarget() == null
            && holdsFood(player)
            && hasLineOfSight(player)
            && distanceToSqr(player) <= 64.0D;
    }

    private Vec3 getHandsPosition() {

        float yaw = getYHeadRot() * Mth.DEG_TO_RAD;

        return position().add(
            -Mth.sin(yaw) * 0.79D,
            1.95D,
            Mth.cos(yaw) * 0.79D
        );
    }

    private Vec3 getMouthPosition() {

        float yaw = getYHeadRot() * Mth.DEG_TO_RAD;

        return position().add(
            -Mth.sin(yaw) * 0.40D,
            2.12D,
            Mth.cos(yaw) * 0.40D
        );
    }

    private boolean clickedHands(
        Player player,
        Vec3 relativeHit
    ) {

        Vec3 center = getHandsPosition();

        AABB handsBox = AABB.ofSize(
            center,
            0.85D,
            0.65D,
            0.85D
        );

        Vec3 eye = player.getEyePosition();

        Vec3 hit = position().add(relativeHit);

        Vec3 direction = hit.subtract(eye);

        if (direction.lengthSqr() < 0.0001D) {
            return false;
        }

        Vec3 end = eye.add(
            direction.normalize().scale(
                Math.min(
                    4.5D,
                    direction.length() + 0.35D
                )
            )
        );

        return handsBox.contains(eye)
            || handsBox.clip(eye, end).isPresent();
    }

    @Override
    public InteractionResult interactAt(
        Player player,
        Vec3 location,
        InteractionHand hand
    ) {

        ItemStack offered = player.getItemInHand(hand);

        if (!isAskingForFood()
            || isEatingFood()
            || !needsFood()
            || !isFood(offered, player)
            || distanceToSqr(player) > 12.25D
            || !hasLineOfSight(player)
            || !clickedHands(player, location)) {

            return super.interactAt(
                player, location, hand
            );
        }

        if (!level().isClientSide) {

            if (player != foodPlayer
                || !canRequestFoodFrom(player)
                || requestProgress < 0.70F) {

                return InteractionResult.FAIL;
            }

            startEating(player, offered);
        }

        return InteractionResult.sidedSuccess(
            level().isClientSide
        );
    }

    private void startEating(
        Player player,
        ItemStack offered
    ) {

        ItemStack food = offered.copy();
        food.setCount(1);

        if (!player.getAbilities().instabuild) {

            offered.shrink(1);

            ItemStack remainder =
                food.getCraftingRemainingItem();

            if (remainder.isEmpty()
                && (food.is(Items.MUSHROOM_STEW)
                || food.is(Items.RABBIT_STEW)
                || food.is(Items.BEETROOT_SOUP)
                || food.is(Items.SUSPICIOUS_STEW))) {

                remainder = new ItemStack(Items.BOWL);
            }

            if (remainder.isEmpty()
                && food.is(Items.HONEY_BOTTLE)) {

                remainder =
                    new ItemStack(Items.GLASS_BOTTLE);
            }

            if (!remainder.isEmpty()) {
                if (!player.getInventory().add(remainder)) {
                    player.drop(remainder, false);
                }
            }
        }

        setItemSlot(
            EquipmentSlot.MAINHAND,
            food
        );

        setDropChance(
            EquipmentSlot.MAINHAND,
            0.0F
        );

        eatingTicks = EATING_DURATION;

        setAskingForFood(false);
        setEatingFood(true);

        companion = player;
        foodPlayer = player;

        setTarget(null);
        getNavigation().stop();

        level().playSound(
            null,
            blockPosition(),
            SoundEvents.ITEM_PICKUP,
            SoundSource.NEUTRAL,
            0.35F,
            1.15F
        );
    }

    private void tickEating() {

        getNavigation().stop();

        if (isValidPlayer(foodPlayer)) {
            getLookControl().setLookAt(
                foodPlayer, 20.0F, 20.0F
            );
        }

        if (getMainHandItem().isEmpty()) {
            eatingTicks = 0;
            setEatingFood(false);
            return;
        }

        eatingTicks--;

        if (eatingTicks < 50
            && eatingTicks > 0
            && eatingTicks % 8 == 0) {

            level().playSound(
                null,
                blockPosition(),
                SoundEvents.GENERIC_EAT,
                SoundSource.NEUTRAL,
                0.80F,
                0.90F + random.nextFloat() * 0.25F
            );

            if (level() instanceof ServerLevel server) {

                Vec3 mouth = getMouthPosition();

                server.sendParticles(
                    new ItemParticleOption(
                        ParticleTypes.ITEM,
                        getMainHandItem()
                    ),
                    mouth.x,
                    mouth.y,
                    mouth.z,
                    6,
                    0.10D,
                    0.08D,
                    0.10D,
                    0.025D
                );
            }
        }

        if (eatingTicks <= 0) {
            finishEating();
        }
    }

    private void finishEating() {

        if (!isAlive()) {
            return;
        }

        setHealth(getMaxHealth());

        setItemSlot(
            EquipmentSlot.MAINHAND,
            ItemStack.EMPTY
        );

        setEatingFood(false);
        setAskingForFood(false);

        eatingTicks = 0;
        foodPlayer = null;

        level().playSound(
            null,
            blockPosition(),
            SoundEvents.PLAYER_BURP,
            SoundSource.NEUTRAL,
            0.45F,
            1.05F
        );

        if (level() instanceof ServerLevel server) {

            server.sendParticles(
                ParticleTypes.HAPPY_VILLAGER,
                getX(),
                getY() + 1.3D,
                getZ(),
                24,
                0.40D,
                0.65D,
                0.40D,
                0.04D
            );
        }
    }

    @Override
    public void addAdditionalSaveData(
        CompoundTag tag
    ) {
        super.addAdditionalSaveData(tag);

        tag.putInt(
            "AntoxaEatingTicks",
            eatingTicks
        );
    }

    @Override
    public void readAdditionalSaveData(
        CompoundTag tag
    ) {
        super.readAdditionalSaveData(tag);

        eatingTicks = Mth.clamp(
            tag.getInt("AntoxaEatingTicks"),
            0,
            EATING_DURATION
        );

        setAskingForFood(false);

        setEatingFood(
            eatingTicks > 0
            && !getMainHandItem().isEmpty()
        );
    }

    private class FoodRequestGoal extends Goal {

        private int pathTimer = 0;

        public FoodRequestGoal() {

            setFlags(EnumSet.of(
                Goal.Flag.MOVE,
                Goal.Flag.LOOK
            ));
        }

        @Override
        public boolean canUse() {

            if (isEatingFood()) {
                return true;
            }

            foodPlayer = findFoodPlayer();

            return foodPlayer != null;
        }

        @Override
        public boolean canContinueToUse() {

            return isEatingFood()
                || canRequestFoodFrom(foodPlayer);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            pathTimer = 0;
        }

        @Override
        public void stop() {

            getNavigation().stop();

            setAskingForFood(false);

            if (!isEatingFood()) {
                foodPlayer = null;
            }
        }

        @Override
        public void tick() {

            if (isEatingFood()) {

                getNavigation().stop();
                return;
            }

            if (!canRequestFoodFrom(foodPlayer)) {

                setAskingForFood(false);
                return;
            }

            getLookControl().setLookAt(
                foodPlayer,
                30.0F,
                25.0F
            );

            double distance =
                distanceToSqr(foodPlayer);

            if (distance > 6.25D) {

                setAskingForFood(false);

                if (--pathTimer <= 0) {

                    pathTimer = 8;

                    getNavigation().moveTo(
                        foodPlayer,
                        1.05D
                    );
                }

            } else {

                getNavigation().stop();

                setAskingForFood(true);
            }
        }
    }

"""

entity = replace_once(
    entity,
    "    private class FollowPlayerGoal extends Goal {",
    new_entity_code
    + "    private class FollowPlayerGoal extends Goal {"
)

print("[2/6] Food AI prepared.")

# ==========================================
# MODEL ANIMATIONS
# ==========================================

model = replace_once(
    model,
    """        root.getAllParts().forEach(ModelPart::resetPose);""",
    """        root.getAllParts().forEach(ModelPart::resetPose);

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
            * (3.0F - 2.0F * eating);"""
)

model = replace_once(
    model,
    """        // Jump pose""",
    """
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

        // Jump pose"""
)

food_transform = """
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

"""

model = replace_once(
    model,
    """    @Override
    public void renderToBuffer(""",
    food_transform
    + """    @Override
    public void renderToBuffer("""
)

print("[3/6] Animations prepared.")

# ==========================================
# RENDER FOOD BETWEEN HANDS
# ==========================================

layer = """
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
"""

renderer = replace_once(
    renderer,
    """        super(context, new AntoxaModel(), 0.42F);""",
    """        super(context, new AntoxaModel(), 0.42F);

        this.addLayer(
            new AntoxaFoodLayer(this)
        );"""
)

print("[4/6] Food renderer prepared.")

# ==========================================
# VERSION
# ==========================================

gradle = replace_once(
    gradle,
    "version = '0.1.0'",
    "version = '0.2.0'"
)

mods = replace_once(
    mods,
    'version="0.1.0"',
    'version="0.2.0"'
)

print("[5/6] Creating backup...")

BACKUP.mkdir(parents=True, exist_ok=False)

shutil.copytree(
    ROOT / "src",
    BACKUP / "src"
)

shutil.copy2(
    GRADLE,
    BACKUP / "build.gradle"
)

print("Backup:", BACKUP)

print("[6/6] Installing update...")

write(ENTITY, entity)
write(MODEL, model)
write(RENDERER, renderer)
write(LAYER, layer.strip() + "\n")
write(GRADLE, gradle)
write(MODS, mods)

build = r"""@echo off
chcp 65001 >nul
cd /d "%~dp0"

title Antoxa 0.2.0 - Build
color 0B

echo ==========================================
echo        ANTOXA 0.2.0
echo        FEED YOUR ANTOXA
echo ==========================================
echo.

call ".\gradlew.bat" clean build --stacktrace > build_0.2.0.log 2>&1

if errorlevel 1 (
    color 0C
    echo.
    echo BUILD FAILED
    echo.
    type build_0.2.0.log
    echo.
    echo Log: build_0.2.0.log
) else (
    color 0A
    echo.
    echo BUILD SUCCESSFUL
    echo.
    echo Antoxa-1.20.1-0.2.0.jar
    echo.
    start "" "build\libs"
)

pause
"""

write(
    ROOT / "BUILD_0.2.0.bat",
    build
)

print()
print("==========================================")
print("       UPDATE 0.2.0 INSTALLED")
print("==========================================")
print()
print("New features:")
print("+ Food detection")
print("+ Food request AI")
print("+ Both arms reaching animation")
print("+ Feeding interaction")
print("+ Food item rendering")
print("+ Eating animation")
print("+ Eating sounds")
print("+ Food particles")
print("+ Full regeneration")
print()
print("Your original texture was not changed.")
print()
print("Run BUILD_0.2.0.bat")
print()

pause()