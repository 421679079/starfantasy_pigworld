package com.starfantasy.pigworld;

import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** Enum names are saved with the citizen. Accessory names select headwear groups in the model. */
public enum VillagerProfession {
    NONE("none"), NITWIT("nitwit"), FARMER("farmer"), FISHERMAN("fisherman"), SHEPHERD("shepherd"),
    LIBRARIAN("librarian"), CLERIC("cleric"),
    REPAIRER("armorer"), TOOLSMITH("toolsmith"), IRONSMITH("weaponsmith"), MASON("mason"),
    LEATHERWORKER("leatherworker"), FURNACE("butcher"), STRATEGIST("strategist"), ALCHEMIST("tycoon");
    public final String accessory;
    VillagerProfession(String accessory){this.accessory=accessory;}
    public boolean backpack(){return this==FARMER||this==SHEPHERD||this==FISHERMAN;}
    public static VillagerProfession parse(String s){try{return valueOf(s);}catch(Exception e){return NONE;}}
    public static VillagerProfession station(BlockState s){
        Block b=s.getBlock();
        if(b==Blocks.COMPOSTER)return FARMER;
        if(b==Blocks.BARREL)return FISHERMAN;
        if(b==Blocks.LOOM)return SHEPHERD;
        if(b==Blocks.LECTERN)return LIBRARIAN;
        if(b==Blocks.BREWING_STAND)return CLERIC;
        if(b==Blocks.GRINDSTONE)return REPAIRER;
        if(b==Blocks.SMITHING_TABLE)return TOOLSMITH;
        if(b instanceof AnvilBlock)return IRONSMITH;
        if(b==Blocks.STONECUTTER)return MASON;
        if(b instanceof AbstractCauldronBlock)return LEATHERWORKER;
        if(b==Blocks.FURNACE)return FURNACE;
        if(b==Blocks.ENCHANTING_TABLE)return STRATEGIST;
        if(b==Blocks.BEACON)return ALCHEMIST;
        return NONE;
    }
}
