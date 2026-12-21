package ru.antoxa;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Server only. Bed poses deliberately never call startSleeping, which writes OCCUPIED. */
final class AntoxaHomeGoal extends Goal {
    static final int NONE=0, WALK=1, CHEST=2, CROPS=3, CRAFT=4, WARM=5, SIT=6, SLEEP=7;
    static final int RADIUS=16, OWNER_LIMIT=24, VERTICAL=5, FOLLOW_DISTANCE=12, ARRIVAL=2;
    private static final int SCAN_INTERVAL=240, TRAVEL_LIMIT=180;
    private record Place(BlockPos pos, int kind) {}
    private final AntoxaEntity mob;
    private final List<Place> places = new ArrayList<>();
    private BlockPos home, scanned;
    private ServerPlayer owner;
    private int rescan, retry, remaining, deadline, kind;
    private boolean sleepingOwner;
    private Place target;
    private Path path;
    private BlockPos destination;

    AntoxaHomeGoal(AntoxaEntity mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    static BlockPos homeOf(AntoxaEntity mob, ServerPlayer owner) {
        if (owner == null || !owner.isAlive() || owner.isRemoved() || owner.isSpectator()
            || owner.level() != mob.level() || owner.getRespawnDimension() != mob.level().dimension()) return null;
        BlockPos pos = owner.getRespawnPosition();
        if (pos == null || !mob.level().hasChunkAt(pos) || !pos.closerToCenterThan(owner.position(), OWNER_LIMIT + 0.001)
            || !pos.closerToCenterThan(mob.position(), RADIUS + 0.001)) return null;
        BlockState bed = mob.level().getBlockState(pos);
        if (!(bed.getBlock() instanceof BedBlock)) return null;
        BlockPos head = bed.getValue(BedBlock.PART) == BedPart.HEAD ? pos : pos.relative(bed.getValue(BedBlock.FACING));
        BlockPos foot = head.relative(bed.getValue(BedBlock.FACING).getOpposite());
        if (!mob.level().hasChunkAt(head) || !mob.level().hasChunkAt(foot)
            || !mob.level().getBlockState(head).is(bed.getBlock()) || !mob.level().getBlockState(foot).is(bed.getBlock())) return null;
        return head;
    }

    private int classify(BlockPos p) {
        var level = mob.level();
        if (!level.hasChunkAt(p)) return NONE;
        BlockState s = level.getBlockState(p);
        Block b = s.getBlock();
        if (b instanceof ChestBlock) return CHEST;
        if (b instanceof CropBlock) return CROPS;
        if (b instanceof CraftingTableBlock) return CRAFT;
        if ((b instanceof AbstractFurnaceBlock || b instanceof CampfireBlock)
            && s.getValue(AbstractFurnaceBlock.LIT)) return WARM;
        if (b instanceof BedBlock && s.getValue(BedBlock.PART) == BedPart.HEAD
            && !s.getValue(BedBlock.OCCUPIED) && !p.equals(home)) {
            BlockPos foot = p.relative(s.getValue(BedBlock.FACING).getOpposite());
            if (level.hasChunkAt(foot) && level.getBlockState(foot).is(b)
                && !level.getBlockState(foot).getValue(BedBlock.OCCUPIED)
                && level.getEntities(mob, new AABB(p).minmax(new AABB(foot)).expandTowards(0,1,0),
                    e -> e instanceof net.minecraft.world.entity.LivingEntity).isEmpty()) return SIT;
        }
        return NONE;
    }

    private void scan() {
        places.clear();
        scanned = home;
        rescan = mob.tickCount + SCAN_INTERVAL;
        for (BlockPos p : BlockPos.betweenClosed(home.offset(-RADIUS,-VERTICAL,-RADIUS),
                home.offset(RADIUS,VERTICAL,RADIUS))) {
            if (home.distSqr(p) > RADIUS*RADIUS) continue;
            int type = classify(p);
            if (type != NONE) places.add(new Place(p.immutable(),type));
        }
    }

    private boolean safe(BlockPos p, boolean bed) {
        var level = mob.level();
        if (!level.hasChunkAt(p) || home.distSqr(p) > RADIUS*RADIUS) return false;
        var floor = level.getBlockState(p.below());
        if (!bed && (!floor.isFaceSturdy(level,p.below(),Direction.UP) || floor.is(Blocks.MAGMA_BLOCK)
            || floor.getBlock() instanceof CampfireBlock || floor.is(Blocks.CACTUS))) return false;
        if (!level.getFluidState(p).isEmpty() || level.getBlockState(p).is(Blocks.POWDER_SNOW)
            || level.getBlockState(p).getBlock() instanceof BaseFireBlock) return false;
        Vec3 base = Vec3.atBottomCenterOf(p).add(0, bed ? 0.563 : 0, 0);
        return level.noCollision(mob, new AABB(base.x-.36, base.y, base.z-.36, base.x+.36, base.y+1.88, base.z+.36));
    }

    private boolean reach(Place place) {
        boolean bed = place.kind == SIT;
        BlockPos pos = place.pos;
        if (place.kind != WALK && classify(pos) != place.kind) return false;
        List<BlockPos> options = new ArrayList<>();
        if (bed || place.kind == WALK) options.add(pos);
        else for (Direction d : Direction.Plane.HORIZONTAL) {
            options.add(pos.relative(d));
            options.add(pos.relative(d).below());
        }
        options.sort(Comparator.comparingDouble(p -> p.distToCenterSqr(mob.position())));
        for (BlockPos p : options) {
            if (!safe(p,bed)) continue;
            Path route = mob.getNavigation().createPath(p,0);
            if (route == null || !route.canReach()) continue;
            boolean valid = true;
            for (int i=0; i<route.getNodeCount(); i++) {
                BlockPos node = route.getNodePos(i);
                if (!mob.level().hasChunkAt(node) || home.distSqr(node) > RADIUS*RADIUS
                    || route.getNode(i).type == net.minecraft.world.level.pathfinder.BlockPathTypes.WALKABLE_DOOR
                    || route.getNode(i).costMalus > 0 || mob.level().getBlockState(node).getBlock() instanceof CampfireBlock) {
                    valid = false;
                    break;
                }
            }
            if (!valid) continue;
            path = route;
            destination = p;
            target = place;
            kind = sleepingOwner ? SLEEP : place.kind;
            return true;
        }
        return false;
    }

    @Override public boolean canUse() {
        owner = mob.homeOwner();
        if (owner == null) return false;
        boolean sleep = owner.isSleeping();
        if (sleep == sleepingOwner && mob.tickCount < retry) return false;
        if (sleep != sleepingOwner) rescan = 0;
        sleepingOwner = sleep;
        retry = mob.tickCount + (sleep ? 30 : 60);
        home = homeOf(mob,owner);
        if (home == null) return false;
        if (!home.equals(scanned) || mob.tickCount >= rescan) scan();
        var choices = new ArrayList<>(places);
        if (sleep) {
            choices.removeIf(p -> p.kind != SIT);
            choices.sort(Comparator.comparingDouble(p -> p.pos.distToCenterSqr(mob.position())));
        } else {
            for (int i=0;i<8;i++) {
                BlockPos p = home.offset(mob.getRandom().nextInt(17)-8,0,mob.getRandom().nextInt(17)-8);
                if (safe(p,false)) choices.add(new Place(p,WALK));
            }
            Collections.shuffle(choices, new java.util.Random(mob.getRandom().nextLong()));
            choices.sort(Comparator.comparingInt(p -> p.kind == lastKind ? 1 : 0));
        }
        int attempts = 0;
        for (Place p : choices) {
            if (reach(p)) return true;
            if (!sleep && ++attempts >= 16) break;
        }
        return false;
    }

    private int lastKind;
    @Override public boolean canContinueToUse() {
        return target != null && owner == mob.homeOwner() && sleepingOwner == owner.isSleeping()
            && home.equals(homeOf(mob,owner)) && remaining > 0 && mob.tickCount < deadline
            && mob.level().hasChunkAt(destination)
            && (target.kind == WALK || classify(target.pos) == target.kind)
            && (mob.homePose() == NONE || destination.closerToCenterThan(mob.position(),1.4));
    }

    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override public void start() {
        mob.homeTravel = true;
        remaining = 70 + mob.getRandom().nextInt(121);
        deadline = mob.tickCount + TRAVEL_LIMIT;
        mob.getNavigation().moveTo(path,0.78);
    }

    @Override public void tick() {
        if (!canContinueToUse()) { stop(); return; }
        Vec3 center = Vec3.atBottomCenterOf(destination);
        Vec3 focus = Vec3.atCenterOf(target.pos);
        if (mob.homePose() == NONE) {
            if (mob.position().subtract(center).horizontalDistanceSqr() > 0.24 || Math.abs(mob.getY()-center.y)>1) {
                if (mob.getNavigation().isDone()) {
                    if (!destination.closerToCenterThan(mob.position(),ARRIVAL)) { stop(); return; }
                    mob.getMoveControl().setWantedPosition(center.x,center.y,center.z,0.65);
                }
                return;
            }
            mob.getNavigation().stop();
            mob.homePose(kind);
            deadline = Integer.MAX_VALUE;
            lastKind = kind;
        }
        if (kind == WALK) {
            float a = (mob.getYRot() + 55 * net.minecraft.util.Mth.sin(mob.tickCount*.045F))*net.minecraft.util.Mth.DEG_TO_RAD;
            focus = mob.getEyePosition().add(-Math.sin(a)*3,0,Math.cos(a)*3);
        } else if (kind == SLEEP || kind == SIT) {
            Direction dir = mob.level().getBlockState(target.pos).getValue(BedBlock.FACING).getOpposite();
            mob.setYRot(dir.toYRot());
            mob.setYBodyRot(mob.getYRot());
            mob.setYHeadRot(mob.getYRot());
            focus = mob.getEyePosition().relative(dir,2);
        }
        mob.getLookControl().setLookAt(focus.x,focus.y,focus.z,30,25);
        if (kind != SLEEP) remaining--;
    }

    @Override public void stop() {
        mob.homeTravel = false;
        mob.homePose(NONE);
        mob.getNavigation().stop();
        path = null;
        target = null;
        owner = null;
        retry = mob.tickCount + 25 + mob.getRandom().nextInt(60);
    }
}
