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
MAIN = JAVA / "AntoxaMod.java"

GRADLE = ROOT / "build.gradle"
MODS = ROOT / "src/main/resources/META-INF/mods.toml"

BACKUP = (
    ROOT
    / "backups"
    / ("Before_0.3.0_" +
       datetime.now().strftime("%Y-%m-%d_%H-%M-%S"))
)

changes = {}


def pause():
    if os.name == "nt":
        input("\nPress Enter to exit...")


def fail(message):
    print("\nERROR:", message)
    print("No Java files were changed.")
    pause()
    sys.exit(1)


def read(path):
    if not path.exists():
        fail("File not found: " + str(path))

    return path.read_text(encoding="utf-8")


def replace(text, old, new):
    if old not in text:
        fail("Original code not found:\n" + old[:160])

    return text.replace(old, new, 1)


def new_file(name, text):
    path = JAVA / name

    if path.exists():
        fail("File already exists: " + name)

    changes[path] = text.strip() + "\n"


print("=========================================")
print("  ANTOXA - LIVING COMPANION 0.3.0")
print("       TRUE COMPANION UPDATE")
print("=========================================")

entity = read(ENTITY)
model = read(MODEL)
renderer = read(RENDERER)
main = read(MAIN)
gradle = read(GRADLE)
mods = read(MODS)

if "ANTOXA_FOOD_UPDATE" not in entity:
    fail("Antoxa 0.2.0 is required.")

if "ANTOXA_COMMAND_UPDATE" in entity:
    fail("Update 0.3.0 is already installed.")

print("[1/8] Preparing AI and commands...")

entity = replace(
    entity,
    "package ru.antoxa;",
    """package ru.antoxa;

// ANTOXA_COMMAND_UPDATE

import java.util.UUID;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;

import net.minecraft.world.damagesource.DamageSource;

import net.minecraft.network.chat.Component;

import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
"""
)

entity = replace(
    entity,
    "    private Player companion;",
    """
    private UUID followedPlayerId;

    private final SimpleContainer pockets =
        new SimpleContainer(10);

    private static final EntityDataAccessor<Boolean> SITTING =
        SynchedEntityData.defineId(
            AntoxaEntity.class,
            EntityDataSerializers.BOOLEAN
        );

    private static final EntityDataAccessor<Boolean> RELAXED =
        SynchedEntityData.defineId(
            AntoxaEntity.class,
            EntityDataSerializers.BOOLEAN
        );

    private static final EntityDataAccessor<Boolean> HIGH_FIVE =
        SynchedEntityData.defineId(
            AntoxaEntity.class,
            EntityDataSerializers.BOOLEAN
        );

    private Player fivePlayer;

    private Mob retaliationTarget;
    private int retaliationTime;

    private int fiveTimer;

    private int slapTicks;

    private float sitProgress;
    private float previousSitProgress;

    private float fiveProgress;
    private float previousFiveProgress;

    public boolean isSittingDown() {
        return entityData.get(SITTING);
    }

    public boolean isRelaxed() {
        return entityData.get(RELAXED);
    }

    public boolean isHighFive() {
        return entityData.get(HIGH_FIVE);
    }

    public SimpleContainer getPockets() {
        return pockets;
    }

    public float getSitProgress(float partial) {
        return Mth.lerp(
            partial,
            previousSitProgress,
            sitProgress
        );
    }

    public float getFiveProgress(float partial) {
        return Mth.lerp(
            partial,
            previousFiveProgress,
            fiveProgress
        );
    }

    public float getSlapProgress(float partial) {
        if (slapTicks <= 0) {
            return 0.0F;
        }

        return Mth.sin(
            Mth.clamp(
                (10.0F - slapTicks + partial) / 10.0F,
                0.0F,
                1.0F
            ) * Mth.PI
        );
    }

    public boolean canUseCommands(Player player) {
        return player != null
            && player.isAlive()
            && !player.isSpectator()
            && isAlive()
            && level() == player.level()
            && distanceToSqr(player) <= 36.0D
            && hasLineOfSight(player);
    }

    public void openCommands(Player player) {
        if (level().isClientSide
            || !canUseCommands(player)) {
            return;
        }

        player.openMenu(
            new SimpleMenuProvider(
                (id, inventory, user) ->
                    new AntoxaCommandMenu(
                        id,
                        inventory,
                        this
                    ),
                Component.literal("Antoxa")
            )
        );
    }

    public void openPockets(Player player) {
        if (level().isClientSide
            || !canUseCommands(player)) {
            return;
        }

        player.openMenu(
            new SimpleMenuProvider(
                (id, inventory, user) ->
                    new AntoxaPocketMenu(
                        id,
                        inventory,
                        this
                    ),
                Component.literal("Карманы Антохи")
            )
        );
    }

    private void cancelHighFive() {
        entityData.set(HIGH_FIVE, false);
        fiveTimer = 0;
        fivePlayer = null;
    }

    public void executeCommand(
        Player player,
        int command
    ) {
        if (level().isClientSide
            || !canUseCommands(player)) {
            return;
        }

        if (command == 4) {
            openPockets(player);
            return;
        }

        if (isEatingFood()) {
            player.displayClientMessage(
                Component.literal("Антоха сейчас кушает"),
                true
            );
            return;
        }

        switch (command) {

            case 0 -> {
                cancelHighFive();

                followedPlayerId = player.getUUID();
                companion = player;

                entityData.set(SITTING, false);

                setAskingForFood(false);
                getNavigation().stop();
                setTarget(null);

                player.displayClientMessage(
                    Component.literal(
                        "Антоха следует за тобой"
                    ),
                    true
                );
            }

            case 1 -> {
                cancelHighFive();

                entityData.set(SITTING, true);

                setAskingForFood(false);
                foodPlayer = null;

                getNavigation().stop();

                setTarget(null);

                retaliationTarget = null;

                player.displayClientMessage(
                    Component.literal(
                        "Антоха останется здесь"
                    ),
                    true
                );
            }

            case 2 -> {
                entityData.set(
                    RELAXED,
                    !isRelaxed()
                );

                retaliationTarget = null;
                retaliationTime = 0;

                setTarget(null);
                getNavigation().stop();

                player.displayClientMessage(
                    Component.literal(
                        isRelaxed()
                            ? "Антоха расслабился"
                            : "Антоха готов к бою"
                    ),
                    true
                );
            }

            case 3 -> {
                setTarget(null);

                setAskingForFood(false);

                entityData.set(SITTING, false);
                entityData.set(HIGH_FIVE, true);

                fivePlayer = player;
                fiveTimer = 160;

                getNavigation().stop();

                getLookControl().setLookAt(
                    player,
                    60.0F,
                    60.0F
                );
            }

            default -> {
                return;
            }
        }
    }

    private Player companion;"""
)

