package com.starfantasy.pigworld;

import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraftforge.common.ForgeHooks;

/** Furnace inventory and cooking progress are saved with the citizen. */
public final class CitizenFurnace extends SimpleContainer {
    private final PigVillager pig;
    private final RecipeManager.CachedCheck<Container,SmeltingRecipe> recipes=RecipeManager.createCheck(RecipeType.SMELTING);
    private final Map<ResourceLocation,Integer> used=new LinkedHashMap<>();
    private ItemStack lastInput=ItemStack.EMPTY;
    private ResourceLocation lastRecipe;
    private int fuelLeft,fuelTotal,progress,total=200;
    private boolean processing;
    public final ContainerData data=new ContainerData(){
        public int get(int i){return switch(i){case 0->fuelLeft;case 1->fuelTotal;case 2->progress;case 3->total;default->0;};}
        public void set(int i,int n){switch(i){case 0->fuelLeft=n;case 1->fuelTotal=n;case 2->progress=n;case 3->total=n;}}
        public int getCount(){return 4;}
    };
    public CitizenFurnace(PigVillager pig){super(3);this.pig=pig;}
    public boolean processing(){return processing;}
    public boolean burning(){return fuelLeft>0;}
    @Override public boolean stillValid(Player p){return pig.serviceValid(p,VillagerProfession.FURNACE);}
    @Override public boolean canPlaceItem(int slot,ItemStack stack){return slot==0||slot==1&&(ForgeHooks.getBurnTime(stack,RecipeType.SMELTING)>0||stack.is(Items.BUCKET)&&!getItem(1).is(Items.BUCKET));}
    @Override public void setChanged(){super.setChanged();if(pig!=null&&!pig.level().isClientSide)syncDisplay();}
    private void syncDisplay(){
        if(pig.profession()!=VillagerProfession.FURNACE)return;
        ItemStack output=getItem(2),display=output.isEmpty()?ItemStack.EMPTY:output.copyWithCount(1);
        if(!ItemStack.matches(display,pig.getMainHandItem()))pig.setItemSlot(EquipmentSlot.MAINHAND,display);
    }
    private boolean fits(ItemStack result){
        if(result.isEmpty())return false;var output=getItem(2);
        int limit=Math.min(getMaxStackSize(),result.getMaxStackSize());
        return result.getCount()<=limit&&(output.isEmpty()||ItemStack.isSameItemSameTags(output,result)&&output.getCount()+result.getCount()<=limit);
    }
    public void tick(){
        if(pig.level().isClientSide)return;
        processing=false;
        if(fuelLeft>0)fuelLeft--;
        if(getItem(0).isEmpty()){progress=0;lastInput=ItemStack.EMPTY;lastRecipe=null;syncDisplay();return;}
        var recipe=recipes.getRecipeFor(this,pig.level()).orElse(null);
        var id=recipe==null?null:recipe.getId();
        if(!ItemStack.isSameItemSameTags(lastInput,getItem(0))||!Objects.equals(lastRecipe,id))progress=0;
        lastRecipe=id;lastInput=getItem(0).copy();
        total=recipe==null?200:Math.max(1,recipe.getCookingTime());
        var result=recipe==null?ItemStack.EMPTY:recipe.assemble(this,pig.level().registryAccess());
        boolean canCook=fits(result);
        if(fuelLeft==0&&canCook){
            ItemStack fuel=getItem(1);int duration=ForgeHooks.getBurnTime(fuel,RecipeType.SMELTING);
            if(duration>0){fuelLeft=fuelTotal=duration;var remainder=fuel.getCraftingRemainingItem();fuel.shrink(1);if(fuel.isEmpty())setItem(1,remainder);setChanged();}
        }
        if(fuelLeft>0&&canCook){
            processing=true;progress+=CitizenLevels.furnaceSpeed(pig.careerLevel());
            // Preserve excess work across identical recipes, including short mod recipes.
            while(progress>=total&&recipe!=null&&recipe.matches(this,pig.level())&&fits(result)){
                progress-=total;
                if(getItem(2).isEmpty())setItem(2,result.copy());else getItem(2).grow(result.getCount());
                if(getItem(0).is(Items.WET_SPONGE)&&getItem(1).is(Items.BUCKET))setItem(1,new ItemStack(Items.WATER_BUCKET));
                getItem(0).shrink(1);used.merge(recipe.getId(),1,Integer::sum);
                pig.earnCareerXp(1);
                lastInput=getItem(0).copy();setChanged();
                result=recipe.matches(this,pig.level())?recipe.assemble(this,pig.level().registryAccess()):ItemStack.EMPTY;
            }
            if(getItem(0).isEmpty()||!fits(result))progress=0;
        }else if(fuelLeft>0)progress=0;
        else progress=Mth.clamp(progress-2,0,total);
        syncDisplay();
    }
    /** Detach XP bookkeeping before events/experience entities, so repeated take/drop cannot duplicate it. */
    public void award(ServerPlayer player){
        if(!(pig.level() instanceof ServerLevel level)||used.isEmpty())return;
        var completed=new LinkedHashMap<>(used);used.clear();
        var awards=new ArrayList<Recipe<?>>();
        for(var entry:completed.entrySet())level.getRecipeManager().byKey(entry.getKey()).ifPresent(r->{
            if(r instanceof AbstractCookingRecipe cooking){
                float amount=entry.getValue()*cooking.getExperience();int xp=Mth.floor(amount);
                if(level.random.nextFloat()<amount-xp)xp++;
                if(xp>0)ExperienceOrb.award(level,player==null?pig.position():player.position(),xp);
                awards.add(r);
            }
        });
        if(player!=null){player.awardRecipes(awards);for(var r:awards)player.triggerRecipeCrafted(r,List.of(getItem(0),getItem(1)));}
    }
    public List<ItemStack> take(){
        var stock=new ArrayList<ItemStack>();for(int i=0;i<3;i++)stock.add(removeItemNoUpdate(i));
        fuelLeft=fuelTotal=progress=0;total=200;processing=false;lastInput=ItemStack.EMPTY;lastRecipe=null;
        syncDisplay();award(null);return stock;
    }
    public CompoundTag save(){
        var tag=new CompoundTag();var items=new ListTag();
        for(int i=0;i<3;i++)if(!getItem(i).isEmpty()){var item=getItem(i).save(new CompoundTag());item.putInt("Slot",i);items.add(item);}
        tag.put("Items",items);tag.putInt("FuelLeft",fuelLeft);tag.putInt("FuelTotal",fuelTotal);tag.putInt("Progress",progress);tag.putInt("Total",total);
        var counts=new CompoundTag();used.forEach((id,n)->counts.putInt(id.toString(),n));tag.put("Recipes",counts);return tag;
    }
    public void load(CompoundTag tag){
        clearContent();used.clear();
        for(var entry:tag.getList("Items",10)){var item=(CompoundTag)entry;int slot=item.getInt("Slot");if(slot>=0&&slot<3)setItem(slot,ItemStack.of(item));}
        fuelLeft=Math.max(0,tag.getInt("FuelLeft"));fuelTotal=Math.max(0,tag.getInt("FuelTotal"));total=Math.max(1,tag.getInt("Total"));progress=Mth.clamp(tag.getInt("Progress"),0,total);
        var counts=tag.getCompound("Recipes");for(var key:counts.getAllKeys()){var id=ResourceLocation.tryParse(key);if(id!=null&&counts.getInt(key)>0)used.put(id,counts.getInt(key));}
        lastInput=getItem(0).copy();lastRecipe=pig.level().getRecipeManager().getRecipeFor(RecipeType.SMELTING,this,pig.level()).map(Recipe::getId).orElse(null);
        processing=false;syncDisplay();
    }
}
