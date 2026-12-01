package com.starfantasy.pigworld;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;

@Mod.EventBusSubscriber(modid=PigWorldMod.ID,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class PigWorldEntities {
    public static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,PigWorldMod.ID);
    public static final RegistryObject<EntityType<CosmosPig>> COSMOS=TYPES.register("cosmos_pig",()->EntityType.Builder.of(CosmosPig::new,MobCategory.CREATURE).sized(CosmosPig.SCALE,CosmosPig.SCALE*.92F).fireImmune().clientTrackingRange(64).updateInterval(2).build("cosmos_pig"));
    public static final RegistryObject<Item> COSMOS_EGG=PigWorldContent.ITEMS.register("cosmos_pig_spawn_egg",()->new ForgeSpawnEggItem(COSMOS,0x183b86,0xffffff,new Item.Properties()));
    public static final RegistryObject<EntityType<ZombiePig>> ZOMBIE=TYPES.register("zombie_pig",()->EntityType.Builder.of(ZombiePig::new,MobCategory.CREATURE).sized(.9F,.9F).clientTrackingRange(10).build("zombie_pig"));
    public static final RegistryObject<Item> ZOMBIE_EGG=PigWorldContent.ITEMS.register("zombie_pig_spawn_egg",()->new ForgeSpawnEggItem(ZOMBIE,0x97B78B,0x626F55,new Item.Properties()));
    public static final RegistryObject<EntityType<PigVillager>> VILLAGER=TYPES.register("pig_villager",()->EntityType.Builder.of(PigVillager::new,MobCategory.CREATURE).sized(.6F,.8F).clientTrackingRange(10).build("pig_villager"));
    public static final RegistryObject<Item> VILLAGER_EGG=PigWorldContent.ITEMS.register("pig_villager_spawn_egg",()->new ForgeSpawnEggItem(VILLAGER,0xF2D3BF,0xA48165,new Item.Properties()));
    public static final RegistryObject<EntityType<RarePig>> RAINBOW=TYPES.register("qunyou_rainbow",()->EntityType.Builder.of(RarePig::new,MobCategory.CREATURE).sized(.9F,.9F).clientTrackingRange(10).build("qunyou_rainbow"));
    public static final RegistryObject<EntityType<RarePig>> GOLD=TYPES.register("qunyou_gold",()->EntityType.Builder.of(RarePig::new,MobCategory.CREATURE).sized(.9F,.9F).clientTrackingRange(10).build("qunyou_gold"));
    private static RegistryObject<EntityType<RarePig>> mineral(String name){return TYPES.register("qunyou_"+name,()->EntityType.Builder.of(RarePig::new,MobCategory.CREATURE).sized(.9F,.9F).clientTrackingRange(10).build("qunyou_"+name));}
    public static final RegistryObject<EntityType<RarePig>> APOCALYPTIUM=TYPES.register("qunyou_apocalyptium",()->EntityType.Builder.of(RarePig::new,MobCategory.CREATURE).sized(.9F,.9F).fireImmune().clientTrackingRange(10).build("qunyou_apocalyptium"));
    public static final RegistryObject<EntityType<RarePig>> COPPER=mineral("copper"),IRON=mineral("iron"),DIAMOND=mineral("diamond"),NETHERITE=mineral("netherite"),LAPIS=mineral("lapis"),REDSTONE=mineral("redstone");
    public static final RegistryObject<EntityType<RarePig>> COAL=mineral("coal");
    public static final java.util.List<RegistryObject<EntityType<RarePig>>> GROUND=java.util.List.of(RAINBOW,GOLD,COPPER,IRON,DIAMOND,NETHERITE,LAPIS,REDSTONE,APOCALYPTIUM,COAL);
    public static final RegistryObject<EntityType<FlyingPig>> FLYING=TYPES.register("qunyou_flying",()->EntityType.Builder.of(FlyingPig::new,MobCategory.AMBIENT).sized(.9F,.9F).clientTrackingRange(10).updateInterval(2).build("qunyou_flying"));
    public static final RegistryObject<Item> RAINBOW_EGG=PigWorldContent.ITEMS.register("qunyou_rainbow_spawn_egg",()->new ForgeSpawnEggItem(RAINBOW,0xF6CCF0,0xA5E6E8,new Item.Properties()));
    public static final RegistryObject<Item> GOLD_EGG=PigWorldContent.ITEMS.register("qunyou_gold_spawn_egg",()->new ForgeSpawnEggItem(GOLD,0xE3AD28,0xFFF2A2,new Item.Properties()));
    public static final RegistryObject<Item> FLYING_EGG=PigWorldContent.ITEMS.register("qunyou_flying_spawn_egg",()->new ForgeSpawnEggItem(FLYING,0xF2D3BF,0xFFFAF0,new Item.Properties()));
    private static RegistryObject<Item> egg(String name,RegistryObject<EntityType<RarePig>> type,int base,int spots){return PigWorldContent.ITEMS.register("qunyou_"+name+"_spawn_egg",()->new ForgeSpawnEggItem(type,base,spots,new Item.Properties()));}
    public static final RegistryObject<Item> APOCALYPTIUM_EGG=egg("apocalyptium",APOCALYPTIUM,0xFFF182,0xE16810);
    public static final RegistryObject<Item> COPPER_EGG=egg("copper",COPPER,0xBC784F,0x65A68D),IRON_EGG=egg("iron",IRON,0xDBDCDD,0x969CA4),DIAMOND_EGG=egg("diamond",DIAMOND,0x6FE5DC,0xD3FFFC),NETHERITE_EGG=egg("netherite",NETHERITE,0x443F43,0x8F7C73),LAPIS_EGG=egg("lapis",LAPIS,0x264DAB,0xE6C56B),REDSTONE_EGG=egg("redstone",REDSTONE,0x98242D,0xEB4B4B);
    public static final RegistryObject<Item> COAL_EGG=egg("coal",COAL,0x242527,0x5D5E60);
    public static boolean isGardenPig(EntityType<?> type){return type==EntityType.PIG||type==VILLAGER.get()||type==FLYING.get()||GROUND.stream().anyMatch(t->t.get()==type);}
    public static boolean isCustomPig(Entity entity){return entity instanceof RarePig||entity instanceof FlyingPig||entity instanceof PigVillager||entity instanceof ZombiePig||entity instanceof CosmosPig;}
    @SubscribeEvent public static void attributes(EntityAttributeCreationEvent event){
        event.put(COSMOS.get(),CosmosPig.attributes().build());
        event.put(ZOMBIE.get(),ZombiePig.attributes().build());
        event.put(VILLAGER.get(),Pig.createAttributes().add(Attributes.MAX_HEALTH,20).add(Attributes.MOVEMENT_SPEED,.28).add(Attributes.FOLLOW_RANGE,32).build());
        for(var type:GROUND)event.put(type.get(),RarePig.attributes(type.get()).build());
        event.put(FLYING.get(),Pig.createAttributes().add(Attributes.FOLLOW_RANGE,32).add(Attributes.FLYING_SPEED,.4).build());
    }
}