entity = replace(
    entity,
    "        entityData.define(ASKING, false);",
    """        entityData.define(SITTING, false);
        entityData.define(RELAXED, false);
        entityData.define(HIGH_FIVE, false);

        entityData.define(ASKING, false);"""
)

entity = replace(
    entity,
    "        oldRequestProgress = requestProgress;",
    """
        previousSitProgress = sitProgress;

        previousFiveProgress = fiveProgress;

        sitProgress = Mth.approach(
            sitProgress,
            isSittingDown() ? 1.0F : 0.0F,
            0.055F
        );

        fiveProgress = Mth.approach(
            fiveProgress,
            isHighFive() ? 1.0F : 0.0F,
            0.085F
        );

        if (slapTicks > 0) {
            slapTicks--;
        }

        if (!level().isClientSide) {

            if (retaliationTime > 0) {
                retaliationTime--;
            }

            if (isHighFive()) {

                fiveTimer--;

                if (fiveTimer <= 0
                    || !isValidPlayer(fivePlayer)
                    || distanceToSqr(fivePlayer) > 36.0D) {

                    cancelHighFive();

                } else {

                    getNavigation().stop();

                    getLookControl().setLookAt(
                        fivePlayer,
                        55.0F,
                        45.0F
                    );
                }
            }
        }

        oldRequestProgress = requestProgress;"""
)

entity = replace(
    entity,
    """        goalSelector.addGoal(0, new FloatGoal(this));""",
    """        goalSelector.addGoal(0, new FloatGoal(this));

        goalSelector.addGoal(
            0,
            new CompanionPoseGoal()
        );"""
)

start = entity.find(
    "    @Override\n    protected void customServerAiStep()"
)

end = entity.find(
    "    @Override\n    public boolean canAttack(",
    start
)

if start < 0 or end < 0:
    fail("Cannot find customServerAiStep.")

entity = entity[:start] + """
    @Override
    protected void customServerAiStep() {

        super.customServerAiStep();

        if (isEatingFood()
            || isSittingDown()
            || isHighFive()) {

            getNavigation().stop();
            setTarget(null);
            return;
        }

        if (tickCount % 5 != 0) {
            return;
        }

        if (followedPlayerId != null) {

            companion = level().getPlayerByUUID(
                followedPlayerId
            );

            if (!isValidPlayer(companion)) {
                companion = null;
            }

        } else if (!isValidPlayer(companion)
            || distanceToSqr(companion) > 1024.0D) {

            companion = level().players().stream()
                .filter(this::isValidPlayer)
                .filter(p -> distanceToSqr(p) <= 576.0D)
                .filter(this::hasLineOfSight)
                .min(Comparator.comparingDouble(
                    p -> distanceToSqr(p)
                ))
                .orElse(null);
        }

        if (isRelaxed()) {

            if (retaliationTarget != null
                && retaliationTarget.isAlive()
                && retaliationTime > 0
                && retaliationTarget.level() == level()
                && distanceToSqr(retaliationTarget)
                    <= 256.0D
                && canAttack(retaliationTarget)) {

                setTarget(retaliationTarget);

            } else {

                retaliationTarget = null;
                setTarget(null);
            }

            return;
        }

        if (companion == null) {
            setTarget(null);
            return;
        }

        if (getTarget() instanceof Mob current
            && isThreat(current)) {
            return;
        }

        Mob threat = level().getEntitiesOfClass(
            Mob.class,
            companion.getBoundingBox().inflate(10.0D),
            mob -> isThreat(mob)
                && hasLineOfSight(mob)
        ).stream()
            .min(Comparator.comparingDouble(
                mob -> mob.distanceToSqr(companion)
            ))
            .orElse(null);

        setTarget(threat);
    }

    @Override
    public boolean hurt(
        DamageSource source,
        float amount
    ) {
        boolean damaged = super.hurt(
            source, amount
        );

        if (damaged
            && !level().isClientSide
            && isAlive()
            && source.getEntity() instanceof Mob attacker
            && !(attacker instanceof AntoxaEntity)
            && canAttack(attacker)) {

            if (isHighFive()) {
                cancelHighFive();
            }

            if (!isSittingDown()
                && !isEatingFood()
                && isRelaxed()) {

                retaliationTarget = attacker;
                retaliationTime = 400;

                setTarget(attacker);
            }
        }

        return damaged;
    }

    private class CompanionPoseGoal extends Goal {

        public CompanionPoseGoal() {
            setFlags(EnumSet.of(
                Goal.Flag.MOVE,
                Goal.Flag.LOOK,
                Goal.Flag.JUMP
            ));
        }

        @Override
        public boolean canUse() {
            return isSittingDown() || isHighFive();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            getNavigation().stop();
            setTarget(null);
        }

        @Override
        public void tick() {

            getNavigation().stop();

            if (isHighFive()
                && isValidPlayer(fivePlayer)) {

                getLookControl().setLookAt(
                    fivePlayer,
                    60.0F,
                    45.0F
                );

            } else if (isSittingDown()) {

                Player nearby = level().getNearestPlayer(
                    AntoxaEntity.this,
                    8.0D
                );

                if (nearby != null) {
                    getLookControl().setLookAt(
                        nearby,
                        22.0F,
                        20.0F
                    );
                }
            }
        }
    }

""" + entity[end:]

entity = replace(
    entity,
    """        if (!needsFood()
            || isEatingFood()
            || getTarget() != null) {""",
    """        if (!needsFood()
            || isSittingDown()
            || isHighFive()
            || isEatingFood()
            || getTarget() != null) {"""
)

entity = replace(
    entity,
    """        return isValidPlayer(player)
            && needsFood()""",
    """        return isValidPlayer(player)
            && !isSittingDown()
            && !isHighFive()
            && needsFood()"""
)

