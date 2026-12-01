package com.starfantasy.pigworld.table;

import com.starfantasy.pigworld.PigWorldContent;
import com.starfantasy.pigworld.GameTableBlock;
import com.starfantasy.pigworld.PigWorldMod;
import com.starfantasy.pigworld.pigbin.registry.PigBinRegistry;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class GameTableEntity extends BlockEntity {
    public static final DeferredRegister<BlockEntityType<?>> TYPES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, PigWorldMod.ID);
    public static final RegistryObject<BlockEntityType<GameTableEntity>> TYPE = TYPES.register("game_table",
            () -> BlockEntityType.Builder.of(GameTableEntity::new, PigWorldContent.GAME_TABLE.get()).build(null));

    private TableGame game;
    private record Score(int stars, int pending, long due) {}
    private final Map<UUID, Score> scores = new HashMap<>();

    public GameTableEntity(BlockPos pos, BlockState state) { super(TYPE.get(), pos, state); }

    public boolean rewardsEnabled() { return !getBlockState().getValue(GameTableBlock.PLAYER_PLACED); }

    @Nullable public TableGame assignedGame() { return game; }

    @Override public void onLoad() {
        super.onLoad();
        // An intact move restores the block entity but leaves its scheduled tick at the old position.
        if (level instanceof ServerLevel world && rewardsEnabled() && scores.values().stream().anyMatch(s -> s.pending > 0))
            world.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
    }

    public TableGame openGame(RandomSource random) {
        if (game == null) {
            game = TableGame.draw(random);
            setChanged();
        }
        return game;
    }

    public int best(UUID player) {
        Score score = scores.get(player);
        return score == null ? 0 : score.stars;
    }

    public static int reward(int stars) {
        return switch (stars) { case 1 -> 3; case 2 -> 5; case 3 -> 6; default -> 0; };
    }

    public void complete(ServerLevel world, UUID player, int stars) {
        int previous = best(player);
        if (stars <= previous) return;
        if (!rewardsEnabled()) {
            scores.put(player, new Score(stars, 0, 0));
            setChanged();
            return;
        }
        int coins = reward(stars) - reward(previous);
        Score old = scores.get(player);
        scores.put(player, new Score(stars, coins + (old == null ? 0 : old.pending), world.getGameTime() + 64));
        setChanged();
        world.scheduleTick(worldPosition, getBlockState().getBlock(), 64);
    }

    public void pay(ServerLevel world, UUID player) {
        Score score = scores.get(player);
        if (!rewardsEnabled() || score == null || score.pending == 0) return;
        var drop = new ItemEntity(world, worldPosition.getX() + .5, worldPosition.getY() + 1.15,
                worldPosition.getZ() + .5, new ItemStack(PigBinRegistry.MONEY.get(), score.pending));
        drop.setDeltaMovement((world.random.nextDouble() - .5) * .14, .25, (world.random.nextDouble() - .5) * .14);
        drop.setTarget(player);
        drop.setDefaultPickUpDelay();
        if (world.addFreshEntity(drop)) {
            scores.put(player, new Score(score.stars, 0, 0));
            setChanged();
        } else world.scheduleTick(worldPosition, getBlockState().getBlock(), 20);
    }

    public void payDue(ServerLevel world, boolean removing) {
        if (!rewardsEnabled()) return;
        long now = world.getGameTime();
        for (var entry : scores.entrySet()) {
            Score score = entry.getValue();
            if (score.pending == 0) continue;
            if (removing || now >= score.due) pay(world, entry.getKey());
            else world.scheduleTick(worldPosition, getBlockState().getBlock(), (int) Math.min(64, score.due - now));
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (game != null) tag.putString("Game", game.id);
        ListTag results = new ListTag();
        scores.forEach((id, score) -> {
            CompoundTag result = new CompoundTag();
            result.putUUID("Player", id);
            result.putInt("Stars", score.stars);
            if (score.pending > 0) {
                result.putInt("Coins", score.pending);
                result.putLong("Due", score.due);
            }
            results.add(result);
        });
        if (!results.isEmpty()) tag.put("Scores", results);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        game = null;
        for (TableGame type : TableGame.values()) if (type.id.equals(tag.getString("Game"))) game = type;
        scores.clear();
        for (Tag value : tag.getList("Scores", Tag.TAG_COMPOUND)) {
            CompoundTag result = (CompoundTag)value;
            if (result.hasUUID("Player")) scores.put(result.getUUID("Player"),
                    new Score(result.getInt("Stars"), result.getInt("Coins"), result.getLong("Due")));
        }
    }
}
