package ru.antoxa;

// ANTOXA_COMMAND_UPDATE

import java.util.UUID;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.level.PathNavigationRegion;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraftforge.network.NetworkHooks;

import net.minecraft.world.damagesource.DamageSource;

import net.minecraft.network.chat.Component;

import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;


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
import net.minecraft.server.level.ServerPlayer;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import net.minecraft.util.Mth;
import net.minecraft.nbt.CompoundTag;


import java.util.Comparator;
import java.util.EnumSet;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;

import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;

import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class AntoxaEntity extends PathfinderMob {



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

        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(
                serverPlayer,
                new SimpleMenuProvider(
                    (id, inventory, user) ->
                        new AntoxaCommandMenu(id, inventory, this),
                    Component.translatable("entity.antoxa.antoxa")
                ),
                data -> data.writeVarInt(getId())
            );
        }
    }

    public void openPockets(Player player) {
        if (level().isClientSide
            || !canUseCommands(player)) {
            return;
        }

        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(
                serverPlayer,
                new SimpleMenuProvider(
                    (id, inventory, user) ->
                        new AntoxaPocketMenu(id, inventory, this),
                    Component.translatable("antoxa.pockets")
                ),
                data -> data.writeVarInt(getId())
            );
        }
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
                Component.translatable("antoxa.eating"),
                true
            );
            return;
        }

        commandUntil = tickCount + 100;
        homePose(0);
        react(0, 0);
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
                    Component.translatable(
                        "antoxa.following"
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
                    Component.translatable(
                        "antoxa.staying"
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
                    Component.translatable(
                        isRelaxed()
                            ? "antoxa.calm"
                            : "antoxa.ready"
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

    private static final EntityDataAccessor<Integer> HOME =
        SynchedEntityData.defineId(AntoxaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ALERT =
        SynchedEntityData.defineId(AntoxaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> IDLE =
        SynchedEntityData.defineId(AntoxaEntity.class, EntityDataSerializers.INT);
    private int nextIdle = 160, idleEnd;
    private static final EntityDataAccessor<Boolean> ARMED =
        SynchedEntityData.defineId(AntoxaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int ALERT_RANGE = 20;
    private Mob danger;
    private int commandUntil;
    boolean homeTravel;

    int homePose() { return entityData.get(HOME); }
    void homePose(int kind) { entityData.set(HOME,kind); }
    boolean alert() { return entityData.get(ALERT); }

    ServerPlayer homeOwner() {
        if (followedPlayerId == null || !(companion instanceof ServerPlayer owner)
            || !followedPlayerId.equals(owner.getUUID()) || !isValidPlayer(owner)
            || isSittingDown() || isHighFive() || isEatingFood() || isAskingForFood()
            || isOnFire() || isInWater() || getTarget() != null || alert()
            || tickCount < commandUntil || reaction() != 0) return null;
        return owner;
    }

    private boolean mustFollow() {
        ServerPlayer owner = homeOwner();
        return AntoxaHomeGoal.homeOf(this,owner) == null || (!owner.isSleeping()
            && distanceToSqr(owner) > Mth.square(AntoxaHomeGoal.FOLLOW_DISTANCE));
    }

    int idle() { return entityData.get(IDLE); }

    private void updateIdle() {
        boolean free = getTarget() == null && !handsBusy() && !alert() && reaction() == 0
            && getNavigation().isDone() && onGround();
        if (!free || tickCount >= idleEnd) entityData.set(IDLE, 0);
        if (free && tickCount >= nextIdle) {
            entityData.set(IDLE, random.nextInt(3) == 0 ? 1 : 2);
            idleEnd = tickCount + 56;
            nextIdle = tickCount + 200 + random.nextInt(320);
        }
    }

    private void watchThreats() {
        if ((tickCount + getId()) % 12 == 0) {
            danger = level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(ALERT_RANGE),
                m -> m instanceof Enemy && m.isAlive() && distanceToSqr(m) <= ALERT_RANGE * ALERT_RANGE
                    && (!(m instanceof NeutralMob) || m.getTarget() == this || companion != null && m.getTarget() == companion)
                    && hasLineOfSight(m)).stream().min(Comparator.comparingDouble(m -> distanceToSqr(m))).orElse(null);
        }
        if (danger != null && (!danger.isAlive() || danger.level() != level() || distanceToSqr(danger) > ALERT_RANGE * ALERT_RANGE))
            danger = null;
        entityData.set(ALERT, danger != null);
        if (danger != null && !isEatingFood() && !isHighFive() && getTarget() == null)
            getLookControl().setLookAt(danger, 35, 28);
    }

    private static final EntityDataAccessor<ItemStack> MEAL =
        SynchedEntityData.defineId(AntoxaEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> REACTION =
        SynchedEntityData.defineId(AntoxaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STRIKE =
        SynchedEntityData.defineId(AntoxaEntity.class, EntityDataSerializers.INT);
    private int nextAttack, strikeStart, strikeLength;
    private LivingEntity windingUp;
    private ItemStack drawn = ItemStack.EMPTY;
    private int reactionTicks;
    static final int SMILE = 1, FROWN = 2, SICK = 3;

    boolean showWeapon() {
        return (alert() || entityData.get(ARMED) || strike() > 0)
            && !getMainHandItem().isEmpty() && !handsBusy();
    }

    boolean handsBusy() {
        return homePose() != 0 || isEatingFood() || isAskingForFood() || isHighFive() || reaction() == SMILE || reaction() == SICK;
    }

    ItemStack meal() { return entityData.get(MEAL); }
    int reaction() { return entityData.get(REACTION); }
    int strike() { return entityData.get(STRIKE); }

    static int taste(ItemStack stack) {
        if (stack.is(Items.ROTTEN_FLESH)) return SICK;
        if (stack.is(COOKED)) return SMILE;
        if (stack.is(RAW)) return FROWN;
        return 0;
    }

    private static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> COOKED =
        net.minecraft.tags.ItemTags.create(new net.minecraft.resources.ResourceLocation("antoxa", "cooked_meat_or_fish"));
    private static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> RAW =
        net.minecraft.tags.ItemTags.create(new net.minecraft.resources.ResourceLocation("antoxa", "raw_meat_or_fish"));

    private void react(int type, int ticks) {
        entityData.set(REACTION, type);
        reactionTicks = ticks;
    }

    final AntoxaExpression expression = new AntoxaExpression();

    private void updateAction() {
        entityData.set(ARMED, getTarget() != null && getTarget().isAlive());
        if (reaction() != 0 && (--reactionTicks <= 0 || getTarget() != null && reaction() != FROWN || isHighFive() || isAskingForFood())) {
            react(0, 0);
        }
        if (reaction() == SICK && reactionTicks >= 12 && reactionTicks <= 30 && reactionTicks % 3 == 0) {
            Vec3 p = getMouthPosition().add(getLookAngle().scale(0.6)).add(0, -0.55, 0);
            ((ServerLevel)level()).sendParticles(ParticleTypes.ITEM_SLIME, p.x, p.y, p.z, 9, .09, .12, .09, .08);
            if (reactionTicks == 30) playSound(SoundEvents.PLAYER_BURP, 0.75F, 0.52F);
        }
        if (strike() == 0) return;
        if (windingUp == null || getTarget() != windingUp || !windingUp.isAlive() || getMainHandItem() != drawn ||
            isHighFive() || isEatingFood()) {
            cancelStrike();
            return;
        }
        int previous = strike();
        int frame = 1 + 8 * (tickCount - strikeStart) / strikeLength;
        entityData.set(STRIKE, frame);
        if (previous < 5 && frame >= 5 && distanceToSqr(windingUp) <= 4 && hasLineOfSight(windingUp) && canAttack(windingUp)) {
            if (doHurtTarget(windingUp)) drawn.getItem().hurtEnemy(drawn, windingUp, this);
        }
        if (frame >= 9) cancelStrike();
    }

    private void cancelStrike() {
        windingUp = null;
        drawn = ItemStack.EMPTY;
        entityData.set(STRIKE, 0);
    }

    private static final EntityDataAccessor<Integer> DUCK =
        SynchedEntityData.defineId(AntoxaEntity.class, EntityDataSerializers.INT);
    private static final int BEND_TICKS = 5;
    private int clearTicks;
    private float oldBend;

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new GroundPathNavigation(this, level) {
            @Override
            protected PathFinder createPathFinder(int limit) {
                nodeEvaluator = new WalkNodeEvaluator() {
                    @Override
                    public void prepare(PathNavigationRegion region, Mob mob) {
                        super.prepare(region, mob);
                        entityHeight = 2;
                    }
                };
                nodeEvaluator.setCanPassDoors(true);
                nodeEvaluator.setCanOpenDoors(true);
                return new PathFinder(nodeEvaluator, limit);
            }
        };
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(0.72F - .13F * bend(), 3F - 1.12F * bend());
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return size.height * 0.91F;
    }

    private float bend() {
        return entityData.get(DUCK) / (float) BEND_TICKS;
    }

    public float bend(float partial) {
        return Mth.lerp(partial, oldBend, bend());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DUCK.equals(key)) refreshDimensions();
    }

    private void updateClearance() {
        int step = entityData.get(DUCK);
        AABB headroom = getBoundingBox().setMinY(getY() + 1.88).setMaxY(getY() + 3).deflate(0.001);
        boolean blocked = !level().noCollision(this, headroom);
        // Keep shoulders tucked until the full standing box fits past a door leaf.
        if (step > 0 && !blocked) {
            AABB standing = new AABB(getX()-.36, getY()+.001, getZ()-.36, getX()+.36, getY()+3, getZ()+.36);
            blocked = !level().noCollision(this, standing);
        }
        Vec3 ahead = getDeltaMovement().multiply(1, 0, 1);
        var path = getNavigation().getPath();
        if (path != null && !path.isDone()) {
            ahead = path.getNextEntityPos(this).subtract(position()).multiply(1, 0, 1);
        }
        boolean doorway = false;
        if (path != null && !path.isDone()) {
            int first = path.getNextNodeIndex();
            for (int i = first; i < Math.min(first+2, path.getNodeCount()); i++) {
                var pos = path.getNodePos(i);
                if (pos.closerToCenterThan(position(),2.1) && level().hasChunkAt(pos)
                    && level().getBlockState(pos).getBlock() instanceof net.minecraft.world.level.block.DoorBlock) {
                    doorway = true;
                    break;
                }
            }
        }
        boolean low = false;
        if (ahead.lengthSqr() > 0.0001) {
            Vec3 offset = ahead.normalize().scale(1.35);
            AABB probe = headroom.expandTowards(offset);
            low = !level().noCollision(this, probe)
                && level().noCollision(this, probe.move(0, -1.12, 0));
        }
        if (blocked || low || doorway) {
            clearTicks = 10;
            step = blocked ? BEND_TICKS : Math.min(BEND_TICKS, step + 1);
        } else if (clearTicks > 0) {
            clearTicks--;
        } else if (step > 0) {
            step--;
        }
        entityData.set(DUCK, step);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DUCK, 0);
        entityData.define(HOME, 0);
        entityData.define(ALERT, false);
        entityData.define(ARMED, false);
        entityData.define(IDLE, 0);
        entityData.define(MEAL, ItemStack.EMPTY);
        entityData.define(REACTION, 0);
        entityData.define(STRIKE, 0);

        entityData.define(SITTING, false);
        entityData.define(RELAXED, false);
        entityData.define(HIGH_FIVE, false);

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
        oldBend = bend();
        if (!level().isClientSide) updateClearance();
        super.tick();
        if (!level().isClientSide && isAlive()) updateAction();
        if (level().isClientSide) expression.tick(this);


        previousSitProgress = sitProgress;

        previousFiveProgress = fiveProgress;

        sitProgress = Mth.approach(
            sitProgress,
            (isSittingDown() && !alert()) || homePose() == AntoxaHomeGoal.SIT ? 1.0F : 0.0F,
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


    public AntoxaEntity(
        EntityType<? extends AntoxaEntity> type,
        Level level
    ) {
        super(type, level);

        setPersistenceRequired();
        setCanPickUpLoot(false);
        setDropChance(EquipmentSlot.MAINHAND, 2F);
        setMaxUpStep(1.0F);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 200.0D)
            .add(Attributes.ATTACK_SPEED, 4D)
            .add(Attributes.ATTACK_DAMAGE, 2.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.28D)
            .add(Attributes.FOLLOW_RANGE, 32.0D)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.15D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.OpenDoorGoal(this, true) {
            @Override public boolean canUse() {
                return !homeTravel && super.canUse() && !isOpen();
            }
            @Override public boolean canContinueToUse() {
                return super.canContinueToUse() || getBoundingBox().intersects(new AABB(doorPos).inflate(.05,1,.05));
            }
        });

        goalSelector.addGoal(
            0,
            new CompanionPoseGoal()
        );

        goalSelector.addGoal(
            1,
            new MeleeAttackGoal(this, 1.18D, true) {
                @Override
                protected void checkAndPerformAttack(LivingEntity enemy, double distance) {
                    if (getMainHandItem().isEmpty()) {
                        super.checkAndPerformAttack(enemy, distance);
                    } else if (distance <= 4 && tickCount >= nextAttack && strike() == 0 && hasLineOfSight(enemy)) {
                        windingUp = enemy;
                        drawn = getMainHandItem();
                        int interval = Mth.ceil(20D / Math.max(.1D, getAttributeValue(Attributes.ATTACK_SPEED)));
                        nextAttack = tickCount + interval;
                        strikeStart = tickCount;
                        strikeLength = Mth.clamp(interval, 2, 8);
                        entityData.set(STRIKE, 1);
                    }
                }

                @Override
                protected double getAttackReachSqr(
                    LivingEntity enemy
                ) {
                    return 4.0D;
                }
            }
        );


        goalSelector.addGoal(2, new FoodRequestGoal());

        goalSelector.addGoal(3, new FollowPlayerGoal());
        goalSelector.addGoal(4, new AntoxaHomeGoal(this));


        goalSelector.addGoal(
            5,
            new LookAtPlayerGoal(
                this, Player.class, 12.0F
            )
        );

        goalSelector.addGoal(
            6,
            new RandomLookAroundGoal(this)
        );
    }

    private boolean isValidPlayer(Player player) {
        return player != null
            && player.isAlive()
            && !player.isSpectator()
            && player.level() == level();
    }

    private boolean isThreat(Mob mob) {
        if (!(mob instanceof Enemy)) {
            return false;
        }

        if (!mob.isAlive() || mob.isRemoved()) {
            return false;
        }

        if (mob instanceof NeutralMob
            && mob.getTarget() != companion
            && mob.getTarget() != this) {
            return false;
        }

        return companion != null
            && mob.distanceToSqr(companion) <= 100.0D
            && canAttack(mob);
    }


    @Override
    protected void customServerAiStep() {

        super.customServerAiStep();
        watchThreats();
        updateIdle();

        if (isEatingFood() || (isHighFive() && danger == null)) {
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

        if (threat != null && isHighFive()) cancelHighFive();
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

        if (damaged && !level().isClientSide && source.getEntity() instanceof Player) react(FROWN, 55);

        if (damaged
            && !level().isClientSide
            && isAlive()
            && source.getEntity() instanceof Mob attacker
            && !(attacker instanceof AntoxaEntity)
            && canAttack(attacker)) {

            if (isHighFive()) {
                cancelHighFive();
            }

            if (!isEatingFood() && isRelaxed()) {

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
            return getTarget() == null && (isSittingDown() || isHighFive());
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

    @Override
    public boolean canAttack(LivingEntity target) {
        if (target instanceof Player
            || target instanceof AntoxaEntity) {
            return false;
        }

        return super.canAttack(target);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }


    private Player findFoodPlayer() {

        if (!needsFood()
            || isSittingDown()
            || isHighFive()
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
            && !isSittingDown()
            && !isHighFive()
            && needsFood()
            && !isEatingFood()
            && getTarget() == null
            && holdsFood(player)
            && hasLineOfSight(player)
            && distanceToSqr(player) <= 64.0D;
    }

    private Vec3 getMouthPosition() {

        float yaw = getYHeadRot() * Mth.DEG_TO_RAD;

        return position().add(
            -Mth.sin(yaw) * 0.40D,
            2.12D * getBbHeight() / 2.5D,
            Mth.cos(yaw) * 0.40D
        );
    }

    private Vec3 getHighFivePosition() {

        float yaw = getYHeadRot() * Mth.DEG_TO_RAD;

        return position().add(
            -Mth.sin(yaw) * 0.43D
                - Mth.cos(yaw) * 0.24D,
            2.28D * getBbHeight() / 2.5D,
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

        // Food takes priority over every hit region, including the high-five palm.
        ItemStack offered = player.getItemInHand(hand);
        if (!isFood(offered, player) && hand == InteractionHand.MAIN_HAND) {
            offered = player.getOffhandItem();
        }
        if (isFood(offered, player)) {
            if (!level().isClientSide && !isEatingFood()) {
                if (!needsFood()) {
                    player.displayClientMessage(Component.translatable("antoxa.full"), true);
                    return InteractionResult.CONSUME;
                }
                cancelHighFive();
                cancelStrike();
                homePose(AntoxaHomeGoal.NONE);
                startEating(player, offered);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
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

        entityData.set(MEAL, food);
        react(taste(food) == SICK ? FROWN : 0, EATING_DURATION);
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

        if (meal().isEmpty()) {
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
                        meal()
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

        int response = taste(meal());
        react(response, response == SICK ? 54 : 46);
        entityData.set(MEAL, ItemStack.EMPTY);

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

        tag.putInt("AntoxaDuck", entityData.get(DUCK));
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

        tag.put("AntoxaPockets", items);
        if (!meal().isEmpty()) tag.put("AntoxaMeal", meal().save(new CompoundTag()));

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
        entityData.set(DUCK, Mth.clamp(tag.getInt("AntoxaDuck"), 0, BEND_TICKS));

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
        }

        eatingTicks = Mth.clamp(
            tag.getInt("AntoxaEatingTicks"),
            0,
            EATING_DURATION
        );

        if (eatingTicks > 0) {
            if (tag.contains("AntoxaMeal")) {
                entityData.set(MEAL, ItemStack.of(tag.getCompound("AntoxaMeal")));
            } else if (isFood(getMainHandItem(), this)) {
                entityData.set(MEAL, getMainHandItem());
                setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }
        }
        setDropChance(EquipmentSlot.MAINHAND, 2F);
        setAskingForFood(false);

        setEatingFood(
            eatingTicks > 0
            && !meal().isEmpty()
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

    private class FollowPlayerGoal extends Goal {

        private int pathTimer;

        public FollowPlayerGoal() {
            setFlags(EnumSet.of(
                Goal.Flag.MOVE,
                Goal.Flag.LOOK
            ));
        }

        @Override
        public boolean canUse() {
            return isValidPlayer(companion) && mustFollow()
                && !isSittingDown()
                && !isHighFive()
                && getTarget() == null
                && distanceToSqr(companion) > 9.0D;
        }

        @Override
        public boolean canContinueToUse() {
            return isValidPlayer(companion) && mustFollow()
                && !isSittingDown()
                && !isHighFive()
                && getTarget() == null
                && distanceToSqr(companion) > 6.25D;
        }

        @Override
        public void start() {
            pathTimer = 0;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!isValidPlayer(companion)) {
                return;
            }

            getLookControl().setLookAt(
                companion, 25.0F, 30.0F
            );

            if (--pathTimer <= 0) {
                pathTimer = 8;

                double speed =
                    distanceToSqr(companion) > 64.0D
                    ? 1.30D : 1.0D;

                getNavigation().moveTo(
                    companion, speed
                );
            }
        }
    }
}