entity = entity.replace(
    """return isValidPlayer(companion)
                && getTarget() == null""",
    """return isValidPlayer(companion)
                && !isSittingDown()
                && !isHighFive()
                && getTarget() == null"""
)

entity = replace(
    entity,
    """        super.addAdditionalSaveData(tag);""",
    """        super.addAdditionalSaveData(tag);

        tag.putBoolean(
            "AntoxaSitting",
            isSittingDown()
        );

        tag.putBoolean(
            "AntoxaRelaxed",
            isRelaxed()
        );

        if (followedPlayerId != null) {
            tag.putUUID(
                "AntoxaFollowedPlayer",
                followedPlayerId
            );
        }

        ListTag items = new ListTag();

        for (int i = 0; i < 10; i++) {

            ItemStack stack = pockets.getItem(i);

            if (stack.isEmpty()) {
                continue;
            }

            CompoundTag item = new CompoundTag();

            item.putInt("AntoxaSlot", i);

            stack.save(item);

            items.add(item);
        }

        tag.put("AntoxaPockets", items);"""
)

entity = replace(
    entity,
    """        super.readAdditionalSaveData(tag);""",
    """        super.readAdditionalSaveData(tag);

        entityData.set(
            SITTING,
            tag.getBoolean("AntoxaSitting")
        );

        entityData.set(
            RELAXED,
            tag.getBoolean("AntoxaRelaxed")
        );

        followedPlayerId =
            tag.hasUUID("AntoxaFollowedPlayer")
                ? tag.getUUID("AntoxaFollowedPlayer")
                : null;

        pockets.clearContent();

        ListTag items = tag.getList(
            "AntoxaPockets",
            Tag.TAG_COMPOUND
        );

        for (int i = 0; i < items.size(); i++) {

            CompoundTag item = items.getCompound(i);

            int slot = item.getInt("AntoxaSlot");

            if (slot >= 0 && slot < 10) {
                pockets.setItem(
                    slot,
                    ItemStack.of(item)
                );
            }
        }"""
)

print("[2/8] Preparing interactions...")

interaction_start = entity.find(
    "    @Override\n    public InteractionResult interactAt("
)

interaction_end = entity.find(
    "    private void startEating(",
    interaction_start
)

if interaction_start < 0 or interaction_end < 0:
    fail("Cannot find interactAt method.")

entity = (
    entity[:interaction_start]
    + """
    private Vec3 getHighFivePosition() {

        float yaw = getYHeadRot() * Mth.DEG_TO_RAD;

        return position().add(
            -Mth.sin(yaw) * 0.43D
                - Mth.cos(yaw) * 0.24D,
            2.28D,
            Mth.cos(yaw) * 0.43D
                - Mth.sin(yaw) * 0.24D
        );
    }

    private boolean clickedHighFive(
        Player player,
        Vec3 relativeHit
    ) {

        Vec3 center = getHighFivePosition();

        AABB handBox = AABB.ofSize(
            center,
            0.52D,
            0.52D,
            0.52D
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
                    direction.length() + 0.50D
                )
            )
        );

        return handBox.contains(eye)
            || handBox.clip(eye, end).isPresent();
    }

    @Override
    public float getPickRadius() {
        return isHighFive()
            ? 0.18F
            : super.getPickRadius();
    }

    private void performHighFive() {

        if (!(level() instanceof ServerLevel server)) {
            return;
        }

        Vec3 hand = getHighFivePosition();

        level().broadcastEntityEvent(
            this,
            (byte) 71
        );

        server.playSound(
            null,
            hand.x,
            hand.y,
            hand.z,
            SoundEvents.PLAYER_ATTACK_KNOCKBACK,
            SoundSource.NEUTRAL,
            0.75F,
            1.65F
        );

        server.sendParticles(
            ParticleTypes.CRIT,
            hand.x,
            hand.y,
            hand.z,
            7,
            0.08D,
            0.08D,
            0.08D,
            0.035D
        );

        cancelHighFive();
    }

    @Override
    public void handleEntityEvent(byte event) {

        if (event == 71) {
            slapTicks = 10;
            return;
        }

        super.handleEntityEvent(event);
    }

    @Override
    public InteractionResult interactAt(
        Player player,
        Vec3 location,
        InteractionHand hand
    ) {

        if (!canUseCommands(player)) {
            return InteractionResult.PASS;
        }

        if (isHighFive()
            && clickedHighFive(player, location)) {

            if (!level().isClientSide) {

                if (player == fivePlayer
                    && fiveProgress >= 0.65F
                    && distanceToSqr(player) <= 16.0D) {

                    performHighFive();
                }
            }

            return InteractionResult.sidedSuccess(
                level().isClientSide
            );
        }

        if (isAskingForFood()
            && !isEatingFood()
            && needsFood()
            && distanceToSqr(player) <= 12.25D
            && clickedHands(player, location)) {

            InteractionHand foodHand = hand;

            if (!isFood(
                player.getItemInHand(foodHand),
                player
            )) {

                foodHand =
                    InteractionHand.OFF_HAND;
            }

            ItemStack food =
                player.getItemInHand(foodHand);

            if (isFood(food, player)) {

                if (!level().isClientSide
                    && foodPlayer == player
                    && canRequestFoodFrom(player)
                    && requestProgress >= 0.70F) {

                    startEating(player, food);
                }

                return InteractionResult.sidedSuccess(
                    level().isClientSide
                );
            }
        }

        if (hand == InteractionHand.MAIN_HAND) {

            if (!level().isClientSide) {
                openCommands(player);
            }

            return InteractionResult.sidedSuccess(
                level().isClientSide
            );
        }

        return InteractionResult.PASS;
    }

    @Override
    protected void dropCustomDeathLoot(
        DamageSource source,
        int looting,
        boolean recentlyHit
    ) {

        super.dropCustomDeathLoot(
            source,
            looting,
            recentlyHit
        );

        for (int i = 0; i < 10; i++) {

            ItemStack stack =
                pockets.removeItemNoUpdate(i);

            if (!stack.isEmpty()
                && !net.minecraft.world.item.enchantment
                    .EnchantmentHelper
                    .hasVanishingCurse(stack)) {

                spawnAtLocation(stack);
            }
        }
    }

"""
    + entity[interaction_end:]
)

