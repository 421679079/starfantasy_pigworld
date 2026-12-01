package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public final class AlchemyScreen extends AbstractContainerScreen<AlchemyMenu> {
    private EditBox search;
    private Button previous,next,submit,minus,plus,previousMaterials,nextMaterials;
    private final List<Button> entries=new ArrayList<>();
    private List<AlchemyCatalog.Recipe> filtered=List.of();
    private AlchemyCatalog.Recipe selected;
    private int page,count=1,knownSize=-1,materialPage;
    private final Inventory inventory;
    public AlchemyScreen(AlchemyMenu menu,Inventory inventory,Component title){super(menu,inventory,title);this.inventory=inventory;imageWidth=320;imageHeight=236;}
    private static Component text(String key,Object... values){return Component.translatable("alchemy.starfantasy_pigworld."+key,values);}
    public static void receive(AlchemyNetwork.Catalog packet){
        var player=Minecraft.getInstance().player;
        if(player!=null&&player.containerMenu instanceof AlchemyMenu menu&&menu.containerId==packet.menu()){
            if(packet.reset())menu.recipes.clear();if(menu.recipes.size()+packet.recipes().size()<=2048)menu.recipes.addAll(packet.recipes());
        }
    }
    @Override protected void init(){
        super.init();entries.clear();
        search=new EditBox(font,leftPos+10,topPos+26,138,16,text("search"));search.setHint(text("search"));search.setMaxLength(80);search.setResponder(value->{page=0;refresh();});addRenderableWidget(search);
        for(int i=0;i<6;i++){
            final int index=i;entries.add(addRenderableWidget(Button.builder(Component.empty(),button->{int slot=page*6+index;if(slot<filtered.size()){selected=filtered.get(slot);materialPage=0;}})
                    .bounds(leftPos+8+(i%2)*72,topPos+46+(i/2)*24,70,22).build()));
        }
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;refresh();}).bounds(leftPos+8,topPos+122,24,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;refresh();}).bounds(leftPos+128,topPos+122,24,20).build());
        minus=addRenderableWidget(Button.builder(Component.literal("−"),b->{count=Math.max(1,count-(hasShiftDown()?64:1));}).bounds(leftPos+164,topPos+26,20,20).build());
        plus=addRenderableWidget(Button.builder(Component.literal("+"),b->{if(canIncrease())count=Math.min(AlchemyWork.LIMIT-menu.pending()-menu.completed(),count+(hasShiftDown()?64:1));}).bounds(leftPos+222,topPos+26,20,20).build());
        submit=addRenderableWidget(Button.builder(text("submit"),b->{if(selected!=null)AlchemyNetwork.CHANNEL.sendToServer(new AlchemyNetwork.Submit(menu.containerId,selected.id(),count));}).bounds(leftPos+164,topPos+122,148,20).build());
        previousMaterials=addRenderableWidget(Button.builder(Component.literal("<"),b->materialPage--).tooltip(Tooltip.create(text("previous_materials"))).bounds(leftPos+268,topPos+26,20,20).build());
        nextMaterials=addRenderableWidget(Button.builder(Component.literal(">"),b->materialPage++).tooltip(Tooltip.create(text("next_materials"))).bounds(leftPos+292,topPos+26,20,20).build());
        refresh();
    }
    private void refresh(){
        if(search==null)return;String query=search.getValue().toLowerCase(Locale.ROOT).trim();
        filtered=menu.recipes.stream().filter(r->r.output().getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)
                ||String.valueOf(ForgeRegistries.ITEMS.getKey(r.output().getItem())).contains(query)
                ||String.valueOf(r.output().getTag()).toLowerCase(Locale.ROOT).contains(query)).sorted(Comparator.comparing(r->r.output().getHoverName().getString())).toList();
        page=Math.max(0,Math.min(page,Math.max(0,(filtered.size()-1)/6)));
        if(!filtered.contains(selected)){selected=filtered.isEmpty()?null:filtered.get(0);materialPage=0;}
        for(int i=0;i<entries.size();i++){var button=entries.get(i);button.visible=page*6+i<filtered.size();button.setMessage(Component.empty());}
        previous.active=page>0;next.active=(page+1)*6<filtered.size();knownSize=menu.recipes.size();
    }
    @Override protected void containerTick(){super.containerTick();search.tick();if(knownSize!=menu.recipes.size())refresh();}
    private int available(ItemStack cost){int total=0;for(int i=0;i<36;i++){var s=inventory.getItem(i);if(AlchemyCatalog.matches(s,cost))total+=s.getCount();}var off=inventory.player.getOffhandItem();if(AlchemyCatalog.matches(off,cost))total+=off.getCount();return total;}
    private boolean enough(){if(selected==null)return false;for(var cost:selected.cost())if(available(cost)<cost.getCount()*count)return false;return true;}
    private boolean canIncrease(){return selected!=null&&count+menu.pending()+menu.completed()<AlchemyWork.LIMIT&&(inventory.player.isCreative()||enough());}
    @Override protected void renderBg(GuiGraphics g,float partial,int x,int y){
        CitizenGuiTextures.panel(g,leftPos,topPos,imageWidth,imageHeight);
        for(var slot:menu.slots)CitizenGuiTextures.slot(g,leftPos+slot.x,topPos+slot.y);
    }
    @Override protected void renderLabels(GuiGraphics g,int x,int y){
        g.drawString(font,text("title"),12,8,0x404040,false);
        var pageLabel=Component.literal((page+1)+" / "+Math.max(1,(filtered.size()+5)/6));g.drawString(font,pageLabel,80-font.width(pageLabel)/2,128,0x404040,false);
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial){
        if(knownSize!=menu.recipes.size())refresh();
        minus.active=count>1;plus.active=canIncrease();submit.active=selected!=null&&menu.accepts()&&menu.pending()+menu.completed()+count<=64&&(inventory.player.isCreative()||enough());
        previousMaterials.visible=nextMaterials.visible=selected!=null&&selected.cost().size()>6;
        previousMaterials.active=materialPage>0;nextMaterials.active=selected!=null&&(materialPage+1)*6<selected.cost().size();
        renderBackground(g);super.render(g,mouseX,mouseY,partial);
        ItemStack tooltip=ItemStack.EMPTY;
        if(selected!=null){
            int x=leftPos+196,y=topPos+28;CitizenGuiTextures.slot(g,x,y);g.renderItem(selected.output(),x,y);
            g.renderItemDecorations(font,selected.output(),x,y,Integer.toString(count));
            if(mouseX>=x-1&&mouseX<x+17&&mouseY>=y-1&&mouseY<y+17)tooltip=selected.output();
        }
        for(int i=0;i<entries.size();i++)if(entries.get(i).visible){
            var recipe=filtered.get(page*6+i);int x=leftPos+10+(i%2)*72,y=topPos+47+(i/2)*24;
            if(selected!=null&&selected.id().equals(recipe.id()))g.fill(x-2,y-2,x,y+18,0xFF86629A);
            g.renderItem(recipe.output(),x,y);g.drawString(font,font.plainSubstrByWidth(recipe.output().getHoverName().getString(),48),x+18,y,0xFFFFFFFF,true);
            g.drawString(font,font.plainSubstrByWidth(summary(recipe.output(),false),48),x+18,y+10,0xFFE4D2E6,true);
            if(entries.get(i).isHovered())tooltip=recipe.output();
        }
        if(selected!=null)for(int i=0;i<6&&materialPage*6+i<selected.cost().size();i++){
            var item=selected.cost().get(materialPage*6+i);int x=leftPos+166+(i%2)*74,y=topPos+54+(i/2)*22,need=item.getCount()*count,have=available(item);
            CitizenGuiTextures.slot(g,x,y);g.renderItem(item,x,y);
            String owned=have+" / ";g.drawString(font,owned,x+19,y+4,0x404040,false);
            g.drawString(font,Integer.toString(need),x+19+font.width(owned),y+4,have>=need?0x404040:0xCC2222,false);
            if(mouseX>=x&&mouseX<x+73&&mouseY>=y&&mouseY<y+18)tooltip=item;
        }
        renderTooltip(g,mouseX,mouseY);
        if(!tooltip.isEmpty())g.renderTooltip(font,tooltip,mouseX,mouseY);
    }
    private static String summary(ItemStack stack,boolean full){
        var effects=net.minecraft.world.item.alchemy.PotionUtils.getMobEffects(stack);if(effects.isEmpty())return "";
        var effect=effects.get(0);String tier=Component.translatable("enchantment.level."+(effect.getAmplifier()+1)).getString();
        String duration=effect.getDuration()>20?net.minecraft.world.effect.MobEffectUtil.formatDuration(effect,1).getString():"";
        return full?effect.getEffect().getDisplayName().getString()+" "+tier+" "+duration:tier+(duration.isEmpty()?"":" · "+duration);
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers){if(search.isFocused()&&key!=256)return search.keyPressed(key,scan,modifiers)||search.canConsumeInput();return super.keyPressed(key,scan,modifiers);}
}
