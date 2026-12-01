package com.starfantasy.pigworld;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;

/** Path-driven door handling, adapted from villagers' InteractWithDoor for Goal navigation. */
final class CitizenDoorGoal extends Goal {
    private final PigVillager pig;
    private final Set<BlockPos> doors = new HashSet<>();
    CitizenDoorGoal(PigVillager pig) { this.pig = pig; }
    // Leaving MOVE free lets navigation continue while the door opens.
    @Override public boolean canUse() { return !doors.isEmpty() || !pig.getNavigation().isDone(); }
    @Override public boolean requiresUpdateEveryTick() { return true; }
    @Override public void tick() {
        if (pig.tickCount % 5 != 0) return;
        Path path = pig.getNavigation().getPath();
        Set<BlockPos> passing = new HashSet<>();
        if (path != null && !path.isDone()) {
            int next = path.getNextNodeIndex();
            for (int i = Math.max(0, next - 1); i < Math.min(path.getNodeCount(), next + 2); i++) {
                BlockPos pos = doorAt(path.getNode(i).asBlockPos());
                if (pos == null || !pos.closerToCenterThan(pig.position(), 3)) continue;
                passing.add(pos);
                var state = pig.level().getBlockState(pos);
                if (!state.getValue(DoorBlock.OPEN))
                    ((DoorBlock)state.getBlock()).setOpen(pig, pig.level(), state, pos, true);
                doors.add(pos);
            }
        }
        var iterator = doors.iterator();
        while (iterator.hasNext()) {
            BlockPos pos = iterator.next();
            if (!pig.level().hasChunkAt(pos) || !pos.closerToCenterThan(pig.position(), 6)) {
                iterator.remove(); continue;
            }
            var state = pig.level().getBlockState(pos);
            if (!(state.getBlock() instanceof DoorBlock door) || !state.getValue(DoorBlock.OPEN)) {
                iterator.remove(); continue;
            }
            if (passing.contains(pos) || state.getValue(DoorBlock.POWERED)) continue;
            // Check physical clearance as well as other citizens' imminent path nodes.
            var doorway = new AABB(pos).expandTowards(0, 1, 0).inflate(.2, 0, .2);
            if (!pig.level().getEntities(pig, doorway, e -> e instanceof net.minecraft.world.entity.LivingEntity && e.isAlive() && !e.isSpectator()).isEmpty()
                    || pig.getBoundingBox().intersects(doorway)) continue;
            boolean following = pig.level().getEntitiesOfClass(PigVillager.class,
                    new AABB(pos).inflate(2), p -> p != pig && approaching(p, pos)).size() > 0;
            if (following) continue;
            door.setOpen(pig, pig.level(), state, pos, false);
            iterator.remove();
        }
    }
    private boolean approaching(PigVillager other, BlockPos door) {
        Path path = other.getNavigation().getPath();
        if (path == null || path.isDone()) return false;
        int next = path.getNextNodeIndex();
        for (int i = Math.max(0, next - 1); i < Math.min(path.getNodeCount(), next + 2); i++)
            if (door.equals(doorAt(path.getNode(i).asBlockPos()))) return true;
        return false;
    }
    private BlockPos doorAt(BlockPos node) {
        if (!pig.level().hasChunkAt(node)) return null;
        BlockPos pos = DoorBlock.isWoodenDoor(pig.level(), node) ? node : node.above();
        if (!DoorBlock.isWoodenDoor(pig.level(), pos)) return null;
        return pig.level().getBlockState(pos).getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
    }
}
