package com.starfantasy.pigworld;

import com.starfantasy.pigworld.pigbin.registry.PigBinRegistry;
import com.starfantasy.pigworld.generator.PigGeneratorBlock;
import com.starfantasy.pigworld.generator.PigGeneratorItem;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.*;

public final class PigWorldContent {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, PigWorldMod.ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, PigWorldMod.ID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, PigWorldMod.ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, PigWorldMod.ID);

    public static final RegistryObject<Block> BLUSH_TURF = block("blush_turf", () -> new GardenSoil(BlockBehaviour.Properties.copy(Blocks.DIRT).sound(SoundType.GRASS)));
    public static final RegistryObject<Block> ROSE_SOIL = block("rose_soil", () -> new GardenSoil(BlockBehaviour.Properties.copy(Blocks.DIRT)));
    public static final RegistryObject<Block> PEACH_SAND = block("peach_sand", () -> new Block(BlockBehaviour.Properties.copy(Blocks.SAND)));
    public static final RegistryObject<Block> PEARL_SAND = block("pearl_sand", () -> new Block(BlockBehaviour.Properties.copy(Blocks.SAND)));
    public static final RegistryObject<Block> CREAM_BRICKS = block("cream_bricks", () -> new Block(masonry()));
    public static final RegistryObject<Block> CREAM_BRICK_SLAB = block("cream_brick_slab", () -> new SlabBlock(masonry()));
    public static final RegistryObject<Block> CREAM_BRICK_STAIRS = block("cream_brick_stairs", () -> new StairBlock(() -> CREAM_BRICKS.get().defaultBlockState(), masonry()));
    public static final RegistryObject<Block> CREAM_TILES = block("cream_tiles", () -> new Block(masonry()));
    public static final RegistryObject<Block> POLISHED_CREAM_SLAB = block("polished_cream_slab", () -> new SlabBlock(masonry()));
    public static final RegistryObject<Block> POLISHED_CREAM_STAIRS = block("polished_cream_stairs", () -> new StairBlock(() -> CREAM_TILES.get().defaultBlockState(), masonry()));
    public static final RegistryObject<Block> POLISHED_CREAM_WALL = block("polished_cream_wall", () -> new WallBlock(masonry()));
    public static final RegistryObject<Block> CREAM_PILLAR = block("cream_pillar", () -> new RotatedPillarBlock(masonry()));
    public static final RegistryObject<Block> CREAM_BRICK_WALL = block("cream_brick_wall", () -> new WallBlock(masonry()));
    public static final RegistryObject<Block> GILDED_CREAM_BRICKS = block("gilded_cream_bricks", () -> new Block(masonry()));
    public static final RegistryObject<Block> GILDED_CREAM_STAIRS = block("gilded_cream_stairs", () -> new StairBlock(() -> GILDED_CREAM_BRICKS.get().defaultBlockState(), masonry()));
    public static final RegistryObject<Block> GILDED_CREAM_SLAB = block("gilded_cream_slab", () -> new SlabBlock(masonry()));
    public static final RegistryObject<Block> PIG_PANEL = block("pig_panel", () -> new PigPanelBlock(masonry().noOcclusion()));
    public static final RegistryObject<Block> PIG_GENERATOR = BLOCKS.register("pig_generator", PigGeneratorBlock::new);
    public static final RegistryObject<KelpBlock> GLOW_KELP = BLOCKS.register("glow_kelp",
            () -> new KelpBlock(BlockBehaviour.Properties.copy(Blocks.KELP).lightLevel(state -> 12)) {
                @Override protected Block getBodyBlock() { return GLOW_KELP_PLANT.get(); }
            });
    public static final RegistryObject<KelpPlantBlock> GLOW_KELP_PLANT = BLOCKS.register("glow_kelp_plant",
            () -> new KelpPlantBlock(BlockBehaviour.Properties.copy(Blocks.KELP_PLANT).lightLevel(state -> 12)) {
                @Override protected GrowingPlantHeadBlock getHeadBlock() { return GLOW_KELP.get(); }
            });
    public static final RegistryObject<Item> GLOW_KELP_ITEM = ITEMS.register("glow_kelp",
            () -> new BlockItem(GLOW_KELP.get(), new Item.Properties()));
    public static final RegistryObject<Block> GLOWING_GLASS = block("glowing_glass",
            () -> new GlassBlock(glowing(Blocks.GLASS)));
    public static final RegistryObject<Block> GLOWING_GLASS_PANE = block("glowing_glass_pane",
            () -> new IronBarsBlock(glowing(Blocks.GLASS_PANE)));
    static {
        for (DyeColor color : DyeColor.values()) {
            String glass = color.getName() + "_glowing_glass";
            block(glass, () -> new StainedGlassBlock(color, glowing(Blocks.WHITE_STAINED_GLASS).mapColor(color)));
            block(glass + "_pane", () -> new StainedGlassPaneBlock(color,
                    glowing(Blocks.WHITE_STAINED_GLASS_PANE).mapColor(color)));
        }
    }

    public static final RegistryObject<Item> BIG_PIG_LOVE = ITEMS.register("big_pig_love", BigPigLove::create);
    public static final RegistryObject<Item> DIVING_GOGGLES = ITEMS.register("diving_goggles", DivingGear.GOGGLES::createItem);
    public static final RegistryObject<Item> BALLAST_BOOTS = ITEMS.register("ballast_boots", BallastBoots::create);
    public static final RegistryObject<Block> SEAWATER_FILTER = block("seawater_filter", SeawaterFilterBlock::new);
    public static final RegistryObject<Item> PIG_GENERATOR_ITEM = ITEMS.register(
            "pig_generator", () -> new PigGeneratorItem(PIG_GENERATOR.get()));
    public static final RegistryObject<Block> CHERRY_LADDER = BLOCKS.register("cherry_ladder",
            () -> new LadderBlock(BlockBehaviour.Properties.copy(Blocks.LADDER).mapColor(Blocks.CHERRY_PLANKS.defaultMapColor())));
    public static final RegistryObject<Item> CHERRY_LADDER_ITEM = ITEMS.register("cherry_ladder",
            () -> new BlockItem(CHERRY_LADDER.get(), new Item.Properties()) {
                @Override public int getBurnTime(ItemStack stack, net.minecraft.world.item.crafting.RecipeType<?> recipeType) {
                    return 300;
                }
            });
    public static final RegistryObject<Block> CHERRY_BOOKSHELF = block("cherry_bookshelf", () -> new Block(BlockBehaviour.Properties.copy(Blocks.BOOKSHELF).sound(SoundType.CHERRY_WOOD).mapColor(Blocks.CHERRY_PLANKS.defaultMapColor())) {
        @Override public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction face) { return 30; }
        @Override public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction face) { return 20; }
    });
    public static final RegistryObject<Block> GAME_TABLE = block("game_table", GameTableBlock::new);
    public static final RegistryObject<Block> STAR_SPRING_PORTAL = block("star_spring_portal", StarSpringPortalBlock::new);
    public static final RegistryObject<Block> PIG_EMBLEM_BRICKS = block("pig_emblem_bricks", () -> new PigEmblemBlock(masonry()));
    public static final RegistryObject<Block> CARROT_BRICKS = block("carrot_bricks", () -> new Block(masonry().mapColor(net.minecraft.world.level.material.MapColor.COLOR_ORANGE)));
    public static final RegistryObject<Block> CARROT_SLAB = block("carrot_slab", () -> new SlabBlock(masonry().mapColor(net.minecraft.world.level.material.MapColor.COLOR_ORANGE)));
    public static final RegistryObject<Block> LEAF_BRICKS = block("leaf_bricks", () -> new Block(masonry().mapColor(net.minecraft.world.level.material.MapColor.COLOR_GREEN).sound(SoundType.MOSS)));
    public static final RegistryObject<Block> LEAF_SLAB = block("leaf_slab", () -> new SlabBlock(masonry().mapColor(net.minecraft.world.level.material.MapColor.COLOR_GREEN).sound(SoundType.MOSS)));
    public static final RegistryObject<Block> BLUSH_GRASS = block("blush_grass", () -> new GardenPlant(true));
    public static final RegistryObject<Block> TALL_BLUSH_GRASS = block("tall_blush_grass", () -> new TallGardenGrass());
    public static final RegistryObject<Block> CREAM_BLOSSOM = block("cream_blossom", () -> new GardenPlant(false));
    public static final RegistryObject<Block> ROSE_BELL = block("rose_bell", () -> new GardenPlant(false));
    public static final RegistryObject<Block> LAVENDER_STARS = block("lavender_stars", () -> new GardenPlant(false));
    public static final RegistryObject<Block> CREAM_BELLS = block("cream_bells", () -> new GardenPlant(false));
    public static final RegistryObject<Block> BLUSH_SPIKE = block("blush_spike", () -> new GardenPlant(false));
    public static final RegistryObject<Block> CREAM_FERN = block("cream_fern", () -> new GardenPlant(false));
    public static final RegistryObject<Block> PEACH_MUSHROOMS = block("peach_mushrooms", () -> new GardenPlant(false));
    public static final RegistryObject<Block> BLUSH_LILY = lily("blush_lily");
    public static final RegistryObject<Block> FLOWERING_LILY = lily("flowering_lily");
    public static final RegistryObject<Feature<?>> GARDEN_COVER = FEATURES.register("garden_cover", GardenCoverFeature::new);
    public static final RegistryObject<CreativeModeTab> GARDEN = TABS.register("garden", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.starfantasy_pigworld",PigWorldMod.worldName()))
        .icon(() -> new ItemStack(PigBinRegistry.BIG_PIG_BIN_ITEM.get()))
        .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
        .displayItems((parameters, output) -> {
            ITEMS.getEntries().forEach(item -> output.accept(item.get()));
            PigBinRegistry.ITEMS.getEntries().forEach(item -> {
                if (item != PigBinRegistry.ENTITY_ICON) output.accept(item.get());
            });
        }).build());

    static void excludeFromVanillaTabs(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().location().getNamespace().equals("minecraft")
                || event.getTab().getType() != CreativeModeTab.Type.CATEGORY) return;
        var entries = new java.util.ArrayList<ItemStack>();
        event.getEntries().forEach(entry -> {
            if (PigWorldMod.ID.equals(ForgeRegistries.ITEMS.getKey(entry.getKey().getItem()).getNamespace())) {
                entries.add(entry.getKey());
            }
        });
        entries.forEach(event.getEntries()::remove);
    }

    private static BlockBehaviour.Properties glowing(Block block) {
        return BlockBehaviour.Properties.copy(block).lightLevel(state -> 15);
    }

    private static BlockBehaviour.Properties plant() {
        return BlockBehaviour.Properties.copy(Blocks.GRASS).offsetType(BlockBehaviour.OffsetType.XZ);
    }
    private static BlockBehaviour.Properties masonry() {
        return BlockBehaviour.Properties.copy(Blocks.STONE_BRICKS).mapColor(net.minecraft.world.level.material.MapColor.SAND);
    }
    private static RegistryObject<Block> block(String name, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(name, factory);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }
    private static RegistryObject<Block> lily(String name) {
        RegistryObject<Block> block = BLOCKS.register(name, () -> new WaterlilyBlock(BlockBehaviour.Properties.copy(Blocks.LILY_PAD)));
        ITEMS.register(name, () -> new PlaceOnWaterBlockItem(block.get(), new Item.Properties()));
        return block;
    }
    private static final class GardenPlant extends BushBlock {
        private final boolean grass;
        GardenPlant(boolean grass) { super(plant()); this.grass = grass; }
        @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return (grass ? Blocks.GRASS : Blocks.BLUE_ORCHID).getShape(state, level, pos, context);
        }
    }
    private static final class TallGardenGrass extends DoublePlantBlock {
        TallGardenGrass() { super(plant()); }
        @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Blocks.GRASS.getShape(state, level, pos, context);
        }
    }
    private static final class GardenSoil extends Block {
        GardenSoil(Properties properties) { super(properties); }
        @Override public BlockState getToolModifiedState(BlockState state, UseOnContext context, ToolAction action, boolean simulate) {
            if (action == ToolActions.HOE_TILL && context.getItemInHand().canPerformAction(action)
                    && HoeItem.onlyIfAirAbove(context)) return Blocks.FARMLAND.defaultBlockState();
            return super.getToolModifiedState(state, context, action, simulate);
        }
        @Override public boolean canSustainPlant(BlockState state, BlockGetter level, BlockPos pos, Direction direction, IPlantable plant) {
            return direction == Direction.UP && plant.getPlant(level, pos.above()).getBlock() instanceof BushBlock;
        }
    }
}