changes[ENTITY] = entity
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
MAIN = JAVA / "AntoxaMod.java"

GRADLE = ROOT / "build.gradle"
MODS = ROOT / "src/main/resources/META-INF/mods.toml"

BACKUP = (
    ROOT
    / "backups"
    / ("Before_0.3.0_" +
       datetime.now().strftime("%Y-%m-%d_%H-%M-%S"))
)

changes = {}


def pause():
    if os.name == "nt":
        input("\nPress Enter to exit...")


def fail(message):
    print("\nERROR:", message)
    print("No Java files were changed.")
    pause()
    sys.exit(1)


def read(path):
    if not path.exists():
        fail("File not found: " + str(path))

    return path.read_text(encoding="utf-8")


def replace(text, old, new):
    if old not in text:
        fail("Original code not found:\n" + old[:160])

    return text.replace(old, new, 1)


def new_file(name, text):
    path = JAVA / name

    if path.exists():
        fail("File already exists: " + name)

    changes[path] = text.strip() + "\n"


print("=========================================")
print("  ANTOXA - LIVING COMPANION 0.3.0")
print("       TRUE COMPANION UPDATE")
print("=========================================")

entity = read(ENTITY)
model = read(MODEL)
renderer = read(RENDERER)
main = read(MAIN)
gradle = read(GRADLE)
mods = read(MODS)

if "ANTOXA_FOOD_UPDATE" not in entity:
    fail("Antoxa 0.2.0 is required.")

if "ANTOXA_COMMAND_UPDATE" in entity:
    fail("Update 0.3.0 is already installed.")

print("[1/8] Preparing AI and commands...")

entity = replace(
    entity,
    "package ru.antoxa;",
    """package ru.antoxa;

// ANTOXA_COMMAND_UPDATE

import java.util.UUID;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;

import net.minecraft.world.damagesource.DamageSource;

import net.minecraft.network.chat.Component;

import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
"""
)

entity = replace(
    entity,
    "    private Player companion;",
    """
    private UUID followedPlayerId;

    private final SimpleContainer pockets =
        new SimpleContainer(10);

    private static final EntityDataAccessor<Boolean> SITTING =
        SynchedEntityData.defineId(
            AntoxaEntity.class,
            EntityDataSerializers.BOOLEAN
        );

    private static final EntityDataAccessor<Boolean> RELAXED =
        SynchedEntityData.defineId(
            AntoxaEntity.class,
            EntityDataSerializers.BOOLEAN
        );

    private static final EntityDataAccessor<Boolean> HIGH_FIVE =
        SynchedEntityData.defineId(
            AntoxaEntity.class,
            EntityDataSerializers.BOOLEAN
        );

    private Player fivePlayer;

    private Mob retaliationTarget;
    private int retaliationTime;

    private int fiveTimer;

    private int slapTicks;

    private float sitProgress;
    private float previousSitProgress;

    private float fiveProgress;
    private float previousFiveProgress;

    public boolean isSittingDown() {
        return entityData.get(SITTING);
    }

    public boolean isRelaxed() {
        return entityData.get(RELAXED);
    }

    public boolean isHighFive() {
        return entityData.get(HIGH_FIVE);
    }

    public SimpleContainer getPockets() {
        return pockets;
    }

    public float getSitProgress(float partial) {
        return Mth.lerp(
            partial,
            previousSitProgress,
            sitProgress
        );
    }

    public float getFiveProgress(float partial) {
        return Mth.lerp(
            partial,
            previousFiveProgress,
            fiveProgress
        );
    }

    public float getSlapProgress(float partial) {
        if (slapTicks <= 0) {
            return 0.0F;
        }

        return Mth.sin(
            Mth.clamp(
                (10.0F - slapTicks + partial) / 10.0F,
                0.0F,
                1.0F
            ) * Mth.PI
        );
    }

    public boolean canUseCommands(Player player) {
        return player != null
            && player.isAlive()
            && !player.isSpectator()
            && isAlive()
            && level() == player.level()
            && distanceToSqr(player) <= 36.0D
            && hasLineOfSight(player);
    }

    public void openCommands(Player player) {
        if (level().isClientSide
            || !canUseCommands(player)) {
            return;
        }

        player.openMenu(
            new SimpleMenuProvider(
                (id, inventory, user) ->
                    new AntoxaCommandMenu(
                        id,
                        inventory,
                        this
                    ),
                Component.literal("Antoxa")
            )
        );
    }

    public void openPockets(Player player) {
        if (level().isClientSide
            || !canUseCommands(player)) {
            return;
        }

        player.openMenu(
            new SimpleMenuProvider(
                (id, inventory, user) ->
                    new AntoxaPocketMenu(
                        id,
                        inventory,
                        this
                    ),
                Component.literal("Карманы Антохи")
            )
        );
    }

    private void cancelHighFive() {
        entityData.set(HIGH_FIVE, false);
        fiveTimer = 0;
        fivePlayer = null;
    }

    public void executeCommand(
        Player player,
        int command
    ) {
        if (level().isClientSide
            || !canUseCommands(player)) {
            return;
        }

        if (command == 4) {
            openPockets(player);
            return;
        }

        if (isEatingFood()) {
            player.displayClientMessage(
                Component.literal("Антоха сейчас кушает"),
                true
            );
            return;
        }

        switch (command) {

            case 0 -> {
                cancelHighFive();

                followedPlayerId = player.getUUID();
                companion = player;

                entityData.set(SITTING, false);

                setAskingForFood(false);
                getNavigation().stop();
                setTarget(null);

                player.displayClientMessage(
                    Component.literal(
                        "Антоха следует за тобой"
                    ),
                    true
                );
            }

            case 1 -> {
                cancelHighFive();

                entityData.set(SITTING, true);

                setAskingForFood(false);
                foodPlayer = null;

                getNavigation().stop();

                setTarget(null);

                retaliationTarget = null;

                player.displayClientMessage(
                    Component.literal(
                        "Антоха останется здесь"
                    ),
                    true
                );
            }

            case 2 -> {
                entityData.set(
                    RELAXED,
                    !isRelaxed()
                );

                retaliationTarget = null;
                retaliationTime = 0;

                setTarget(null);
                getNavigation().stop();

                player.displayClientMessage(
                    Component.literal(
                        isRelaxed()
                            ? "Антоха расслабился"
                            : "Антоха готов к бою"
                    ),
                    true
                );
            }

            case 3 -> {
                setTarget(null);

                setAskingForFood(false);

                entityData.set(SITTING, false);
                entityData.set(HIGH_FIVE, true);

                fivePlayer = player;
                fiveTimer = 160;

                getNavigation().stop();

                getLookControl().setLookAt(
                    player,
                    60.0F,
                    60.0F
                );
            }

            default -> {
                return;
            }
        }
    }

    private Player companion;"""
)

