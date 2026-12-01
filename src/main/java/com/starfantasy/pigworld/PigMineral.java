package com.starfantasy.pigworld;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Birth weights are per 1000 new pigs; rainbow owns one additional slot. */
public enum PigMineral {
    GOLD("gold",2,20,Items.RAW_GOLD,1,1),
    COPPER("copper",4,40,Items.RAW_COPPER,2,5),
    IRON("iron",5,30,Items.RAW_IRON,1,1),
    DIAMOND("diamond",6,10,Items.DIAMOND,1,1),
    NETHERITE("netherite",7,5,Items.ANCIENT_DEBRIS,1,1),
    LAPIS("lapis",8,20,Items.LAPIS_LAZULI,4,9),
    REDSTONE("redstone",9,20,Items.REDSTONE,4,5),
    COAL("coal",14,40,Items.COAL,1,1);
    public final String id;
    public final int renderKind,weight,min,max;
    public final Item item;
    PigMineral(String name,int kind,int weight,Item item,int min,int max){this.id="qunyou_"+name;this.renderKind=kind;this.weight=weight;this.item=item;this.min=min;this.max=max;}
    public EntityType<RarePig> type(){return switch(this){
        case GOLD->PigWorldEntities.GOLD.get();case COPPER->PigWorldEntities.COPPER.get();case IRON->PigWorldEntities.IRON.get();
        case DIAMOND->PigWorldEntities.DIAMOND.get();case NETHERITE->PigWorldEntities.NETHERITE.get();case LAPIS->PigWorldEntities.LAPIS.get();case REDSTONE->PigWorldEntities.REDSTONE.get();
        case COAL->PigWorldEntities.COAL.get();
    };}
    public int count(RandomSource random,int looting){
        if(this==NETHERITE)return 1;
        int base=min+(max>min?random.nextInt(max-min+1):0),level=Math.max(0,looting);
        if(level==0)return base;
        // Redstone uses uniform_bonus_count in vanilla; other ores use ore_drops.
        if(this==REDSTONE)return base+random.nextInt(level+1);
        return base*(Math.max(0,random.nextInt(level+2)-1)+1);
    }
    public BlockState ore(){return (switch(this){
        case GOLD -> Blocks.GOLD_ORE;case COPPER -> Blocks.COPPER_ORE;case IRON -> Blocks.IRON_ORE;
        case DIAMOND -> Blocks.DIAMOND_ORE;case NETHERITE -> Blocks.ANCIENT_DEBRIS;
        case LAPIS -> Blocks.LAPIS_ORE;case REDSTONE -> Blocks.REDSTONE_ORE;
        case COAL -> Blocks.COAL_ORE;
    }).defaultBlockState();}
    /** Same vanilla ore distributions as kill rewards, but the bonus is Fortune and the result is doubled. */
    public int miningCount(RandomSource random,int fortune){return 2*count(random,fortune);}
    public static PigMineral of(EntityType<?> type){for(var mineral:values())if(mineral.type()==type)return mineral;return null;}
    public static PigMineral forRender(int kind){for(var mineral:values())if(mineral.renderKind==kind)return mineral;return null;}
}
