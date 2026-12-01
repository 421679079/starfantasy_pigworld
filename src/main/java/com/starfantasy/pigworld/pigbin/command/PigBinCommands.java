package com.starfantasy.pigworld.pigbin.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.starfantasy.pigworld.pigbin.shop.ShopEntry;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.world.item.ItemStack;
import com.starfantasy.pigworld.pigbin.PigBinModule;
import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import com.starfantasy.pigworld.pigbin.data.PigBinData;
import com.starfantasy.pigworld.pigbin.network.PigBinNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class PigBinCommands {
    private PigBinCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext buildContext) {
        dispatcher.register(Commands.literal("pigbin")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("reload").executes(context -> reload(context.getSource())))
                .then(shopCommands(buildContext))
                .then(Commands.literal("gacha")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(gachaRarity(buildContext, 1))
                                .then(gachaRarity(buildContext, 2))
                                .then(gachaRarity(buildContext, 3))
                                .then(gachaRarity(buildContext, 4)))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> shopCommands(CommandBuildContext buildContext) {
        return Commands.literal("shop")
                .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.literal("clear").executes(context -> {
                            ServerPlayer player = EntityArgument.getPlayer(context, "player");
                            int count = PigBinData.get(context.getSource().getServer()).clearShopExtras(player.getUUID());
                            PigBinNetwork.syncConfigTo(player);
                            context.getSource().sendSuccess(() -> Component.translatable("command.starfantasy_pigworld.pigbin.shop.cleared", player.getGameProfile().getName(), count), true);
                            return count;
                        }))
                        .then(Commands.literal("add")
                                .then(Commands.argument("tab", StringArgumentType.string())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                                PigBinConfig.shopTabs().stream().map(tab -> StringArgumentType.escapeIfRequired(tab.id())), builder))
                                        .then(Commands.argument("item", ItemArgument.item(buildContext))
                                                .then(Commands.argument("price", LongArgumentType.longArg(1L, PigBinModule.MAX_MONEY))
                                                        .executes(context -> addShopItem(context.getSource(), EntityArgument.getPlayer(context, "player"),
                                                                StringArgumentType.getString(context, "tab"), ItemArgument.getItem(context, "item"), LongArgumentType.getLong(context, "price"), 1, null))
                                                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 64))
                                                                .executes(context -> addShopItem(context.getSource(), EntityArgument.getPlayer(context, "player"),
                                                                        StringArgumentType.getString(context, "tab"), ItemArgument.getItem(context, "item"), LongArgumentType.getLong(context, "price"), IntegerArgumentType.getInteger(context, "count"), null))
                                                                .then(Commands.argument("showname", StringArgumentType.string())
                                                                        .executes(context -> addShopItem(context.getSource(), EntityArgument.getPlayer(context, "player"),
                                                                                StringArgumentType.getString(context, "tab"), ItemArgument.getItem(context, "item"), LongArgumentType.getLong(context, "price"),
                                                                                IntegerArgumentType.getInteger(context, "count"), StringArgumentType.getString(context, "showname"))))))))));
    }

    private static int addShopItem(CommandSourceStack source, ServerPlayer player, String tabId, ItemInput item, long price, int count, String showname) throws CommandSyntaxException {
        if (PigBinConfig.shopTabs().stream().noneMatch(tab -> tab.id().equals(tabId))) {
            throw new DynamicCommandExceptionType(id -> Component.translatable("command.starfantasy_pigworld.pigbin.shop.unknown_tab", id)).create(tabId);
        }
        ItemStack template = item.createItemStack(1, false);
        if (template.isEmpty()) {
            throw new DynamicCommandExceptionType(id -> Component.translatable("command.starfantasy_pigworld.pigbin.shop.invalid_item", id)).create(itemId(item));
        }
        ShopEntry entry = new ShopEntry(template, price, count, showname);
        boolean added = PigBinData.get(source.getServer()).addShopExtra(player.getUUID(), tabId, entry);
        if (added) PigBinNetwork.syncConfigTo(player);
        source.sendSuccess(() -> Component.translatable(added ? "command.starfantasy_pigworld.pigbin.shop.added" : "command.starfantasy_pigworld.pigbin.shop.exists",
                player.getGameProfile().getName(), tabId, entry.displayStack().getHoverName(), PigBinConfig.formatMoney(price), count)
                .withStyle(added ? ChatFormatting.GREEN : ChatFormatting.YELLOW), added);
        return added ? 1 : 0;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> gachaRarity(CommandBuildContext buildContext, int rarity) {
        return Commands.literal(String.valueOf(rarity))
                .then(Commands.literal("add")
                        .then(Commands.argument("item", ItemArgument.item(buildContext))
                                .executes(context -> addGachaReward(
                                        context.getSource(),
                                        EntityArgument.getPlayer(context, "player"),
                                        rarity,
                                        itemId(ItemArgument.getItem(context, "item"))))))
                .then(Commands.literal("remove")
                        .then(Commands.argument("item", ItemArgument.item(buildContext))
                                .executes(context -> removeGachaReward(
                                        context.getSource(),
                                        EntityArgument.getPlayer(context, "player"),
                                        rarity,
                                        itemId(ItemArgument.getItem(context, "item"))))))
                .then(Commands.literal("clear")
                        .executes(context -> clearGachaRewards(
                                context.getSource(),
                                EntityArgument.getPlayer(context, "player"),
                                rarity)));
    }

    private static int reload(CommandSourceStack source) {
        try {
            PigBinConfig.reloadEconomy();
            PigBinNetwork.syncConfigToAll(source.getServer());
            source.sendSuccess(() -> Component.translatable(
                    "command.starfantasy_pigworld.pigbin.reload.success",
                    PigBinConfig.unitsPerCoin(),
                    PigBinConfig.sellPriceCount(),
                    PigBinConfig.shopEntryCount()
            ).withStyle(ChatFormatting.GREEN), true);
            return PigBinConfig.sellPriceCount();
        } catch (RuntimeException error) {
            PigBinModule.LOGGER.error("[PigBin] Failed to reload economy config", error);
            source.sendFailure(Component.translatable("command.starfantasy_pigworld.pigbin.reload.failed", String.valueOf(error.getMessage())).withStyle(ChatFormatting.RED));
            return 0;
        }
    }

    private static int addGachaReward(CommandSourceStack source, ServerPlayer player, int rarity, ResourceLocation itemId) {
        boolean changed = PigBinData.get(source.getServer()).addGachaExtraReward(player.getUUID(), rarity, itemId);
        if (changed) {
            source.sendSuccess(() -> Component.translatable("command.starfantasy_pigworld.pigbin.gacha.added", itemId.toString(), player.getGameProfile().getName(), rarity).withStyle(ChatFormatting.GREEN), true);
            return 1;
        }
        source.sendSuccess(() -> Component.translatable("command.starfantasy_pigworld.pigbin.gacha.already_exists", itemId.toString(), player.getGameProfile().getName(), rarity).withStyle(ChatFormatting.YELLOW), false);
        return 0;
    }

    private static int removeGachaReward(CommandSourceStack source, ServerPlayer player, int rarity, ResourceLocation itemId) {
        boolean changed = PigBinData.get(source.getServer()).removeGachaExtraReward(player.getUUID(), rarity, itemId);
        if (changed) {
            source.sendSuccess(() -> Component.translatable("command.starfantasy_pigworld.pigbin.gacha.removed", itemId.toString(), player.getGameProfile().getName(), rarity).withStyle(ChatFormatting.GREEN), true);
            return 1;
        }
        source.sendSuccess(() -> Component.translatable("command.starfantasy_pigworld.pigbin.gacha.not_found", itemId.toString(), player.getGameProfile().getName(), rarity).withStyle(ChatFormatting.YELLOW), false);
        return 0;
    }

    private static int clearGachaRewards(CommandSourceStack source, ServerPlayer player, int rarity) {
        int removed = PigBinData.get(source.getServer()).clearGachaExtraRewards(player.getUUID(), rarity);
        if (removed > 0) {
            source.sendSuccess(() -> Component.translatable("command.starfantasy_pigworld.pigbin.gacha.cleared", player.getGameProfile().getName(), rarity, removed).withStyle(ChatFormatting.GREEN), true);
            return removed;
        }
        source.sendSuccess(() -> Component.translatable("command.starfantasy_pigworld.pigbin.gacha.clear_empty", player.getGameProfile().getName(), rarity).withStyle(ChatFormatting.YELLOW), false);
        return 0;
    }

    private static ResourceLocation itemId(ItemInput itemInput) {
        return BuiltInRegistries.ITEM.getKey(itemInput.getItem());
    }
}