entity = replace(
    entity,
    "        entityData.define(ASKING, false);",
    """        entityData.define(SITTING, false);
        entityData.define(RELAXED, false);
        entityData.define(HIGH_FIVE, false);

        entityData.define(ASKING, false);"""
)

entity = replace(
    entity,
    "        oldRequestProgress = requestProgress;",
    """
        previousSitProgress = sitProgress;

        previousFiveProgress = fiveProgress;

        sitProgress = Mth.approach(
            sitProgress,
            isSittingDown() ? 1.0F : 0.0F,
            0.055F
        );

        fiveProgress = Mth.approach(
            fiveProgress,
            isHighFive() ? 1.0F : 0.0F,
            0.085F
        );

        if (slapTicks > 0) {
            slapTicks--;
        }

        if (!level().isClientSide) {

            if (retaliationTime > 0) {
                retaliationTime--;
            }

            if (isHighFive()) {

                fiveTimer--;

                if (fiveTimer <= 0
                    || !isValidPlayer(fivePlayer)
                    || distanceToSqr(fivePlayer) > 36.0D) {

                    cancelHighFive();

                } else {

                    getNavigation().stop();

                    getLookControl().setLookAt(
                        fivePlayer,
                        55.0F,
                        45.0F
                    );
                }
            }
        }

        oldRequestProgress = requestProgress;"""
)

entity = replace(
    entity,
    """        goalSelector.addGoal(0, new FloatGoal(this));""",
    """        goalSelector.addGoal(0, new FloatGoal(this));

        goalSelector.addGoal(
            0,
            new CompanionPoseGoal()
        );"""
)

start = entity.find(
    "    @Override\n    protected void customServerAiStep()"
)

end = entity.find(
    "    @Override\n    public boolean canAttack(",
    start
)

if start < 0 or end < 0:
    fail("Cannot find customServerAiStep.")

entity = entity[:start] + """
    @Override
    protected void customServerAiStep() {

        super.customServerAiStep();

        if (isEatingFood()
            || isSittingDown()
            || isHighFive()) {

            getNavigation().stop();
            setTarget(null);
            return;
        }

        if (tickCount % 5 != 0) {
            return;
        }

        if (followedPlayerId != null) {

            companion = level().getPlayerByUUID(
                followedPlayerId
            );

            if (!isValidPlayer(companion)) {
                companion = null;
            }

        } else if (!isValidPlayer(companion)
            || distanceToSqr(companion) > 1024.0D) {

            companion = level().players().stream()
                .filter(this::isValidPlayer)
                .filter(p -> distanceToSqr(p) <= 576.0D)
                .filter(this::hasLineOfSight)
                .min(Comparator.comparingDouble(
                    p -> distanceToSqr(p)
                ))
                .orElse(null);
        }

        if (isRelaxed()) {

            if (retaliationTarget != null
                && retaliationTarget.isAlive()
                && retaliationTime > 0
                && retaliationTarget.level() == level()
                && distanceToSqr(retaliationTarget)
                    <= 256.0D
                && canAttack(retaliationTarget)) {

                setTarget(retaliationTarget);

            } else {

                retaliationTarget = null;
                setTarget(null);
            }

            return;
        }

        if (companion == null) {
            setTarget(null);
            return;
        }

        if (getTarget() instanceof Mob current
            && isThreat(current)) {
            return;
        }

        Mob threat = level().getEntitiesOfClass(
            Mob.class,
            companion.getBoundingBox().inflate(10.0D),
            mob -> isThreat(mob)
                && hasLineOfSight(mob)
        ).stream()
            .min(Comparator.comparingDouble(
                mob -> mob.distanceToSqr(companion)
            ))
            .orElse(null);

        setTarget(threat);
    }

    @Override
    public boolean hurt(
        DamageSource source,
        float amount
    ) {
        boolean damaged = super.hurt(
            source, amount
        );

        if (damaged
            && !level().isClientSide
            && isAlive()
            && source.getEntity() instanceof Mob attacker
            && !(attacker instanceof AntoxaEntity)
            && canAttack(attacker)) {

            if (isHighFive()) {
                cancelHighFive();
            }

            if (!isSittingDown()
                && !isEatingFood()
                && isRelaxed()) {

                retaliationTarget = attacker;
                retaliationTime = 400;

                setTarget(attacker);
            }
        }

        return damaged;
    }

    private class CompanionPoseGoal extends Goal {

        public CompanionPoseGoal() {
            setFlags(EnumSet.of(
                Goal.Flag.MOVE,
                Goal.Flag.LOOK,
                Goal.Flag.JUMP
            ));
        }

        @Override
        public boolean canUse() {
            return isSittingDown() || isHighFive();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            getNavigation().stop();
            setTarget(null);
        }

        @Override
        public void tick() {

            getNavigation().stop();

            if (isHighFive()
                && isValidPlayer(fivePlayer)) {

                getLookControl().setLookAt(
                    fivePlayer,
                    60.0F,
                    45.0F
                );

            } else if (isSittingDown()) {

                Player nearby = level().getNearestPlayer(
                    AntoxaEntity.this,
                    8.0D
                );

                if (nearby != null) {
                    getLookControl().setLookAt(
                        nearby,
                        22.0F,
                        20.0F
                    );
                }
            }
        }
    }

""" + entity[end:]

entity = replace(
    entity,
    """        if (!needsFood()
            || isEatingFood()
            || getTarget() != null) {""",
    """        if (!needsFood()
            || isSittingDown()
            || isHighFive()
            || isEatingFood()
            || getTarget() != null) {"""
)

entity = replace(
    entity,
    """        return isValidPlayer(player)
            && needsFood()""",
    """        return isValidPlayer(player)
            && !isSittingDown()
            && !isHighFive()
            && needsFood()"""
)

