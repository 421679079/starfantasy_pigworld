package com.starfantasy.pigworld;

import java.util.*;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.tags.TagKey;
import net.minecraft.world.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkHooks;

@Mod.EventBusSubscriber(modid=PigWorldMod.ID)
public final class BigPigFeeding {
    private static final String DATA="PigworldBigPigProgress";
    private static final int PINK=0xF4B6C8;
    private static final List<TagKey<Item>> FOOD_TAGS=java.util.stream.Stream.of("forge:foods","forge:food","minecraft:foods","minecraft:food","c:foods","c:food")
        .map(s->TagKey.create(net.minecraft.core.registries.Registries.ITEM,new ResourceLocation(s))).toList();
    private record Request(ServerPlayer player,Pig pig,Item item,InteractionHand hand,boolean all) { }
    private static final Map<MinecraftServer,Map<UUID,Request>> QUEUE=new IdentityHashMap<>();
    public static boolean styled(Pig pig) { return ((BigPigAppearance)pig).pigworld$isBigPig(); }
    public static boolean eligible(Pig pig) {
        return pig.getType()==EntityType.PIG && pig.isAlive() && pig.hasCustomName()
            && BigPigConfig.NAMES.get().contains(pig.getCustomName().getString());
    }
    public static boolean reachable(Player player,Pig pig) {
        return !player.isSpectator() && player.isAlive() && eligible(pig) && !pig.isRemoved()
            && player.level()==pig.level() && player.distanceToSqr(pig)<=64 && player.hasLineOfSight(pig);
    }
    public static boolean food(ItemStack stack,Player player) {
        return !stack.isEmpty() && (stack.getFoodProperties(player)!=null || FOOD_TAGS.stream().anyMatch(stack::is));
    }
    public static List<Item> foods(Player player) {
        return BuiltInRegistries.ITEM.stream().filter(i->food(i.getDefaultInstance(),player)).toList();
    }
    public static CompoundTag progress(Player player) {
        if(!player.getPersistentData().contains(DATA))player.getPersistentData().put(DATA,new CompoundTag());
        return player.getPersistentData().getCompound(DATA);
    }
    public static Set<String> fed(Player player) {
        var result=new LinkedHashSet<String>();for(var tag:progress(player).getList("Foods",Tag.TAG_STRING))result.add(tag.getAsString());return result;
    }
    public static boolean blocked(Player player) { return !BigPigConfig.REPEAT.get() && progress(player).getBoolean("Completed"); }
    private static void saveFoods(Player player,Set<String> foods) {
        var list=new ListTag();foods.forEach(s->list.add(StringTag.valueOf(s)));progress(player).put("Foods",list);
    }
    private static MutableComponent message(String key,Object... args) { return Component.translatable("big_pig.starfantasy_pigworld."+key,args).withStyle(s->s.withColor(PINK)); }
    public static void tell(ServerPlayer player,Pig pig,String action,String chat,Object... args) {
        player.displayClientMessage(message(action,args),true);
        var text=message(chat,pig.getName());
        text.append(message("view").withStyle(s->s.withColor(0xA8E6A3).withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,"/bigpig book"))));
        player.sendSystemMessage(text);
    }
    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        if(!(event.getTarget() instanceof Pig pig)||!eligible(pig))return;
        if(event.getItemStack().is(Items.NAME_TAG))return;
        boolean edible=food(event.getItemStack(),event.getEntity());
        if(!edible && event.getHand()==InteractionHand.MAIN_HAND && food(event.getEntity().getOffhandItem(),event.getEntity()))return;
        // Chat leaves the interaction available to vanilla.
        if(edible){event.setCanceled(true);event.setCancellationResult(InteractionResult.SUCCESS);}
        if(!(event.getEntity() instanceof ServerPlayer player)||!reachable(player,pig))return;
        if(blocked(player)) { player.displayClientMessage(message("completed"),true);return; }
        if(edible)enqueue(player,pig,event.getItemStack().getItem(),event.getHand(),false);
        else if(event.getHand()==InteractionHand.MAIN_HAND)tell(player,pig,"hungry","beg");
    }
    public static void enqueue(ServerPlayer player,Pig pig,Item item,InteractionHand hand,boolean all) {
        QUEUE.computeIfAbsent(player.server,s->new LinkedHashMap<>()).putIfAbsent(player.getUUID(),new Request(player,pig,item,hand,all));
    }
    public static void enqueueNearby(ServerPlayer player,Item item,boolean all) { enqueue(player,null,item,null,all); }
    private static boolean inBookRange(Player player,Pig pig) {
        return player.isAlive()&&!player.isSpectator()&&eligible(pig)&&!pig.isRemoved()
            &&player.level()==pig.level()&&player.distanceToSqr(pig)<=25;
    }
    public static Pig nearby(Player player) {
        return player.level().getEntitiesOfClass(Pig.class,player.getBoundingBox().inflate(5),
            pig->inBookRange(player,pig)).stream()
            .min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;
        var batch=QUEUE.remove(event.getServer());if(batch==null)return;
        for(var pending:batch.values()) {
            Pig target=pending.pig==null?nearby(pending.player):pending.pig;
            if(target==null){pending.player.displayClientMessage(message("no_pig"),true);continue;}
            var request=new Request(pending.player,target,pending.item,pending.hand,pending.all);
            if(request.hand==null?!inBookRange(request.player,request.pig):!reachable(request.player,request.pig))continue;
            if(request.all) {
                var choices=new LinkedHashSet<Item>();
                boolean accepted=false;
                for(int slot:inventorySlots()) { var stack=request.player.getInventory().getItem(slot);if(food(stack,request.player))choices.add(stack.getItem()); }
                for(var item:choices) {
                    if(!eligible(request.pig)||blocked(request.player))break;
                    if(!fed(request.player).contains(BuiltInRegistries.ITEM.getKey(item).toString()))accepted=feed(request.player,request.pig,item,null,false)||accepted;
                }
                if(accepted&&eligible(request.pig)){
                    request.pig.level().broadcastEntityEvent(request.pig,(byte)18);
                    tell(request.player,request.pig,"success","success_chat",fed(request.player).size(),BigPigConfig.FOODS.get());
                }
            } else feed(request.player,request.pig,request.item,request.hand);
            request.player.inventoryMenu.broadcastChanges();
        }
    }
    public static int[] inventorySlots() { return java.util.stream.IntStream.concat(java.util.stream.IntStream.range(0,36),java.util.stream.IntStream.of(40)).toArray(); }
    /** Called at server tick END, never from an entity traversal callback. */
    public static boolean feed(ServerPlayer player,Pig pig,Item item,InteractionHand hand) {
        return feed(player,pig,item,hand,true);
    }
    private static boolean feed(ServerPlayer player,Pig pig,Item item,InteractionHand hand,boolean feedback) {
        if(hand==null?!inBookRange(player,pig):!reachable(player,pig))return false;
        if(blocked(player)){player.displayClientMessage(message("completed"),true);return false;}
        var foods=fed(player);String id=BuiltInRegistries.ITEM.getKey(item).toString();
        if(foods.contains(id)){tell(player,pig,"duplicate","duplicate_chat");return false;}
        ItemStack stack=ItemStack.EMPTY;
        if(hand!=null)stack=player.getItemInHand(hand);
        else for(int slot:inventorySlots())if(player.getInventory().getItem(slot).is(item)){stack=player.getInventory().getItem(slot);break;}
        if(!stack.is(item)||!food(stack,player))return false;
        boolean finish=foods.size()+1>=BigPigConfig.FOODS.get();
        if(finish && !convert(player,pig))return false;
        if(!player.getAbilities().instabuild) {
            var one=stack.copyWithCount(1);ItemStack remainder=one.getCraftingRemainingItem();
            if(remainder.isEmpty() && (item instanceof BowlFoodItem || item==Items.SUSPICIOUS_STEW))remainder=new ItemStack(Items.BOWL);
            // Vanilla bottled foods use a container on consumption rather than a crafting remainder.
            if(remainder.isEmpty() && item==Items.HONEY_BOTTLE)remainder=new ItemStack(Items.GLASS_BOTTLE);
            stack.shrink(1);
            if(!remainder.isEmpty()&&!player.getInventory().add(remainder))player.drop(remainder,false);
        }
        foods.add(id);
        CitizenAdvancements.award(player,"big_pig_feed");
        if(finish) {
            CitizenAdvancements.award(player,"big_pig_complete");
            progress(player).putBoolean("Completed",true);
            saveFoods(player,BigPigConfig.REPEAT.get()?Set.of():foods);
            var text=message("wings",pig.getName());player.displayClientMessage(text,true);player.sendSystemMessage(text);
        } else {
            saveFoods(player,foods);style(pig);pig.setPersistenceRequired();
            if(feedback){pig.level().broadcastEntityEvent(pig,(byte)18);tell(player,pig,"success","success_chat",foods.size(),BigPigConfig.FOODS.get());}
        }
        player.getInventory().setChanged();return true;
    }
    private static void style(Pig pig) {
        if(styled(pig))return;
        ((BigPigAppearance)pig).pigworld$setBigPig(true);
        pig.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(BigPigConfig.SPECIAL_PIG_HEALTH.get());
        pig.setHealth(BigPigConfig.SPECIAL_PIG_HEALTH.get().floatValue());
    }
    private static boolean convert(ServerPlayer owner,Pig source) {
        var level=(ServerLevel)source.level();var result=PigWorldEntities.FLYING.get().create(level);if(result==null)return false;
        var saved=new CompoundTag();source.saveWithoutId(saved);saved.remove("Passengers");result.load(saved);
        result.tame(owner);
        if(styled(source))result.setHealth(source.getHealth());else style(result);
        var passengers=List.copyOf(source.getPassengers());var vehicle=source.getVehicle();var leash=source.getLeashHolder();
        if(leash!=null)source.dropLeash(true,false);
        source.discard();
        if(!level.addFreshEntity(result)) {
            source.revive();if(!level.addFreshEntity(source))throw new IllegalStateException("Could not restore big pig");
            if(leash!=null)source.setLeashedTo(leash,true);
            if(vehicle!=null)source.startRiding(vehicle,true);
            for(var passenger:passengers)passenger.startRiding(source,true);
            return false;
        }
        if(leash!=null)result.setLeashedTo(leash,true);
        if(vehicle!=null)result.startRiding(vehicle,true);
        for(var passenger:passengers)passenger.startRiding(result,true);
        level.broadcastEntityEvent(result,(byte)18);return true;
    }
    public static void open(ServerPlayer player) {
        NetworkHooks.openScreen(player,new SimpleMenuProvider((id,inv,p)->new BigPigMenu(id,inv),message("title")));
        if(player.containerMenu instanceof BigPigMenu menu)menu.sync(player,true);
    }
    @SubscribeEvent public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("bigpig").then(Commands.literal("book").executes(ctx->{
            open(ctx.getSource().getPlayerOrException());return 1;
        })));
    }
    @SubscribeEvent public static void clone(PlayerEvent.Clone event) {
        if(event.getOriginal().getPersistentData().contains(DATA))event.getEntity().getPersistentData().put(DATA,event.getOriginal().getPersistentData().getCompound(DATA).copy());
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent event) { QUEUE.remove(event.getServer()); }
    private BigPigFeeding() { }
}
