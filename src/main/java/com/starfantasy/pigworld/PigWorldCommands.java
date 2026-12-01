package com.starfantasy.pigworld;

import com.mojang.brigadier.Command;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = PigWorldMod.ID)
public final class PigWorldCommands {
    private static final String RETURN = PigWorldMod.ID + ":return";
    @SubscribeEvent public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pigworld").requires(s -> s.hasPermission(2))
            .executes(ctx -> enter(ctx.getSource().getPlayerOrException()))
            .then(Commands.literal("enter").executes(ctx -> enter(ctx.getSource().getPlayerOrException())))
            .then(Commands.literal("leave").executes(ctx -> leave(ctx.getSource().getPlayerOrException()))));
    }
    public static BlockPos findLanding(ServerLevel level, int originX, int originZ) {
        for (int radius = 0; radius <= 512; radius += 8) {
            for (int dx = -radius; dx <= radius; dx += 8) {
                for (int dz = -radius; dz <= radius; dz += 8) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    int x = originX + dx, z = originZ + dz;
                    level.getChunk(x >> 4, z >> 4);
                    int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    BlockPos pos = new BlockPos(x, y, z);
                    if (!level.getFluidState(pos.below()).isEmpty()) continue;
                    if (level.getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.LOGS)) continue;
                    if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) continue;
                    if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) continue;
                    if (!level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) continue;
                    return pos;
                }
            }
        }
        return null;
    }
    private static int enter(ServerPlayer player) {
        ServerLevel target = player.server.getLevel(PigWorldMod.WORLD);
        if (target == null) {
            player.sendSystemMessage(Component.translatable("message.starfantasy_pigworld.missing",PigWorldMod.worldName()));
            return 0;
        }
        StarSpringSite.ensure(target);
        var landing = FlyingPigTravel.findLanding(target, player, player);
        if (landing == null) {
            player.sendSystemMessage(Component.translatable("message.starfantasy_pigworld.no_landing"));
            return 0;
        }
        var pos = landing.player();
        if (!player.level().dimension().equals(PigWorldMod.WORLD)) {
            CompoundTag back = new CompoundTag();
            back.putString("dimension", player.level().dimension().location().toString());
            back.putDouble("x", player.getX()); back.putDouble("y", player.getY()); back.putDouble("z", player.getZ());
            back.putFloat("yaw", player.getYRot()); back.putFloat("pitch", player.getXRot());
            player.getPersistentData().put(RETURN, back);
        }
        player.stopRiding();
        target.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.POST_TELEPORT,
                new net.minecraft.world.level.ChunkPos(BlockPos.containing(pos)), 2, player.getId());
        player.teleportTo(target, pos.x, pos.y, pos.z, 0, 0);
        player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        player.fallDistance = 0;
        player.sendSystemMessage(Component.translatable("message.starfantasy_pigworld.welcome",PigWorldMod.worldName()));
        return Command.SINGLE_SUCCESS;
    }
    private static int leave(ServerPlayer player) {
        if (!player.level().dimension().equals(PigWorldMod.WORLD)) return 0;
        CompoundTag back = player.getPersistentData().getCompound(RETURN);
        ResourceLocation id = ResourceLocation.tryParse(back.getString("dimension"));
        ServerLevel target = id == null ? null : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (target != null && !target.dimension().equals(PigWorldMod.WORLD)) {
            player.teleportTo(target, back.getDouble("x"), back.getDouble("y"), back.getDouble("z"), back.getFloat("yaw"), back.getFloat("pitch"));
        } else {
            target = player.server.overworld();
            BlockPos pos = findLanding(target, target.getSharedSpawnPos().getX(), target.getSharedSpawnPos().getZ());
            if (pos == null) return 0;
            player.teleportTo(target, pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, 0, 0);
        }
        player.fallDistance = 0;
        return Command.SINGLE_SUCCESS;
    }
}