entity = entity.replace(
    """return isValidPlayer(companion)
                && getTarget() == null""",
    """return isValidPlayer(companion)
                && !isSittingDown()
                && !isHighFive()
                && getTarget() == null"""
)

entity = replace(
    entity,
    """        super.addAdditionalSaveData(tag);""",
    """        super.addAdditionalSaveData(tag);

        tag.putBoolean(
            "AntoxaSitting",
            isSittingDown()
        );

        tag.putBoolean(
            "AntoxaRelaxed",
            isRelaxed()
        );

        if (followedPlayerId != null) {
            tag.putUUID(
                "AntoxaFollowedPlayer",
                followedPlayerId
            );
        }

        ListTag items = new ListTag();

        for (int i = 0; i < 10; i++) {

            ItemStack stack = pockets.getItem(i);

            if (stack.isEmpty()) {
                continue;
            }

            CompoundTag item = new CompoundTag();

            item.putInt("AntoxaSlot", i);

            stack.save(item);

            items.add(item);
        }

        tag.put("AntoxaPockets", items);"""
)

entity = replace(
    entity,
    """        super.readAdditionalSaveData(tag);""",
    """        super.readAdditionalSaveData(tag);

        entityData.set(
            SITTING,
            tag.getBoolean("AntoxaSitting")
        );

        entityData.set(
            RELAXED,
            tag.getBoolean("AntoxaRelaxed")
        );

        followedPlayerId =
            tag.hasUUID("AntoxaFollowedPlayer")
                ? tag.getUUID("AntoxaFollowedPlayer")
                : null;

        pockets.clearContent();

        ListTag items = tag.getList(
            "AntoxaPockets",
            Tag.TAG_COMPOUND
        );

        for (int i = 0; i < items.size(); i++) {

            CompoundTag item = items.getCompound(i);

            int slot = item.getInt("AntoxaSlot");

            if (slot >= 0 && slot < 10) {
                pockets.setItem(
                    slot,
                    ItemStack.of(item)
                );
            }
        }"""
)

print("[2/8] Preparing interactions...")

interaction_start = entity.find(
    "    @Override\n    public InteractionResult interactAt("
)

interaction_end = entity.find(
    "    private void startEating(",
    interaction_start
)

if interaction_start < 0 or interaction_end < 0:
    fail("Cannot find interactAt method.")

entity = (
    entity[:interaction_start]
    + """
    private Vec3 getHighFivePosition() {

        float yaw = getYHeadRot() * Mth.DEG_TO_RAD;

        return position().add(
            -Mth.sin(yaw) * 0.43D
                - Mth.cos(yaw) * 0.24D,
            2.28D,
            Mth.cos(yaw) * 0.43D
                - Mth.sin(yaw) * 0.24D
        );
    }

    private boolean clickedHighFive(
        Player player,
        Vec3 relativeHit
    ) {

        Vec3 center = getHighFivePosition();

        AABB handBox = AABB.ofSize(
            center,
            0.52D,
            0.52D,
            0.52D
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
                    direction.length() + 0.50D
                )
            )
        );

        return handBox.contains(eye)
            || handBox.clip(eye, end).isPresent();
    }

    @Override
    public float getPickRadius() {
        return isHighFive()
            ? 0.18F
            : super.getPickRadius();
    }

    private void performHighFive() {

        if (!(level() instanceof ServerLevel server)) {
            return;
        }

        Vec3 hand = getHighFivePosition();

        level().broadcastEntityEvent(
            this,
            (byte) 71
        );

        server.playSound(
            null,
            hand.x,
            hand.y,
            hand.z,
            SoundEvents.PLAYER_ATTACK_KNOCKBACK,
            SoundSource.NEUTRAL,
            0.75F,
            1.65F
        );

        server.sendParticles(
            ParticleTypes.CRIT,
            hand.x,
            hand.y,
            hand.z,
            7,
            0.08D,
            0.08D,
            0.08D,
            0.035D
        );

        cancelHighFive();
    }

    @Override
    public void handleEntityEvent(byte event) {

        if (event == 71) {
            slapTicks = 10;
            return;
        }

        super.handleEntityEvent(event);
    }

    @Override
    public InteractionResult interactAt(
        Player player,
        Vec3 location,
        InteractionHand hand
    ) {

        if (!canUseCommands(player)) {
            return InteractionResult.PASS;
        }

        if (isHighFive()
            && clickedHighFive(player, location)) {

            if (!level().isClientSide) {

                if (player == fivePlayer
                    && fiveProgress >= 0.65F
                    && distanceToSqr(player) <= 16.0D) {

                    performHighFive();
                }
            }

            return InteractionResult.sidedSuccess(
                level().isClientSide
            );
        }

        if (isAskingForFood()
            && !isEatingFood()
            && needsFood()
            && distanceToSqr(player) <= 12.25D
            && clickedHands(player, location)) {

            InteractionHand foodHand = hand;

            if (!isFood(
                player.getItemInHand(foodHand),
                player
            )) {

                foodHand =
                    InteractionHand.OFF_HAND;
            }

            ItemStack food =
                player.getItemInHand(foodHand);

            if (isFood(food, player)) {

                if (!level().isClientSide
                    && foodPlayer == player
                    && canRequestFoodFrom(player)
                    && requestProgress >= 0.70F) {

                    startEating(player, food);
                }

                return InteractionResult.sidedSuccess(
                    level().isClientSide
                );
            }
        }

        if (hand == InteractionHand.MAIN_HAND) {

            if (!level().isClientSide) {
                openCommands(player);
            }

            return InteractionResult.sidedSuccess(
                level().isClientSide
            );
        }

        return InteractionResult.PASS;
    }

    @Override
    protected void dropCustomDeathLoot(
        DamageSource source,
        int looting,
        boolean recentlyHit
    ) {

        super.dropCustomDeathLoot(
            source,
            looting,
            recentlyHit
        );

        for (int i = 0; i < 10; i++) {

            ItemStack stack =
                pockets.removeItemNoUpdate(i);

            if (!stack.isEmpty()
                && !net.minecraft.world.item.enchantment
                    .EnchantmentHelper
                    .hasVanishingCurse(stack)) {

                spawnAtLocation(stack);
            }
        }
    }

"""
    + entity[interaction_end:]
)

