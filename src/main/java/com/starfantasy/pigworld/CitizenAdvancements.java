package com.starfantasy.pigworld;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class CitizenAdvancements {
    private CitizenAdvancements() {}

    public static void award(Player player,String path){
        if(player instanceof ServerPlayer serverPlayer){
            var advancement=serverPlayer.server.getAdvancements().getAdvancement(PigWorldMod.id(path));
            if(advancement!=null)serverPlayer.getAdvancements().award(advancement,"completed");
        }
    }

    public static void opened(Player player,VillagerProfession profession){
        String path=switch(profession){
            case LIBRARIAN -> "use_enchanting_pig";
            case TOOLSMITH -> "use_smithing_pig";
            case MASON -> "use_stonecutting_pig";
            case IRONSMITH -> "use_anvil_pig";
            case FURNACE -> "use_furnace_pig";
            case SHEPHERD -> "use_shepherd_pig";
            case FARMER -> "use_farmer_pig";
            case FISHERMAN -> "use_fisherman_pig";
            case CLERIC -> "use_alchemy_pig";
            default -> null;
        };
        if(path!=null)award(player,path);
    }
}
