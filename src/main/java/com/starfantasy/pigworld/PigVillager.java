package com.starfantasy.pigworld;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ai.village.poi.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

public class PigVillager extends Pig {
    private static final EntityDataAccessor<Integer> JOB=SynchedEntityData.defineId(PigVillager.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CAREER_XP=SynchedEntityData.defineId(PigVillager.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> WORK=SynchedEntityData.defineId(PigVillager.class,EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Optional<BlockPos>> FISH_TARGET=SynchedEntityData.defineId(PigVillager.class,EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private static final EntityDataAccessor<Long> FISH_START=SynchedEntityData.defineId(PigVillager.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> FISH_REEL=SynchedEntityData.defineId(PigVillager.class,EntityDataSerializers.BOOLEAN);
    public SimpleContainer backpack=new SimpleContainer(6);
    public final AlchemyWork alchemy=new AlchemyWork();
    public final ZhugeliangWork zhugeliang=new ZhugeliangWork();
    public final AlchemistWork alchemist=new AlchemistWork();
    public final CitizenFishing fishing=new CitizenFishing(this);
    public final CitizenFurnace furnace=new CitizenFurnace(this);
    private BlockPos station,home,task,pendingStation;
    private final Map<BlockPos,Long> farmFailures=new HashMap<>();
    private int nextFarmScan,farmTaskStarted,farmProgressAt;
    private Vec3 farmProgressPosition;
    private BlockPos cottageBed,cottageWorkstation;
    private final Map<BlockPos,Long> stationFailures=new HashMap<>();
    private long pendingUntil,searchAfter,wakeUntil;
    private int nextPathAttempt,nextVerticalPathAttempt;
    private BlockPos walkTarget;
    private Path walkingPath;
    private Vec3 walkProgressPosition;
    private int walkProgressAt;
    private boolean tryWalkDetour;
    private PanicGoal panic;
    private TemptGoal temptation;
    private UUID customer;
    private double repairCredit;
    private int repairXpRemainder;
    private double careerXpRemainder;
    private int leatherTicks,leatherDone;
    private int workSoundTicks;
    private ItemStack leatherInput=ItemStack.EMPTY;
    private boolean generated;
    private boolean strategistEligible,alchemistEligible;
    private Player viewer;
    public PigVillager(EntityType<? extends Pig> type,Level level){
        super(type,level);setPersistenceRequired();
        if(getNavigation() instanceof GroundPathNavigation n)n.setCanOpenDoors(true);
        setCanPickUpLoot(false);
    }
    @Override protected void defineSynchedData(){super.defineSynchedData();entityData.define(JOB,0);entityData.define(CAREER_XP,0);entityData.define(WORK,(byte)0);entityData.define(FISH_TARGET,Optional.empty());entityData.define(FISH_START,0L);entityData.define(FISH_REEL,false);}
    public int careerXp(){return entityData.get(CAREER_XP);}
    public int careerLevel(){return CitizenLevels.level(careerXp());}
    public void earnCareerXp(int amount){
        if(level().isClientSide||!isAlive()||isBaby()||profession()==VillagerProfession.NONE||profession()==VillagerProfession.NITWIT||amount<=0)return;
        double multiplier=PigWorldConfig.EXPERIENCE_MULTIPLIER.get();
        if(multiplier<=0||careerXp()>=CitizenLevels.MAX_XP)return;
        double gain=Math.min(CitizenLevels.MAX_XP-careerXp(),amount*multiplier+careerXpRemainder);
        int whole=(int)Math.floor(gain+1.0E-9);
        careerXpRemainder=Math.max(0,gain-whole);
        int before=careerLevel();entityData.set(CAREER_XP,careerXp()+whole);
        if(careerLevel()>before){resizeBackpack();((ServerLevel)level()).sendParticles(ParticleTypes.HAPPY_VILLAGER,getX(),getY()+.8,getZ(),6,.3,.2,.3,0);playSound(SoundEvents.PLAYER_LEVELUP,.4F,1.25F);}
    }
    public int backpackSize(){return profession()==VillagerProfession.FARMER||profession()==VillagerProfession.SHEPHERD?CitizenLevels.backpackSize(careerLevel()):6;}
    private void resizeBackpack(){
        int size=backpackSize();if(backpack.getContainerSize()==size)return;
        var old=backpack;backpack=new SimpleContainer(size);
        for(int i=0;i<Math.min(old.getContainerSize(),size);i++)backpack.setItem(i,old.removeItemNoUpdate(i));
    }
    public int leatherProgress(){return leatherTicks;}
    public int leatherDuration(){return CitizenLevels.leatherTicks(careerLevel());}
    public ItemStack leatherRemaining(){return leatherInput.copy();}
    public int leatherCompleted(){return leatherDone;}
    public int alchemyDuration(){return CitizenLevels.alchemyTicks(careerLevel());}
    public BlockPos fishingTarget(){return entityData.get(FISH_TARGET).orElse(null);}
    public long fishingStart(){return entityData.get(FISH_START);}
    public boolean fishingReeling(){return entityData.get(FISH_REEL);}
    void setFishingVisual(BlockPos target,boolean reel){
        if(Objects.equals(fishingTarget(),target)&&fishingReeling()==reel)return;
        entityData.set(FISH_TARGET,Optional.ofNullable(target));entityData.set(FISH_REEL,reel);entityData.set(FISH_START,level().getGameTime());
    }
    public VillagerProfession profession(){return VillagerProfession.values()[Math.floorMod(entityData.get(JOB),VillagerProfession.values().length)];}
    public BlockPos workstation(){return station;}
    public BlockPos bed(){return home;}
    public int working(){return entityData.get(WORK);}
    @Override protected Component getTypeName(){return profession()==VillagerProfession.NONE
            ?Component.translatable("entity.starfantasy_pigworld.pig_villager"):serviceName();}
    public Component serviceName(){return Component.translatable("profession.starfantasy_pigworld."+profession().name().toLowerCase(Locale.ROOT));}
    @Override public void startSleeping(BlockPos bed){
        super.startSleeping(bed);navigation.stop();setSpeed(0);setXxa(0);setZza(0);setDeltaMovement(Vec3.ZERO);
        getMoveControl().setWantedPosition(getX(),getY(),getZ(),0);
    }
    @Override public void stopSleeping(){
        boolean sleeping=isSleeping();super.stopSleeping();
        if(sleeping&&!level().isClientSide){wakeUntil=level().getGameTime()+100;navigation.stop();}
    }
    private boolean wantsSleep(){return !furnace.processing()&&level().isNight()&&home!=null&&level().getGameTime()>=wakeUntil&&!hasViewer();}
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(0,new Goal(){
            {setFlags(EnumSet.of(Flag.MOVE,Flag.JUMP));}
            public boolean canUse(){return profession()==VillagerProfession.FURNACE&&furnace.processing();}
            public boolean requiresUpdateEveryTick(){return true;}
            public void tick(){standAtWork();}
        });
        goalSelector.addGoal(1,panic=new PanicGoal(this,1.3));
        goalSelector.addGoal(2,new BreedGoal(this,1));
        goalSelector.addGoal(3,temptation=new TemptGoal(this,1,Ingredient.of(Items.GOLDEN_CARROT),false){
            @Override public boolean canUse(){return !isSleeping()&&super.canUse();}
            @Override public boolean canContinueToUse(){return !isSleeping()&&super.canContinueToUse();}
        });
        goalSelector.addGoal(4,new CitizenDoorGoal(this));
        goalSelector.addGoal(5,new FollowParentGoal(this,1));
        goalSelector.addGoal(6,new CitizenGoal());
        goalSelector.addGoal(6,new FarmerGoal());
        goalSelector.addGoal(7,new WaterAvoidingRandomStrollGoal(this,.8));
        goalSelector.addGoal(8,new LookAtPlayerGoal(this,Player.class,6));
        goalSelector.addGoal(9,new RandomLookAroundGoal(this));
    }
    @Override public boolean isFood(ItemStack s){return s.is(Items.GOLDEN_CARROT);}
    @Override public boolean isSaddleable(){return false;}
    @Override public boolean canMate(Animal other){return other instanceof PigVillager&&super.canMate(other);}
    public static boolean naturalNitwit(double roll){return roll<PigWorldConfig.NITWIT_CHANCE.get();}
    @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor level,DifficultyInstance difficulty,MobSpawnType reason,SpawnGroupData group,CompoundTag tag){
        var result=super.finalizeSpawn(level,difficulty,reason,group,tag);
        if(!generated){generated=true;if(reason==MobSpawnType.STRUCTURE&&naturalNitwit(random.nextDouble()))entityData.set(JOB,VillagerProfession.NITWIT.ordinal());}
        return result;
    }
    @Override public Pig getBreedOffspring(ServerLevel level,AgeableMob other){
        boolean requireBed=PigWorldConfig.REQUIRE_BEDS.get();
        var free=requireBed?claimBed(level):null;
        if(requireBed&&free==null)return EntityType.PIG.create(level);
        PigVillager child=PigWorldEntities.VILLAGER.get().create(level);
        if(child==null){if(free!=null)level.getPoiManager().release(free);return null;}
        child.home=free;child.generated=true;child.setAge(-24000);return child;
    }
    private boolean reachable(BlockPos p){
        if(!level().hasChunkAt(p))return false;
        var path=navigation.createPath(p,1);return path!=null&&path.canReach();
    }
    private BlockPos claimBed(ServerLevel level){
        var closest=level.getPoiManager().findClosest(h->h.is(PoiTypes.HOME),p->level.hasChunkAt(p)&&level.getBlockState(p).getBlock() instanceof BedBlock&&reachable(p)&&!level.getBlockState(p).getValue(BedBlock.OCCUPIED),blockPosition(),32,PoiManager.Occupancy.HAS_SPACE);
        return closest.flatMap(target->level.getPoiManager().take(h->h.is(PoiTypes.HOME),(h,p)->p.equals(target),blockPosition(),32)).orElse(null);
    }
    /** New structure residents reserve their authored POIs once, on the server AI tick. */
    public void initializeCottageResident(VillagerProfession job,BlockPos bed,BlockPos workstation){
        if(!canBecome(job))throw new IllegalArgumentException("Resident lacks profession qualification");
        generated=true;entityData.set(JOB,job.ordinal());resizeBackpack();setPersistenceRequired();
        cottageBed=bed.immutable();cottageWorkstation=workstation==null?null:workstation.immutable();
    }
    private void claimCottagePois(){
        if(!(level() instanceof ServerLevel server))return;
        var pois=server.getPoiManager();
        if(cottageBed!=null&&server.hasChunkAt(cottageBed)){
            var target=cottageBed;
            pois.ensureLoadedAndValid(server,target,1);
            // A newly promoted chunk can already contain the block while its queued POI update is pending.
            if (!(server.getBlockState(target).getBlock() instanceof BedBlock) || pois.getType(target).isPresent()) {
                home=pois.take(h->h.is(PoiTypes.HOME),(h,p)->p.equals(target),target,1).orElse(null);
                cottageBed=null;
            }
        }
        if(cottageWorkstation!=null&&server.hasChunkAt(cottageWorkstation)){
            var target=cottageWorkstation;
            pois.ensureLoadedAndValid(server,target,1);
            if (VillagerProfession.station(server.getBlockState(target))!=profession() || pois.getType(target).isPresent()) {
                station=pois.take(h->h.value().matchingStates().stream().anyMatch(s->VillagerProfession.station(s)==profession()),
                        (h,p)->p.equals(target),target,1).orElse(null);
                cottageWorkstation=null;
            }
        }
    }
    private void release(BlockPos p){if(p!=null&&level() instanceof ServerLevel s&&s.getPoiManager().getType(p).isPresent())s.getPoiManager().release(p);}
    public void changeProfession(VillagerProfession next){
        if(!canBecome(next)||profession()==next||profession()==VillagerProfession.NITWIT)return;
        if(!level().isClientSide){dropWork();release(station);cancelReservation(false);station=null;task=null;farmFailures.clear();nextFarmScan=0;navigation.stop();}
        entityData.set(JOB,next.ordinal());resizeBackpack();
    }
    private void validateWorkstation(){
        if(!canBecome(profession())||station!=null&&level().hasChunkAt(station)&&VillagerProfession.station(level().getBlockState(station))!=profession())changeProfession(VillagerProfession.NONE);
    }
    public void grantStrategistQualification(){strategistEligible=true;}
    public boolean strategistEligible(){return strategistEligible;}
    public void grantAlchemistQualification(){alchemistEligible=true;}
    public boolean alchemistEligible(){return alchemistEligible;}
    public boolean canBecome(VillagerProfession job){return switch(job){
        case STRATEGIST->strategistEligible||!PigWorldConfig.ZHUGELIANG_NATURAL_ONLY.get();
        case ALCHEMIST->alchemistEligible||!PigWorldConfig.ALCHEMIST_NATURAL_ONLY.get();
        default->true;
    };}
    private void maintainClaims(){
        ServerLevel s=(ServerLevel)level();
        if(home!=null&&level().hasChunkAt(home)&&!(level().getBlockState(home).getBlock() instanceof BedBlock)){
            if(isSleeping())stopSleeping();release(home);home=null;
        }
        if(home==null)home=claimBed(s);
        long now=level().getGameTime();
        stationFailures.values().removeIf(until->until<=now);
        if(pendingStation!=null&&(now>=pendingUntil||isBaby()||profession()==VillagerProfession.NITWIT
                ||!level().hasChunkAt(pendingStation)||!canBecome(VillagerProfession.station(level().getBlockState(pendingStation)))||VillagerProfession.station(level().getBlockState(pendingStation))==VillagerProfession.NONE))cancelReservation(true);
        if(!isBaby()&&station==null&&pendingStation==null&&profession()!=VillagerProfession.NITWIT&&now>=searchAfter&&!level().isNight()){
            VillagerProfession wanted=profession();
            searchAfter=now+100+random.nextInt(101);
            var candidates=s.getPoiManager().findAllClosestFirstWithType(h->h.value().matchingStates().stream().anyMatch(bs->VillagerProfession.station(bs)!=VillagerProfession.NONE&&canBecome(VillagerProfession.station(bs))),
                    p->level().hasChunkAt(p)&&!stationFailures.containsKey(p)
                            &&VillagerProfession.station(level().getBlockState(p))!=VillagerProfession.NONE
                            &&canBecome(VillagerProfession.station(level().getBlockState(p)))
                            &&(wanted==VillagerProfession.NONE||VillagerProfession.station(level().getBlockState(p))==wanted),
                    blockPosition(),24,PoiManager.Occupancy.HAS_SPACE).limit(4).map(com.mojang.datafixers.util.Pair::getSecond).toList();
            for(BlockPos candidate:candidates){
                if(!reachable(candidate)){stationFailures.put(candidate,now+600);continue;}
                var found=s.getPoiManager().take(h->true,(h,p)->p.equals(candidate),blockPosition(),24);
                if(found.isPresent()){pendingStation=found.get();pendingUntil=now+600;nextPathAttempt=0;break;}
            }
        }
        if(home!=null)restrictTo(home,24);else if(station!=null)restrictTo(station,16);else clearRestriction();
    }
    private void cancelReservation(boolean retryLater){
        if(pendingStation==null)return;
        if(retryLater){stationFailures.put(pendingStation,level().getGameTime()+1200);searchAfter=level().getGameTime()+100;}
        release(pendingStation);pendingStation=null;pendingUntil=0;
    }
    private boolean beside(BlockPos pos,double distance){
        if(pos==null||!level().hasChunkAt(pos)||distanceToSqr(Vec3.atCenterOf(pos))>=distance*distance)return false;
        var hit=level().clip(new ClipContext(getEyePosition(),Vec3.atCenterOf(pos),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this));
        return hit.getType()==net.minecraft.world.phys.HitResult.Type.MISS||hit.getBlockPos().equals(pos);
    }
    private static boolean withinBedReach(Vec3 feet,BlockPos bed){
        double dx=feet.x-bed.getX()-.5,dz=feet.z-bed.getZ()-.5;
        return dx*dx+dz*dz<4&&Math.abs(feet.y-bed.getY()-.5)<=3;
    }
    private boolean canWorkHere(){return station!=null&&level().hasChunkAt(station)
            &&VillagerProfession.station(level().getBlockState(station))==profession()&&beside(station,2.5);}
    private boolean availableForWork(){return !isSleeping()&&!wantsSleep()&&!isInLove()&&!hasViewer()&&!panic.isRunning()&&!temptation.isRunning();}
    private void standAtWork(){navigation.stop();setSpeed(0);setXxa(0);setZza(0);setDeltaMovement(0,getDeltaMovement().y,0);
        if(station!=null)getLookControl().setLookAt(station.getX()+.5,station.getY()+.5,station.getZ()+.5);}
    public boolean serviceValid(Player player,VillagerProfession role){return isAlive()&&!isBaby()&&profession()==role&&player.level()==level()&&distanceToSqr(player)<64;}
    public boolean canCommission(Player player){return serviceValid(player,VillagerProfession.CLERIC)&&alchemy.accepts(player)
            &&station!=null&&level().hasChunkAt(station)&&VillagerProfession.station(level().getBlockState(station))==VillagerProfession.CLERIC;}
    public boolean commission(Player player,String recipe,int count){
        if(level().isClientSide||!canCommission(player)||!alchemy.submit(player,AlchemyCatalog.get(recipe),count))return false;
        setItemSlot(EquipmentSlot.MAINHAND,alchemy.display());CitizenAdvancements.award(player,"alchemy_order");return true;
    }
    @Override public InteractionResult mobInteract(Player player,InteractionHand hand){
        ItemStack held=player.getItemInHand(hand);
        if(!isAlive())return InteractionResult.PASS;
        var job=profession();
        // Mouth items mirror outstanding work on the client. Consume the same hand there,
        // so an offhand golden carrot does not send a second feeding interaction on collection.
        boolean returning=!isBaby()&&switch(job){
            case ALCHEMIST -> level().isClientSide?!getMainHandItem().isEmpty():alchemist.busy();
            case STRATEGIST -> level().isClientSide?!getMainHandItem().isEmpty():zhugeliang.busy();
            case CLERIC -> level().isClientSide?!getMainHandItem().isEmpty():alchemy.busy();
            case LEATHERWORKER -> level().isClientSide?!getMainHandItem().isEmpty():hasLeatherWork();
            case REPAIRER -> !getMainHandItem().isEmpty();
            default -> false;
        };
        // Let the second hand feed, rather than swallowing its golden carrot with a menu.
        if(!returning&&hand==InteractionHand.MAIN_HAND&&!held.is(Items.GOLDEN_CARROT)&&player.getOffhandItem().is(Items.GOLDEN_CARROT))return InteractionResult.PASS;
        if(!returning&&held.is(Items.GOLDEN_CARROT)){
            if(!level().isClientSide&&isSleeping())stopSleeping();
            if(isBaby()||getAge()==0&&canFallInLove())return super.mobInteract(player,hand);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if(isBaby()){if(!level().isClientSide&&isSleeping()){stopSleeping();return InteractionResult.SUCCESS;}return InteractionResult.PASS;}
        if(level().isClientSide)return InteractionResult.SUCCESS;
        if(isSleeping())stopSleeping();
        if(job==VillagerProfession.ALCHEMIST){
            if(alchemist.busy()){
                var items=alchemist.take();setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);entityData.set(WORK,(byte)0);navigation.stop();
                for(var item:items)if(!player.getInventory().add(item))player.drop(item,false);
            }else if(held.is(AlchemistWork.STONE)){
                long day=level().getServer().overworld().getDayTime()/24000L;
                var days=ZhugeliangDays.getAlchemist(level().getServer());
                if(days.used(player.getUUID(),day))player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.alchemist.daily_limit"),true);
                else if(alchemist.submit(held,player.getUUID(),careerLevel())){
                    days.consume(player.getUUID(),day);setItemSlot(EquipmentSlot.MAINHAND,alchemist.display());
                    CitizenAdvancements.award(player,"alchemist_commission");
                }
            }
            return InteractionResult.CONSUME;
        }
        if(job==VillagerProfession.STRATEGIST){
            if(zhugeliang.busy()){
                ItemStack item=zhugeliang.take();setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);entityData.set(WORK,(byte)0);navigation.stop();
                if(!player.getInventory().add(item))player.drop(item,false);
            }else if(held.is(Items.WRITABLE_BOOK)){
                long day=level().getServer().overworld().getDayTime()/24000L;
                var days=ZhugeliangDays.get(level().getServer());
                if(days.used(player.getUUID(),day))player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.zhugeliang.daily_limit"),true);
                else if(ZhugeliangWork.roll(careerLevel(),random)==null)player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.zhugeliang.empty_pool"),true);
                else if(zhugeliang.submit(held,player.getUUID(),careerLevel())){
                    days.consume(player.getUUID(),day);setItemSlot(EquipmentSlot.MAINHAND,zhugeliang.display());
                    CitizenAdvancements.award(player,"strategist_commission");
                }
            }
            return InteractionResult.CONSUME;
        }
        if(job==VillagerProfession.CLERIC){
            if(alchemy.busy()){
                var items=alchemy.take();setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);entityData.set(WORK,(byte)0);navigation.stop();
                for(var item:items)if(!player.getInventory().add(item))player.drop(item,false);
            }else{viewer=player;navigation.stop();VillagerMenus.open(this,player);}
            return InteractionResult.CONSUME;
        }
        if(job==VillagerProfession.REPAIRER){
            if(!getMainHandItem().isEmpty()){
                ItemStack result=getMainHandItem();setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);customer=null;repairCredit=0;entityData.set(WORK,(byte)0);navigation.stop();
                if(!player.getInventory().add(result))player.drop(result,false);
            }else if(getMainHandItem().isEmpty()&&held.isDamageableItem()&&held.isDamaged()){
                setItemSlot(EquipmentSlot.MAINHAND,held.split(1));customer=player.getUUID();repairCredit=0;
                CitizenAdvancements.award(player,"repair_commission");
            }
            return InteractionResult.CONSUME;
        }
        if(job==VillagerProfession.LEATHERWORKER){
            if(hasLeatherWork()){
                var items=takeLeatherWork();entityData.set(WORK,(byte)0);navigation.stop();
                for(var item:items)if(!player.getInventory().add(item))player.drop(item,false);
            }else if(!hasLeatherWork()&&held.is(Items.ROTTEN_FLESH)){
                leatherInput=held.split(held.getCount());leatherTicks=0;leatherDone=0;customer=player.getUUID();
                setItemSlot(EquipmentSlot.MAINHAND,leatherDisplay());
                CitizenAdvancements.award(player,"leather_commission");
            }
            return InteractionResult.CONSUME;
        }
        if(job.backpack()||job==VillagerProfession.FURNACE||job==VillagerProfession.LIBRARIAN||job==VillagerProfession.IRONSMITH||job==VillagerProfession.TOOLSMITH||job==VillagerProfession.MASON){
            viewer=player;navigation.stop();VillagerMenus.open(this,player);
        }
        return InteractionResult.CONSUME;
    }
    @Override public void aiStep(){
        super.aiStep();if(level().isClientSide||!isAlive())return;
        if(cottageBed!=null||cottageWorkstation!=null){
            if(tickCount%20==1)claimCottagePois();
            if(cottageBed!=null||cottageWorkstation!=null)return;
        }
        entityData.set(WORK,(byte)0);
        if(profession()==VillagerProfession.FURNACE){
            furnace.tick();
            if(furnace.processing()){if(isSleeping())stopSleeping();standAtWork();entityData.set(WORK,(byte)4);}
            if(furnace.burning()){
                if(tickCount%10==0)((ServerLevel)level()).sendParticles(ParticleTypes.SMOKE,getX(),getY()+.8,getZ(),1,.2,.08,.2,.005);
                if(tickCount%20==0)((ServerLevel)level()).sendParticles(ParticleTypes.FLAME,getX(),getY()+.6,getZ(),1,.25,.1,.25,.003);
                if(tickCount%80==0)playSound(SoundEvents.FURNACE_FIRE_CRACKLE,.35F,.9F+random.nextFloat()*.2F);
            }
        }
        if(isNoAi()){fishing.pause();return;}
        if((tickCount+getId())%10==0)validateWorkstation();
        if((tickCount+getId())%100==0)maintainClaims();
        if(profession()!=VillagerProfession.FISHERMAN||!availableForWork()||level().isNight()||backpackFull())fishing.pause();
        if(isSleeping()&&(!level().isNight()||isInLove()||home==null))stopSleeping();
        if(profession()==VillagerProfession.LEATHERWORKER&&!leatherInput.isEmpty()&&availableForWork()&&canWorkHere()){
            entityData.set(WORK,(byte)2);standAtWork();
            if(++leatherTicks>=leatherDuration()){leatherTicks=0;leatherInput.shrink(1);leatherDone++;earnCareerXp(1);setItemSlot(EquipmentSlot.MAINHAND,leatherDisplay());}
        }
        if(profession()==VillagerProfession.REPAIRER&&!getMainHandItem().isEmpty()&&getMainHandItem().isDamaged()&&availableForWork()&&canWorkHere()){
            standAtWork();entityData.set(WORK,(byte)1);
            ItemStack item=getMainHandItem().copy();repairCredit+=CitizenLevels.repairPerSecond(careerLevel(),item.getMaxDamage())/20.0;
            int points=(int)(repairCredit+1e-8);if(points>0){repairCredit-=points;int repaired=Math.min(item.getDamageValue(),points);item.setDamageValue(item.getDamageValue()-repaired);setItemSlot(EquipmentSlot.MAINHAND,item);
                repairXpRemainder+=repaired;earnCareerXp(repairXpRemainder/10);repairXpRemainder%=10;}
        }
        if(profession()==VillagerProfession.CLERIC&&alchemy.pending()>0&&availableForWork()&&canWorkHere()){
            standAtWork();entityData.set(WORK,(byte)3);
            if(alchemy.tick(alchemyDuration())){earnCareerXp(10);setItemSlot(EquipmentSlot.MAINHAND,alchemy.display());playSound(SoundEvents.BREWING_STAND_BREW,.6F,1F);}
        }
        if(profession()==VillagerProfession.ALCHEMIST&&alchemist.pending()&&availableForWork()&&canWorkHere()){
            standAtWork();entityData.set(WORK,(byte)6);
            if(alchemist.tick(random)){earnCareerXp(50);setItemSlot(EquipmentSlot.MAINHAND,alchemist.display());}
            if(tickCount%5==0)((ServerLevel)level()).sendParticles(ParticleTypes.HAPPY_VILLAGER,getX(),getY()+.65,getZ(),3,.3,.25,.3,0);
        }
        if(profession()==VillagerProfession.STRATEGIST&&zhugeliang.pending()&&availableForWork()&&canWorkHere()){
            standAtWork();entityData.set(WORK,(byte)5);
            if(zhugeliang.progress()<ZhugeliangWork.DURATION||tickCount%20==0){
                if(zhugeliang.tick(random)){earnCareerXp(50);setItemSlot(EquipmentSlot.MAINHAND,zhugeliang.display());}
            }
            if(tickCount%5==0)((ServerLevel)level()).sendParticles(ParticleTypes.HAPPY_VILLAGER,getX(),getY()+.65,getZ(),3,.3,.25,.3,0);
        }
        if(working()>0&&working()<4&&tickCount%5==0)((ServerLevel)level()).sendParticles(working()==1?ParticleTypes.FLAME:working()==2?ParticleTypes.SMOKE:ParticleTypes.EFFECT,getX(),getY()+.6,getZ(),2,.3,.2,.3,.01);
        if(working()==1||working()==2){if(++workSoundTicks>=40){workSoundTicks=0;
            playSound(working()==1?SoundEvents.GRINDSTONE_USE:SoundEvents.FIRE_AMBIENT,.5F,1F);}}
        else workSoundTicks=0;
    }
    private boolean hasViewer(){return viewer!=null&&viewer.isAlive()&&viewer.containerMenu instanceof VillagerMenus.CitizenMenu c&&c.citizen()==this;}
    private class CitizenGoal extends Goal {
        CitizenGoal(){setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean requiresUpdateEveryTick(){return true;}
        public boolean canUse(){return !isInLove()&&(hasViewer()||isSleeping()||wantsSleep()||pendingStation!=null||profession()!=VillagerProfession.FURNACE&&!getMainHandItem().isEmpty()||!leatherInput.isEmpty()||!isBaby()&&profession().backpack()&&profession()!=VillagerProfession.FARMER&&station!=null);}
        public void stop(){navigation.stop();resetWalk();}
        public void tick(){
            if(hasViewer()||isSleeping()){navigation.stop();return;}
            if(wantsSleep()){
                if(!level().hasChunkAt(home)||!(level().getBlockState(home).getBlock() instanceof BedBlock))return;
                if(withinBedReach(position(),home)&&!level().getBlockState(home).getValue(BedBlock.OCCUPIED)){navigation.stop();startSleeping(home);}
                else if(tickCount%20==0)walk(home,1);return;
            }
            if(pendingStation!=null){
                var role=level().hasChunkAt(pendingStation)?VillagerProfession.station(level().getBlockState(pendingStation)):VillagerProfession.NONE;
                if(isBaby()||level().getGameTime()>=pendingUntil||role==VillagerProfession.NONE||!canBecome(role)||(profession()!=VillagerProfession.NONE&&profession()!=role)){cancelReservation(true);navigation.stop();return;}
                if(beside(pendingStation,2)){
                    station=pendingStation;pendingStation=null;entityData.set(JOB,role.ordinal());resizeBackpack();pendingUntil=0;standAtWork();
                    ((ServerLevel)level()).sendParticles(ParticleTypes.HAPPY_VILLAGER,getX(),getY()+.8,getZ(),5,.3,.2,.3,0);
                }else walk(pendingStation,1);
                return;
            }
            if(profession()==VillagerProfession.REPAIRER&&!getMainHandItem().isEmpty()){
                workOrDeliver(getMainHandItem().isDamaged(),customer);
                return;
            }
            if(profession()==VillagerProfession.LEATHERWORKER&&hasLeatherWork()){
                workOrDeliver(!leatherInput.isEmpty(),customer);return;
            }
            if(profession()==VillagerProfession.CLERIC&&alchemy.busy()){
                workOrDeliver(alchemy.pending()>0,alchemy.customer());
                return;
            }
            if(profession()==VillagerProfession.ALCHEMIST&&alchemist.busy()){
                workOrDeliver(alchemist.pending(),alchemist.customer());return;
            }
            if(profession()==VillagerProfession.STRATEGIST&&zhugeliang.busy()){
                workOrDeliver(zhugeliang.pending(),zhugeliang.customer());return;
            }
            if(profession()==VillagerProfession.FISHERMAN){
                if(availableForWork()&&!level().isNight())fishing.tick();
                else{fishing.pause();navigation.stop();}
                return;
            }
            if(tickCount%20!=0||station==null||!level().hasChunkAt(station)||backpackFull())return;
            if(profession()==VillagerProfession.SHEPHERD)shear();
        }
    }
    private class FarmerGoal extends Goal {
        FarmerGoal(){setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean requiresUpdateEveryTick(){return true;}
        private boolean available(){return profession()==VillagerProfession.FARMER&&!isBaby()&&station!=null
                &&level().hasChunkAt(station)&&pendingStation==null&&availableForWork()&&!level().isNight()&&!backpackFull();}
        @Override public boolean canUse(){
            if(!available()||tickCount<nextFarmScan)return false;
            nextFarmScan=tickCount+100;
            if(!canFarmUnderGriefingRule())return false;
            long now=level().getGameTime();farmFailures.values().removeIf(until->until<=now);
            var candidates=new ArrayList<BlockPos>();
            for(var p:BlockPos.betweenClosed(station.offset(-8,-2,-8),station.offset(8,2,8)))
                if(!farmFailures.containsKey(p)&&cropNeedsWork(p))candidates.add(p.immutable());
            candidates.sort(Comparator.comparingDouble(p->distanceToSqr(Vec3.atCenterOf(p))));
            if(composterNeedsWork()&&!farmFailures.containsKey(station))candidates.add(station);
            // Bounded searches, with failed targets cooled down so later candidates get a turn.
            for(int i=0;i<Math.min(8,candidates.size());i++){
                var target=candidates.get(i);
                if(usefulWalkPath(navigation.createPath(target,1),target)){
                    task=target;farmTaskStarted=farmProgressAt=tickCount;farmProgressPosition=position();return true;
                }
                farmFailures.put(target,now+200);
            }
            return false;
        }
        @Override public boolean canContinueToUse(){return available()&&task!=null
                &&(task.equals(station)?composterNeedsWork():cropNeedsWork(task));}
        @Override public void stop(){task=null;navigation.stop();resetWalk();}
        @Override public void tick(){
            if(tickCount%20!=0)return;
            if(!canFarmUnderGriefingRule()){finishFarmTask(false);return;}
            if(position().distanceToSqr(farmProgressPosition)>=1){farmProgressPosition=position();farmProgressAt=tickCount;}
            if(tickCount-farmProgressAt>=200||tickCount-farmTaskStarted>=600){finishFarmTask(true);return;}
            farm();
        }
    }
    private boolean cropNeedsWork(BlockPos p){
        if(!level().hasChunkAt(p))return false;
        var s=level().getBlockState(p);
        return s.getBlock() instanceof CropBlock c&&c.isMaxAge(s)&&seed(s)!=Items.AIR
                ||s.isAir()&&level().getBlockState(p.below()).is(Blocks.FARMLAND)&&hasSeed();
    }
    private boolean composterNeedsWork(){
        if(station==null||!level().hasChunkAt(station))return false;
        var s=level().getBlockState(station);if(!s.is(Blocks.COMPOSTER))return false;
        int fill=s.getValue(ComposterBlock.LEVEL);
        return fill==8&&canStore(List.of(new ItemStack(Items.BONE_MEAL)))
                ||fill<7&&(backpack.countItem(Items.WHEAT_SEEDS)>16||backpack.countItem(Items.BEETROOT_SEEDS)>16);
    }
    private void finishFarmTask(boolean failed){
        if(failed&&task!=null)farmFailures.put(task,level().getGameTime()+200);
        task=null;nextFarmScan=tickCount+(failed?40:20);navigation.stop();resetWalk();
    }
    private void workOrDeliver(boolean pending,UUID recipient){
        if(pending)approachWorkstation();
        else followCustomer(recipient);
    }
    boolean approachWorkstation(){
        if(canWorkHere()){standAtWork();return true;}
        if(station!=null)walk(station,1);return false;
    }
    private void followCustomer(UUID id){
        Player p=id==null?null:level().getPlayerByUUID(id);
        if(p!=null&&p.isAlive()&&distanceToSqr(p)<256){if(distanceToSqr(p)>4&&tickCount%20==0)navigation.moveTo(p,1);else if(distanceToSqr(p)<=4)navigation.stop();}
        else if(tickCount%100==0){var pos=net.minecraft.world.entity.ai.util.DefaultRandomPos.getPos(this,6,3);if(pos!=null)navigation.moveTo(pos.x,pos.y,pos.z,.8);}
    }
    private void walk(BlockPos p,double speed){
        if(!p.equals(walkTarget)){
            navigation.stop();resetWalk();walkTarget=p.immutable();
        }
        var path=navigation.getPath();
        if(path!=null&&path==walkingPath&&!navigation.isDone()){
            if(position().distanceToSqr(walkProgressPosition)>=1){walkProgressPosition=position();walkProgressAt=tickCount;}
            if(tickCount-walkProgressAt<60)return;
            navigation.stop();walkingPath=null;tryWalkDetour=true;nextPathAttempt=tickCount+20;
            return;
        }
        if(tickCount<nextPathAttempt)return;
        nextPathAttempt=tickCount+40;
        boolean triedDetour=tryWalkDetour;
        Path next=triedDetour?walkDetour(p):null;
        if(next==null){
            // A partial path can bring the next search closer to the workstation.
            next=navigation.createPath(p,1);
            if(next==null||!next.canReach()){
                var upstairs=verticalWalkPath(p);if(upstairs!=null)next=upstairs;
            }
            if(!usefulWalkPath(next,p))next=null;
        }
        if(next==null&&!triedDetour)next=walkDetour(p);
        if(next!=null&&navigation.moveTo(next,speed)){
            walkingPath=navigation.getPath();walkProgressPosition=position();walkProgressAt=tickCount;tryWalkDetour=false;
        }else{
            navigation.stop();walkingPath=null;tryWalkDetour=true;nextPathAttempt=tickCount+100;
        }
    }
    private boolean usefulWalkPath(Path path,BlockPos target){
        if(path==null||path.getEndNode()==null)return false;
        if(path.canReach())return true;
        Vec3 end=Vec3.atBottomCenterOf(path.getEndNode().asBlockPos()),goal=Vec3.atBottomCenterOf(target);
        return position().distanceToSqr(end)>1&&end.distanceTo(goal)+1<position().distanceTo(goal);
    }
    private Path verticalWalkPath(BlockPos target){
        if(Math.abs(target.getY()-getY())<2||distanceToSqr(Vec3.atCenterOf(target))>24*24||tickCount<nextVerticalPathAttempt)return null;
        nextVerticalPathAttempt=tickCount+100;
        // Reaching a nearby floor can require a longer route to the stairs.
        var path=navigation.createPath(target,1,64);
        if(path==null||path.getEndNode()==null)return null;
        return path.canReach()||target.equals(home)&&withinBedReach(Vec3.atBottomCenterOf(path.getEndNode().asBlockPos()),target)?path:null;
    }
    private Path walkDetour(BlockPos target){
        // A farmer may need to walk away from the target to reach a gate.
        int attempts=profession()==VillagerProfession.FARMER?8:4;
        for(int attempt=0;attempt<attempts;attempt++){
            Vec3 point=attempt<4?DefaultRandomPos.getPosTowards(this,12,4,Vec3.atBottomCenterOf(target),Math.PI/2)
                    :DefaultRandomPos.getPos(this,10,4);
            if(point==null||position().distanceToSqr(point)<4||!level().hasChunkAt(BlockPos.containing(point)))continue;
            Path path=navigation.createPath(BlockPos.containing(point),0);
            if(path!=null&&path.canReach()&&path.getEndNode()!=null
                    &&position().distanceToSqr(Vec3.atBottomCenterOf(path.getEndNode().asBlockPos()))>1)return path;
        }
        return null;
    }
    private void resetWalk(){
        walkTarget=null;walkingPath=null;walkProgressPosition=null;tryWalkDetour=false;nextPathAttempt=nextVerticalPathAttempt=0;
    }
    boolean backpackFull(){for(int i=0;i<backpack.getContainerSize();i++){var stack=backpack.getItem(i);if(stack.isEmpty()||stack.getCount()<stack.getMaxStackSize())return false;}return true;}
    public boolean canStore(List<ItemStack> items){SimpleContainer test=new SimpleContainer(backpack.getContainerSize());for(int i=0;i<backpack.getContainerSize();i++)test.setItem(i,backpack.getItem(i).copy());for(var stack:items)if(!test.addItem(stack.copy()).isEmpty())return false;return true;}
    private void shear(){
        if(!net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(level(),this))return;
        var sheep=level().getEntitiesOfClass(Sheep.class,new net.minecraft.world.phys.AABB(station).inflate(8,4,8),s->s.isAlive()&&!s.isBaby()&&!s.isSheared());
        sheep.sort(Comparator.comparingDouble(this::distanceToSqr));
        for(var s:sheep){
            var wool=new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("minecraft",s.getColor().getName()+"_wool")),3);if(!canStore(List.of(wool)))continue;
            if(distanceToSqr(s)>4){navigation.moveTo(s,1);return;}
            for(var drop:s.onSheared(null,new ItemStack(Items.SHEARS),level(),s.blockPosition(),0))backpack.addItem(drop);
            if(s.isSheared())earnCareerXp(1);
            return;
        }
    }
    private static Item seed(BlockState state){
        if(state.is(Blocks.WHEAT))return Items.WHEAT_SEEDS;if(state.is(Blocks.BEETROOTS))return Items.BEETROOT_SEEDS;
        if(state.is(Blocks.CARROTS))return Items.CARROT;if(state.is(Blocks.POTATOES))return Items.POTATO;return Items.AIR;
    }
    private BlockState plantFor(Item item){if(item==Items.WHEAT_SEEDS)return Blocks.WHEAT.defaultBlockState();if(item==Items.BEETROOT_SEEDS)return Blocks.BEETROOTS.defaultBlockState();if(item==Items.CARROT)return Blocks.CARROTS.defaultBlockState();if(item==Items.POTATO)return Blocks.POTATOES.defaultBlockState();return null;}
    private void farm(){
        if(task==null)return;
        if(!task.equals(station)){
            if(distanceToSqr(Vec3.atCenterOf(task))>4){walk(task,1);return;}
            BlockState state=level().getBlockState(task);
            if(state.getBlock() instanceof CropBlock crop&&crop.isMaxAge(state)){
                var drops=new ArrayList<>(Block.getDrops(state,(ServerLevel)level(),task,level().getBlockEntity(task),this,ItemStack.EMPTY));
                Item seed=seed(state);boolean reserved=false;
                for(var stack:drops)if(stack.is(seed)&&!stack.isEmpty()){stack.shrink(1);reserved=true;break;}
                SimpleContainer next=new SimpleContainer(backpack.getContainerSize());for(int i=0;i<backpack.getContainerSize();i++)next.setItem(i,backpack.getItem(i).copy());
                if(!reserved)for(int i=0;i<backpack.getContainerSize();i++)if(next.getItem(i).is(seed)&&!next.getItem(i).isEmpty()){next.removeItem(i,1);reserved=true;break;}
                boolean fits=reserved;for(var stack:drops)if(!next.addItem(stack.copy()).isEmpty())fits=false;
                if(fits){level().levelEvent(2001,task,Block.getId(state));level().setBlock(task,crop.getStateForAge(0),3);
                    level().playSound(null,task,SoundEvents.CROP_PLANTED,SoundSource.BLOCKS,1,1);
                    for(int i=0;i<backpack.getContainerSize();i++)backpack.setItem(i,next.getItem(i));earnCareerXp(1);}
                else{finishFarmTask(true);return;}
            }else if(state.isAir()&&level().getBlockState(task.below()).is(Blocks.FARMLAND)){
                for(int i=0;i<backpack.getContainerSize();i++){var stack=backpack.getItem(i);var plant=plantFor(stack.getItem());if(!stack.isEmpty()&&plant!=null){level().setBlock(task,plant,3);backpack.removeItem(i,1);level().playSound(null,task,SoundEvents.CROP_PLANTED,SoundSource.BLOCKS,1,1);break;}}
            }
            finishFarmTask(false);return;
        }
        var state=level().getBlockState(station);if(!state.is(Blocks.COMPOSTER))return;
        int fill=state.getValue(ComposterBlock.LEVEL);
        boolean collect=fill==8&&canStore(List.of(new ItemStack(Items.BONE_MEAL)));
        boolean compost=fill<7&&(backpack.countItem(Items.WHEAT_SEEDS)>16||backpack.countItem(Items.BEETROOT_SEEDS)>16);
        if(!collect&&!compost){finishFarmTask(false);return;}
        if(distanceToSqr(Vec3.atCenterOf(station))>4){walk(station,.8);return;}
        if(fill==8&&canStore(List.of(new ItemStack(Items.BONE_MEAL)))){level().setBlock(station,state.setValue(ComposterBlock.LEVEL,0),3);backpack.addItem(new ItemStack(Items.BONE_MEAL));level().playSound(null,station,SoundEvents.COMPOSTER_EMPTY,SoundSource.BLOCKS,1,1);}
        else if(fill<7)for(Item seed:List.of(Items.WHEAT_SEEDS,Items.BEETROOT_SEEDS)){
            if(backpack.countItem(seed)>16){for(int i=0;i<backpack.getContainerSize();i++)if(backpack.getItem(i).is(seed)){
                var after=ComposterBlock.insertItem(this,state,(ServerLevel)level(),backpack.getItem(i),station);
                    level().levelEvent(1500,station,after!=state?1:0);backpack.setChanged();finishFarmTask(false);return;
            }}
        }
        finishFarmTask(false);
    }
    private boolean hasSeed(){for(int i=0;i<backpack.getContainerSize();i++)if(!backpack.getItem(i).isEmpty()&&plantFor(backpack.getItem(i).getItem())!=null)return true;return false;}
    private boolean canFarmUnderGriefingRule(){
        if(!PigWorldConfig.FARMER_IGNORE_MOB_GRIEFING.get())return net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(level(),this);
        // Override the gamerule default while retaining other mods' explicit event vetoes.
        var event=new net.minecraftforge.event.entity.EntityMobGriefingEvent(this);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event);
        return event.getResult()!=net.minecraftforge.eventbus.api.Event.Result.DENY;
    }
    private boolean hasLeatherWork(){return !leatherInput.isEmpty()||leatherDone>0;}
    private ItemStack leatherDisplay(){return !leatherInput.isEmpty()?leatherInput.copyWithCount(1):leatherDone>0?new ItemStack(Items.LEATHER):ItemStack.EMPTY;}
    /** Detach real stock before delivery/drop; the mouth stack is only a display. */
    private List<ItemStack> takeLeatherWork(){
        var items=new ArrayList<ItemStack>();
        if(!leatherInput.isEmpty())items.add(leatherInput);
        if(leatherDone>0)items.add(new ItemStack(Items.LEATHER,leatherDone));
        leatherInput=ItemStack.EMPTY;leatherDone=0;leatherTicks=0;customer=null;
        setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);return items;
    }
    private void dropStack(ItemStack stack){while(!stack.isEmpty()){int n=Math.min(stack.getCount(),stack.getMaxStackSize());spawnAtLocation(stack.split(n));}}
    private void dropWork(){
        if(profession()==VillagerProfession.FURNACE){setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);for(var item:furnace.take())dropStack(item);}
        for(var item:fishing.take())dropStack(item);
        if(alchemist.busy()){setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);for(var item:alchemist.take())dropStack(item);}
        if(zhugeliang.busy()){setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);dropStack(zhugeliang.take());}
        // The alchemist's mouth bottle/potion is a display, not additional owned stock.
        if(profession()==VillagerProfession.CLERIC||alchemy.busy()){
            setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);for(var item:alchemy.take())dropStack(item);
        }
        if(profession()==VillagerProfession.LEATHERWORKER||hasLeatherWork())for(var item:takeLeatherWork())dropStack(item);
        ItemStack held=getMainHandItem();setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);dropStack(held);
        for(int i=0;i<backpack.getContainerSize();i++)dropStack(backpack.removeItemNoUpdate(i));
        leatherDone=0;leatherTicks=0;repairCredit=0;customer=null;entityData.set(WORK,(byte)0);
    }
    @Override public void die(DamageSource source){if(!level().isClientSide&&!dead){dropWork();release(station);cancelReservation(false);station=null;release(home);home=null;}super.die(source);}
    @Override public Entity changeDimension(ServerLevel destination,net.minecraftforge.common.util.ITeleporter teleporter){
        // POI tickets and their coordinates belong to the old level.
        fishing.reset();if(isSleeping())stopSleeping();release(station);release(home);cancelReservation(false);station=null;home=null;task=null;stationFailures.clear();farmFailures.clear();nextFarmScan=0;
        return super.changeDimension(destination,teleporter);
    }
    @Override public void addAdditionalSaveData(CompoundTag tag){
        super.addAdditionalSaveData(tag);tag.putString("CitizenProfession",profession().name());tag.putBoolean("CitizenGenerated",generated);
        tag.putBoolean("StrategistEligible",strategistEligible);tag.putBoolean("AlchemistEligible",alchemistEligible);
        tag.putInt("CitizenXp",careerXp());tag.putInt("RepairXpRemainder",repairXpRemainder);
        tag.putDouble("CitizenXpRemainder",careerXpRemainder);
        if(station!=null)tag.putLong("CitizenStation",station.asLong());if(home!=null)tag.putLong("CitizenHome",home.asLong());
        if(cottageBed!=null)tag.putLong("CottageBed",cottageBed.asLong());
        if(cottageWorkstation!=null)tag.putLong("CottageWorkstation",cottageWorkstation.asLong());
        if(pendingStation!=null){tag.putLong("CitizenPendingStation",pendingStation.asLong());tag.putLong("CitizenPendingUntil",pendingUntil);}
        tag.putLong("CitizenWakeUntil",wakeUntil);
        if(customer!=null)tag.putUUID("CitizenCustomer",customer);tag.putDouble("RepairCredit",repairCredit);
        var items=new net.minecraft.nbt.ListTag();for(int i=0;i<backpack.getContainerSize();i++)if(!backpack.getItem(i).isEmpty()){var item=backpack.getItem(i).save(new CompoundTag());item.putInt("Slot",i);items.add(item);}tag.put("CitizenInventory",items);
        tag.put("LeatherInput",leatherInput.save(new CompoundTag()));tag.putInt("LeatherTicks",leatherTicks);tag.putInt("LeatherDone",leatherDone);
        tag.put("AlchemyWork",alchemy.save());
        tag.put("ZhugeliangWork",zhugeliang.save());tag.put("AlchemistWork",alchemist.save());
        tag.put("CitizenFurnace",furnace.save());
        tag.put("FishingCatch",fishing.save());
        tag.putBoolean("FishingUnloading",fishing.unloading());
    }
    @Override public void readAdditionalSaveData(CompoundTag tag){
        super.readAdditionalSaveData(tag);strategistEligible=tag.getBoolean("StrategistEligible");alchemistEligible=tag.getBoolean("AlchemistEligible");
        var savedJob=VillagerProfession.parse(tag.getString("CitizenProfession"));
        entityData.set(JOB,(canBecome(savedJob)?savedJob:VillagerProfession.NONE).ordinal());generated=tag.getBoolean("CitizenGenerated");
        entityData.set(CAREER_XP,Math.max(0,Math.min(CitizenLevels.MAX_XP,tag.getInt("CitizenXp"))));repairXpRemainder=Math.max(0,Math.min(9,tag.getInt("RepairXpRemainder")));
        careerXpRemainder=tag.getDouble("CitizenXpRemainder");
        if(!Double.isFinite(careerXpRemainder)||careerXpRemainder<0||careerXpRemainder>=1)careerXpRemainder=0;
        station=tag.contains("CitizenStation")?BlockPos.of(tag.getLong("CitizenStation")):null;home=tag.contains("CitizenHome")?BlockPos.of(tag.getLong("CitizenHome")):null;
        cottageBed=tag.contains("CottageBed")?BlockPos.of(tag.getLong("CottageBed")):null;
        cottageWorkstation=tag.contains("CottageWorkstation")?BlockPos.of(tag.getLong("CottageWorkstation")):null;
        if(!canBecome(savedJob)){station=null;cottageWorkstation=null;}
        pendingStation=tag.contains("CitizenPendingStation")?BlockPos.of(tag.getLong("CitizenPendingStation")):null;pendingUntil=tag.getLong("CitizenPendingUntil");
        wakeUntil=tag.getLong("CitizenWakeUntil");
        customer=tag.hasUUID("CitizenCustomer")?tag.getUUID("CitizenCustomer"):null;repairCredit=tag.getDouble("RepairCredit");
        backpack=new SimpleContainer(backpackSize());for(var element:tag.getList("CitizenInventory",10)){var item=(CompoundTag)element;int slot=item.getInt("Slot");if(slot>=0&&slot<backpack.getContainerSize())backpack.setItem(slot,ItemStack.of(item));}
        leatherInput=ItemStack.of(tag.getCompound("LeatherInput"));leatherTicks=tag.getInt("LeatherTicks");leatherDone=tag.getInt("LeatherDone");
        alchemist.load(tag.getCompound("AlchemistWork"));if(alchemist.busy())setItemSlot(EquipmentSlot.MAINHAND,alchemist.display());
        zhugeliang.load(tag.getCompound("ZhugeliangWork"));
        if(zhugeliang.busy())setItemSlot(EquipmentSlot.MAINHAND,zhugeliang.display());
        alchemy.load(tag.getCompound("AlchemyWork"));if(profession()==VillagerProfession.CLERIC)setItemSlot(EquipmentSlot.MAINHAND,alchemy.display());
        else if(profession()==VillagerProfession.LEATHERWORKER)setItemSlot(EquipmentSlot.MAINHAND,leatherDisplay());
        fishing.load(tag.getList("FishingCatch",10),tag.getBoolean("FishingUnloading"));
        furnace.load(tag.getCompound("CitizenFurnace"));
    }
}