changes[ENTITY] = entity
print("[4/8] Preparing graphical interfaces...")

new_file("AntoxaClient.java", """
package ru.antoxa;

import net.minecraft.client.gui.screens.MenuScreens;

import net.minecraftforge.api.distmarker.Dist;

import net.minecraftforge.eventbus.api.SubscribeEvent;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(
    modid = AntoxaMod.ID,
    bus = Mod.EventBusSubscriber.Bus.MOD,
    value = Dist.CLIENT
)
public final class AntoxaClient {

    @SubscribeEvent
    public static void setup(
        FMLClientSetupEvent event
    ) {
        event.enqueueWork(() -> {

            MenuScreens.register(
                AntoxaMenus.COMMANDS.get(),
                AntoxaCommandScreen::new
            );

            MenuScreens.register(
                AntoxaMenus.POCKETS.get(),
                AntoxaPocketScreen::new
            );
        });
    }

    private AntoxaClient() {
    }
}
""")

new_file("AntoxaCommandScreen.java", """
package ru.antoxa;

import net.minecraft.client.gui.GuiGraphics;

import net.minecraft.client.gui.components.Button;

import net.minecraft.client.gui.screens.inventory
    .AbstractContainerScreen;

import net.minecraft.network.chat.Component;

import net.minecraft.world.entity.player.Inventory;

public class AntoxaCommandScreen
    extends AbstractContainerScreen<AntoxaCommandMenu> {

    private Button combatButton;

    public AntoxaCommandScreen(
        AntoxaCommandMenu menu,
        Inventory inventory,
        Component title
    ) {
        super(menu, inventory, title);

        imageWidth = 202;
        imageHeight = 190;
    }

    private void send(int id) {

        if (minecraft != null
            && minecraft.gameMode != null) {

            minecraft.gameMode
                .handleInventoryButtonClick(
                    menu.containerId,
                    id
                );
        }
    }

    private Button button(
        String label,
        int y,
        int id
    ) {
        return addRenderableWidget(
            Button.builder(
                Component.literal(label),
                pressed -> send(id)
            )
            .bounds(
                leftPos + 15,
                topPos + y,
                172,
                20
            )
            .build()
        );
    }

    @Override
    protected void init() {

        super.init();

        button("Следуй за мной", 46, 0);

        button("Стой на месте", 70, 1);

        combatButton = button(
            menu.isRelaxed()
                ? "Приготовься"
                : "Расслабься",
            94,
            2
        );

        button("Дай 5!", 118, 3);

        button("Покажи карманы", 150, 4);
    }

    @Override
    protected void containerTick() {

        super.containerTick();

        if (combatButton != null) {

            combatButton.setMessage(
                Component.literal(
                    menu.isRelaxed()
                        ? "Приготовься"
                        : "Расслабься"
                )
            );
        }
    }

    @Override
    protected void renderBg(
        GuiGraphics graphics,
        float partialTick,
        int mouseX,
        int mouseY
    ) {

        int x = leftPos;
        int y = topPos;

        graphics.fill(
            x - 2,
            y - 2,
            x + imageWidth + 2,
            y + imageHeight + 2,
            0xFF15131C
        );

        graphics.fill(
            x,
            y,
            x + imageWidth,
            y + imageHeight,
            0xEE252330
        );

        graphics.fill(
            x,
            y,
            x + imageWidth,
            y + 3,
            0xFFAD5683
        );

        graphics.fill(
            x + 15,
            y + 143,
            x + imageWidth - 15,
            y + 144,
            0xFF655168
        );
    }

    @Override
    protected void renderLabels(
        GuiGraphics graphics,
        int mouseX,
        int mouseY
    ) {

        graphics.drawCenteredString(
            font,
            "Antoxa",
            imageWidth / 2,
            10,
            0xFFFFD58B
        );

        graphics.drawCenteredString(
            font,
            "Меню команд",
            imageWidth / 2,
            24,
            0xFFE2DCE8
        );

        String state =
            menu.isSitting()
                ? "Сидит"
                : "Свободен";

        String mode =
            menu.isRelaxed()
                ? "Мирный"
                : "Защита";

        graphics.drawCenteredString(
            font,
            state + "  |  " + mode,
            imageWidth / 2,
            176,
            0xFFB5C4BA
        );
    }

    @Override
    public void render(
        GuiGraphics graphics,
        int mouseX,
        int mouseY,
        float partialTick
    ) {

        renderBackground(graphics);

        super.render(
            graphics,
            mouseX,
            mouseY,
            partialTick
        );

        renderTooltip(
            graphics,
            mouseX,
            mouseY
        );
    }
}
""")

