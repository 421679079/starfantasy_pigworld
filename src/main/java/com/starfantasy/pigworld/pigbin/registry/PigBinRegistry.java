package com.starfantasy.pigworld.pigbin.registry;

import com.starfantasy.pigworld.pigbin.PigBinModule;
import com.starfantasy.pigworld.pigbin.block.BigPigBinBlock;
import com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity;
import com.starfantasy.pigworld.pigbin.item.AnimalContractItem;
import com.starfantasy.pigworld.pigbin.item.BigPigBinItem;
import com.starfantasy.pigworld.pigbin.item.EntityIconItem;
import com.starfantasy.pigworld.pigbin.item.MoneyItem;
import com.starfantasy.pigworld.pigbin.item.PigBinUpgradeCardItem;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinGachaHistoryMenu;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinGachaMenu;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinGachaPoolMenu;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinGachaRatesMenu;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinMenu;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinShopMenu;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class PigBinRegistry {
    private PigBinRegistry() {
    }

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, PigBinModule.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, PigBinModule.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, PigBinModule.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENU_TYPES = DeferredRegister.create(ForgeRegistries.MENU_TYPES, PigBinModule.MOD_ID);
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, PigBinModule.MOD_ID);

    public static final RegistryObject<BigPigBinBlock> BIG_PIG_BIN = BLOCKS.register("big_pig_bin", () ->
            new BigPigBinBlock(BlockBehaviour.Properties.copy(Blocks.BARREL).strength(-1.0F, 3600000.0F).noLootTable()));

    public static final RegistryObject<BlockItem> BIG_PIG_BIN_ITEM = ITEMS.register("big_pig_bin", () ->
            new BigPigBinItem(BIG_PIG_BIN.get(), new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> MONEY = ITEMS.register("money", () ->
            new MoneyItem(new Item.Properties()));

    public static final RegistryObject<Item> ANIMAL_CONTRACT = ITEMS.register("animal_contract", () ->
            new AnimalContractItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> PIG_BIN_UPGRADE_CARD = ITEMS.register("pig_bin_upgrade_card", () ->
            new PigBinUpgradeCardItem(new Item.Properties()));

    public static final RegistryObject<Item> ENTITY_ICON = ITEMS.register("entity_icon", () ->
            new EntityIconItem(new Item.Properties()));

    public static final RegistryObject<SoundEvent> BUY = SOUND_EVENTS.register("buy", () ->
            SoundEvent.createVariableRangeEvent(new ResourceLocation(PigBinModule.MOD_ID, "buy")));

    public static final RegistryObject<SoundEvent> GACHA_TIER_1 = SOUND_EVENTS.register("gacha_tier_1", () ->
            SoundEvent.createVariableRangeEvent(new ResourceLocation(PigBinModule.MOD_ID, "gacha_tier_1")));
    public static final RegistryObject<SoundEvent> GACHA_TIER_2 = SOUND_EVENTS.register("gacha_tier_2", () ->
            SoundEvent.createVariableRangeEvent(new ResourceLocation(PigBinModule.MOD_ID, "gacha_tier_2")));
    public static final RegistryObject<SoundEvent> GACHA_TIER_3 = SOUND_EVENTS.register("gacha_tier_3", () ->
            SoundEvent.createVariableRangeEvent(new ResourceLocation(PigBinModule.MOD_ID, "gacha_tier_3")));
    public static final RegistryObject<SoundEvent> GACHA_TIER_4 = SOUND_EVENTS.register("gacha_tier_4", () ->
            SoundEvent.createVariableRangeEvent(new ResourceLocation(PigBinModule.MOD_ID, "gacha_tier_4")));

    public static final RegistryObject<BlockEntityType<BigPigBinBlockEntity>> BIG_PIG_BIN_BLOCK_ENTITY = BLOCK_ENTITY_TYPES.register("big_pig_bin", () ->
            BlockEntityType.Builder.of(BigPigBinBlockEntity::new, BIG_PIG_BIN.get()).build(null));

    public static final RegistryObject<MenuType<BigPigBinMenu>> BIG_PIG_BIN_MENU = MENU_TYPES.register("big_pig_bin", () ->
            IForgeMenuType.create(BigPigBinMenu::new));

    public static final RegistryObject<MenuType<BigPigBinShopMenu>> BIG_PIG_BIN_SHOP_MENU = MENU_TYPES.register("big_pig_bin_shop", () ->
            IForgeMenuType.create(BigPigBinShopMenu::new));

    public static final RegistryObject<MenuType<BigPigBinGachaMenu>> BIG_PIG_BIN_GACHA_MENU = MENU_TYPES.register("big_pig_bin_gacha", () ->
            IForgeMenuType.create(BigPigBinGachaMenu::new));

    public static final RegistryObject<MenuType<BigPigBinGachaHistoryMenu>> BIG_PIG_BIN_GACHA_HISTORY_MENU = MENU_TYPES.register("big_pig_bin_gacha_history", () ->
            IForgeMenuType.create(BigPigBinGachaHistoryMenu::new));

    public static final RegistryObject<MenuType<BigPigBinGachaRatesMenu>> BIG_PIG_BIN_GACHA_RATES_MENU = MENU_TYPES.register("big_pig_bin_gacha_rates", () ->
            IForgeMenuType.create(BigPigBinGachaRatesMenu::new));

    public static final RegistryObject<MenuType<BigPigBinGachaPoolMenu>> BIG_PIG_BIN_GACHA_POOL_MENU = MENU_TYPES.register("big_pig_bin_gacha_pool", () ->
            IForgeMenuType.create(BigPigBinGachaPoolMenu::new));

    public static RegistryObject<SoundEvent> gachaTierSound(int rarity) {
        return switch (Math.max(1, Math.min(4, rarity))) {
            case 2 -> GACHA_TIER_2;
            case 3 -> GACHA_TIER_3;
            case 4 -> GACHA_TIER_4;
            default -> GACHA_TIER_1;
        };
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
        BLOCK_ENTITY_TYPES.register(eventBus);
        MENU_TYPES.register(eventBus);
        SOUND_EVENTS.register(eventBus);
    }
}
