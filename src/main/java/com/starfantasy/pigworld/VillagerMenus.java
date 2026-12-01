package com.starfantasy.pigworld;

import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.enchanting.EnchantmentLevelSetEvent;
import net.minecraftforge.event.entity.player.AnvilRepairEvent;

@Mod.EventBusSubscriber(modid=PigWorldMod.ID)
public final class VillagerMenus {
    public static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(ForgeRegistries.MENU_TYPES,PigWorldMod.ID);
    public static final RegistryObject<MenuType<com.starfantasy.pigworld.table.LinkMenu>> GAME_TABLE =
            MENUS.register("game_table", () -> new MenuType<>(com.starfantasy.pigworld.table.LinkMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<com.starfantasy.pigworld.table.MemoryMenu>> MEMORY_TABLE =
            MENUS.register("memory_table", () -> new MenuType<>(com.starfantasy.pigworld.table.MemoryMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<com.starfantasy.pigworld.table.TripleMenu>> TRIPLE_TABLE =
            MENUS.register("triple_table", () -> new MenuType<>(com.starfantasy.pigworld.table.TripleMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<com.starfantasy.pigworld.table.HidePigMenu>> HIDE_PIG_TABLE =
            MENUS.register("hide_pig_table", () -> new MenuType<>(com.starfantasy.pigworld.table.HidePigMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<com.starfantasy.pigworld.table.MergePigMenu>> MERGE_PIG_TABLE =
            MENUS.register("merge_pig_table", () -> new MenuType<>(com.starfantasy.pigworld.table.MergePigMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<com.starfantasy.pigworld.table.WhackPigMenu>> WHACK_PIG_TABLE =
            MENUS.register("whack_pig_table", () -> new MenuType<>(com.starfantasy.pigworld.table.WhackPigMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<com.starfantasy.pigworld.generator.PigGeneratorMenu>> PIG_GENERATOR =
            MENUS.register("pig_generator", () -> new MenuType<>(com.starfantasy.pigworld.generator.PigGeneratorMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<Backpack>> BACKPACK=MENUS.register("citizen_backpack",()->net.minecraftforge.common.extensions.IForgeMenuType.create((id,inv,buf)->new Backpack(id,inv,null,buf.readVarInt())));
    public static final RegistryObject<MenuType<BigPigMenu>> BIG_PIG=MENUS.register("big_pig_book",()->new MenuType<>((id,inv)->new BigPigMenu(id,inv),FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<AlchemyMenu>> ALCHEMY=MENUS.register("citizen_alchemy",()->new MenuType<>((id,inv)->new AlchemyMenu(id,inv,null),FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredRegister<PoiType> POIS=DeferredRegister.create(ForgeRegistries.POI_TYPES,PigWorldMod.ID);
    public static final RegistryObject<PoiType> ANVIL=POIS.register("citizen_anvil",()->new PoiType(java.util.stream.Stream.of(Blocks.ANVIL,Blocks.CHIPPED_ANVIL,Blocks.DAMAGED_ANVIL).flatMap(b->b.getStateDefinition().getPossibleStates().stream()).collect(java.util.stream.Collectors.toSet()),1,1));
    public static final RegistryObject<PoiType> FURNACE_POI=POIS.register("citizen_furnace",()->new PoiType(java.util.Set.copyOf(Blocks.FURNACE.getStateDefinition().getPossibleStates()),1,1));
    public static final RegistryObject<PoiType> ALCHEMIST_POI=POIS.register("citizen_alchemist",()->new PoiType(java.util.Set.copyOf(Blocks.BEACON.getStateDefinition().getPossibleStates()),1,1));
    private static final ThreadLocal<Enchant> ENCHANT_CONTEXT=new ThreadLocal<>();
    public static final RegistryObject<PoiType> STRATEGIST_POI=POIS.register("citizen_strategist",()->new PoiType(java.util.Set.copyOf(Blocks.ENCHANTING_TABLE.getStateDefinition().getPossibleStates()),1,1));
    public interface CitizenMenu { PigVillager citizen(); }
    public static void open(PigVillager pig,Player player){
        if(pig.profession()==VillagerProfession.STRATEGIST||pig.profession()==VillagerProfession.ALCHEMIST)return;
        var previous=player.containerMenu;
        var provider=new SimpleMenuProvider((id,inv,p)->switch(pig.profession()){
            case LIBRARIAN -> new Enchant(id,inv,pig);
            case IRONSMITH -> new Anvil(id,inv,pig);
            case TOOLSMITH -> new Smith(id,inv,pig);
            case MASON -> new Stone(id,inv,pig);
            case CLERIC -> new AlchemyMenu(id,inv,pig);
            case FURNACE -> new Furnace(id,inv,pig);
            default -> new Backpack(id,inv,pig);
        },pig.serviceName());
        if(pig.profession().backpack()&&player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)
            net.minecraftforge.network.NetworkHooks.openScreen(serverPlayer,provider,buf->buf.writeVarInt(pig.backpack.getContainerSize()));
        else player.openMenu(provider);
        if(player instanceof net.minecraft.server.level.ServerPlayer&&player.containerMenu!=previous
                &&player.containerMenu instanceof CitizenMenu menu&&menu.citizen()==pig)
            CitizenAdvancements.opened(player,pig.profession());
        if(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer&&player.containerMenu instanceof AlchemyMenu)AlchemyNetwork.sendCatalog(serverPlayer);
    }
    /** Uses vanilla MenuType.FURNACE, FurnaceScreen and its recipe book on the client. */
    public static class Furnace extends FurnaceMenu implements CitizenMenu {
        private final PigVillager pig;
        public Furnace(int id,Inventory inv,PigVillager pig){
            super(id,inv,pig.furnace,pig.furnace.data);this.pig=pig;
            var result=new FurnaceResultSlot(inv.player,pig.furnace,2,116,35){
                @Override protected void checkTakeAchievements(ItemStack stack){
                    super.checkTakeAchievements(stack);
                    if(inv.player instanceof net.minecraft.server.level.ServerPlayer p)pig.furnace.award(p);
                }
            };
            result.index=2;slots.set(2,result);
        }
        public PigVillager citizen(){return pig;}
        @Override public boolean stillValid(Player p){return pig.serviceValid(p,VillagerProfession.FURNACE);}
    }
    public static class Enchant extends EnchantmentMenu implements CitizenMenu {
        private final PigVillager pig;
        public Enchant(int id,Inventory inv,PigVillager pig){super(id,inv,ContainerLevelAccess.create(pig.level(),pig.blockPosition()));this.pig=pig;}
        public PigVillager citizen(){return pig;}
        @Override public boolean stillValid(Player p){return pig!=null&&pig.serviceValid(p,VillagerProfession.LIBRARIAN);}
        @Override public boolean clickMenuButton(Player p,int button){
            var before=getSlot(0).getItem().copy();boolean success=super.clickMenuButton(p,button);
            if(success&&!ItemStack.matches(before,getSlot(0).getItem()))pig.earnCareerXp(1);return success;
        }
        @Override public void slotsChanged(Container c){var previous=ENCHANT_CONTEXT.get();ENCHANT_CONTEXT.set(this);try{super.slotsChanged(c);}finally{if(previous==null)ENCHANT_CONTEXT.remove();else ENCHANT_CONTEXT.set(previous);}}
    }
    @SubscribeEvent public static void fullPower(EnchantmentLevelSetEvent event){
        var menu=ENCHANT_CONTEXT.get();if(menu==null)return;
        var random=RandomSource.create(menu.getEnchantmentSeed());int cost=0;
        for(int row=0;row<=event.getEnchantRow();row++)cost=EnchantmentHelper.getEnchantmentCost(random,row,15,event.getItem());
        event.setEnchantLevel(cost);
    }
    public static class Anvil extends AnvilMenu implements CitizenMenu {
        private final PigVillager pig;
        public Anvil(int id,Inventory inv,PigVillager pig){super(id,inv,ContainerLevelAccess.create(pig.level(),pig.blockPosition()));this.pig=pig;}
        public PigVillager citizen(){return pig;}
        @Override public boolean stillValid(Player p){return pig.serviceValid(p,VillagerProfession.IRONSMITH);}
        @Override protected void onTake(Player p,ItemStack stack){boolean material=!getSlot(1).getItem().isEmpty();super.onTake(p,stack);if(material)pig.earnCareerXp(1);}
    }
    @SubscribeEvent public static void unbreakable(AnvilRepairEvent event){if(event.getEntity().containerMenu instanceof Anvil)event.setBreakChance(0);}
    public static class Smith extends SmithingMenu implements CitizenMenu {
        private final PigVillager pig;
        public Smith(int id,Inventory inv,PigVillager pig){super(id,inv,ContainerLevelAccess.create(pig.level(),pig.blockPosition()));this.pig=pig;}
        public PigVillager citizen(){return pig;}
        @Override public boolean stillValid(Player p){return pig.serviceValid(p,VillagerProfession.TOOLSMITH);}
        @Override protected void onTake(Player p,ItemStack stack){super.onTake(p,stack);pig.earnCareerXp(1);}
    }
    public static class Stone extends StonecutterMenu implements CitizenMenu {
        private final PigVillager pig;
        public Stone(int id,Inventory inv,PigVillager pig){
            super(id,inv,ContainerLevelAccess.create(pig.level(),pig.blockPosition()));this.pig=pig;
            var original=getSlot(1);
            var result=new Slot(original.container,original.getSlotIndex(),original.x,original.y){
                @Override public boolean mayPlace(ItemStack stack){return false;}
                @Override public void onTake(Player p,ItemStack stack){int input=Stone.this.container.getItem(0).getCount();original.onTake(p,stack);
                    pig.earnCareerXp(Math.max(0,input-Stone.this.container.getItem(0).getCount()));}
            };
            result.index=1;slots.set(1,result);
        }
        public PigVillager citizen(){return pig;}
        @Override public boolean stillValid(Player p){return pig.serviceValid(p,VillagerProfession.MASON);}
    }
    public static class Backpack extends AbstractContainerMenu implements CitizenMenu {
        private final PigVillager pig;
        private final VillagerProfession role;
        public final int bagSize,bagRows,bagColumns;
        private final Container bag;
        public Backpack(int id,Inventory inventory,PigVillager pig){this(id,inventory,pig,pig==null?6:pig.backpack.getContainerSize());}
        public Backpack(int id,Inventory inventory,PigVillager pig,int size){
            super(BACKPACK.get(),id);this.pig=pig;role=pig==null?VillagerProfession.NONE:pig.profession();
            if(size!=6&&size!=8&&size!=12&&size!=18&&size!=27)throw new IllegalArgumentException("Invalid citizen backpack size: "+size);
            bagSize=size;bagRows=size==27?3:2;bagColumns=size/bagRows;
            bag=pig==null?new SimpleContainer(size):pig.backpack;
            int left=8+(9-bagColumns)*9,extra=(bagRows-2)*18;
            for(int i=0;i<size;i++)addSlot(new Slot(bag,i,left+(i%bagColumns)*18,20+(i/bagColumns)*18));
            for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inventory,col+row*9+9,8+col*18,76+extra+row*18));
            for(int col=0;col<9;col++)addSlot(new Slot(inventory,col,8+col*18,134+extra));
        }
        public PigVillager citizen(){return pig;}
        @Override public boolean stillValid(Player player){return pig!=null&&role.backpack()&&pig.backpack==bag&&pig.serviceValid(player,role);}
        @Override public ItemStack quickMoveStack(Player player,int index){
            if(index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem())return ItemStack.EMPTY;ItemStack stack=slot.getItem(),copy=stack.copy();
            if(!moveItemStackTo(stack,index<bagSize?bagSize:0,index<bagSize?bagSize+36:bagSize,index<bagSize))return ItemStack.EMPTY;
            if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return copy;
        }
    }
}