new_file("AntoxaPocketScreen.java", """
package ru.antoxa;

import net.minecraft.client.gui.GuiGraphics;

import net.minecraft.client.gui.screens.inventory
    .AbstractContainerScreen;

import net.minecraft.network.chat.Component;

import net.minecraft.world.entity.player.Inventory;

import net.minecraft.world.inventory.Slot;

public class AntoxaPocketScreen
    extends AbstractContainerScreen<AntoxaPocketMenu> {

    public AntoxaPocketScreen(
        AntoxaPocketMenu menu,
        Inventory inventory,
        Component title
    ) {
        super(menu, inventory, title);

        imageWidth = 176;
        imageHeight = 194;
    }

    private void drawSlot(
        GuiGraphics graphics,
        int x,
        int y
    ) {

        graphics.fill(
            x - 1,
            y - 1,
            x + 17,
            y + 17,
            0xFF373737
        );

        graphics.fill(
            x,
            y,
            x + 17,
            y + 17,
            0xFFFFFFFF
        );

        graphics.fill(
            x,
            y,
            x + 16,
            y + 16,
            0xFF8B8B8B
        );
    }

    @Override
    protected void renderBg(
        GuiGraphics graphics,
        float partialTick,
        int mouseX,
        int mouseY
    ) {

        int x = leftPos;
        int y = topPos;

        graphics.fill(
            x - 2,
            y - 2,
            x + imageWidth + 2,
            y + imageHeight + 2,
            0xFF151515
        );

        graphics.fill(
            x,
            y,
            x + imageWidth,
            y + imageHeight,
            0xFFC6C6C6
        );

        graphics.fill(
            x + 2,
            y + 2,
            x + imageWidth - 2,
            y + 4,
            0xFFFFFFFF
        );

        graphics.fill(
            x + 3,
            y + 95,
            x + imageWidth - 3,
            y + 96,
            0xFF999999
        );

        for (Slot slot : menu.slots) {

            drawSlot(
                graphics,
                x + slot.x,
                y + slot.y
            );
        }
    }

    @Override
    protected void renderLabels(
        GuiGraphics graphics,
        int mouseX,
        int mouseY
    ) {

        graphics.drawCenteredString(
            font,
            "Карманы Антохи",
            imageWidth / 2,
            7,
            0xFF343434
        );

        graphics.drawString(
            font,
            "Шлем",
            32,
            24,
            0xFF404040,
            false
        );

        graphics.drawString(
            font,
            "Торс",
            32,
            42,
            0xFF404040,
            false
        );

        graphics.drawString(
            font,
            "Ноги",
            32,
            60,
            0xFF404040,
            false
        );

        graphics.drawString(
            font,
            "Сапоги",
            32,
            78,
            0xFF404040,
            false
        );

        graphics.drawString(
            font,
            "Личные вещи",
            76,
            23,
            0xFF404040,
            false
        );

        graphics.drawString(
            font,
            "Инвентарь",
            8,
            100,
            0xFF404040,
            false
        );
    }

    @Override
    public void render(
        GuiGraphics graphics,
        int mouseX,
        int mouseY,
        float partialTick
    ) {

        renderBackground(graphics);

        super.render(
            graphics,
            mouseX,
            mouseY,
            partialTick
        );

        renderTooltip(
            graphics,
            mouseX,
            mouseY
        );
    }
}
""")
print("[5/8] Preparing new animations...")

model = replace(
    model,
    "    private final ModelPart root;",
    """    private final ModelPart root;

    private final ModelPart palm;

    public ModelPart getRootPart() {
        return root;
    }"""
)

model = replace(
    model,
    """        leftForearm = leftArm.getChild("forearm");""",
    """        leftForearm = leftArm.getChild("forearm");

        palm = rightForearm.getChild("palm");"""
)

model = replace(
    model,
    """            arm.addOrReplaceChild(
                "forearm",""",
    """            PartDefinition forearm =
                arm.addOrReplaceChild(
                "forearm","""
)

model = replace(
    model,
    """            PartDefinition leg = root.addOrReplaceChild(""",
    """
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

            PartDefinition leg = root.addOrReplaceChild("""
)

model = replace(
    model,
    """        root.getAllParts().forEach(ModelPart::resetPose);""",
    """        root.getAllParts().forEach(ModelPart::resetPose);

        palm.visible = false;"""
)

animation = """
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
"""

anchor = "\n    }\n\n\n    public void translateToFood("

if anchor not in model:

    idx = model.find(
        "    public void translateToFood("
    )

    if idx < 0:
        fail("Food animation method not found.")

    before = model[:idx]

    end = before.rfind("\n    }")

    if end < 0:
        fail("Cannot locate setupAnim ending.")

    model = (
        model[:end]
        + "\n"
        + animation
        + model[end:]
    )

else:

    model = replace(
        model,
        anchor,
        "\n" + animation + anchor
    )

changes[MODEL] = model
print("[6/8] Preparing armor renderer...")

renderer = replace(
    renderer,
    """        this.addLayer(
            new AntoxaFoodLayer(this)
        );""",
    """        this.addLayer(
            new AntoxaArmorLayer(this)
        );

        this.addLayer(
            new AntoxaFoodLayer(this)
        );"""
)

changes[RENDERER] = renderer

new_file("AntoxaArmorLayer.java", """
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
""")
print("[7/8] Preparing version information...")

gradle = replace(
    gradle,
    "version = '0.2.0'",
    "version = '0.3.0'"
)

mods = replace(
    mods,
    'version="0.2.0"',
    'version="0.3.0"'
)

changes[GRADLE] = gradle
changes[MODS] = mods

build_script = r"""@echo off
chcp 65001 >nul
cd /d "%~dp0"

title Antoxa 0.3.0 - True Companion
color 0B

echo ==========================================
echo          ANTOXA 0.3.0
echo       TRUE COMPANION UPDATE
echo ==========================================
echo.
echo Compiling Forge project...
echo Please wait.
echo.

call ".\gradlew.bat" clean build --stacktrace > build_0.3.0.log 2>&1

if errorlevel 1 (
    color 0C

    echo.
    echo ==========================================
    echo             BUILD FAILED
    echo ==========================================
    echo.

    type build_0.3.0.log

    echo.
    echo Log saved to build_0.3.0.log

) else (

    color 0A

    echo.
    echo ==========================================
    echo           BUILD SUCCESSFUL
    echo ==========================================
    echo.
    echo Antoxa-1.20.1-0.3.0.jar

    start "" "build\libs"
)

pause
"""

changes[ROOT / "BUILD_0.3.0.bat"] = build_script

print("Creating backup...")

BACKUP.mkdir(
    parents=True,
    exist_ok=False
)

shutil.copytree(
    ROOT / "src",
    BACKUP / "src"
)

shutil.copy2(
    GRADLE,
    BACKUP / "build.gradle"
)

print("Backup:", BACKUP)

print("[8/8] Installing update...")

try:

    for path, content in changes.items():

        path.parent.mkdir(
            parents=True,
            exist_ok=True
        )

        path.write_text(
            content,
            encoding="utf-8"
        )

        print("[UPDATED]", path.name)

except Exception as error:

    print()
    print("Installation error:", error)
    print("Backup saved at:", BACKUP)

    pause()
    sys.exit(1)

print()
print("==========================================")
print("        ANTOXA 0.3.0 INSTALLED")
print("==========================================")
print()
print("+ Command menu")
print("+ Follow command")
print("+ Sitting animation")
print("+ Relaxed mode")
print("+ Defensive mode")
print("+ High five interaction")
print("+ High five animation")
print("+ Hand slap sound")
print("+ Personal inventory")
print("+ 10 storage slots")
print("+ 4 armor slots")
print("+ Armor rendering")
print("+ Persistent inventory")
print("+ Persistent behavior")
print()
print("Your texture was not modified.")
print()
print("Next step: BUILD_0.3.0.bat")
print()

pause()