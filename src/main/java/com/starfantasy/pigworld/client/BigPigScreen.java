package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class BigPigScreen extends AbstractContainerScreen<BigPigMenu> {
    private static final int PAGE_SIZE=15;
    private int page;
    private EditBox search;
    private Button previous,next,feedAll;
    private final List<Button> feedButtons=new ArrayList<>();
    private List<BigPigNetwork.Entry> visible=List.of();
    public BigPigScreen(BigPigMenu menu,Inventory inventory,Component title) {
        super(menu,inventory,title);imageWidth=330;imageHeight=224;
    }
    private static Component label(String key,Object... args) { return Component.translatable("big_pig.starfantasy_pigworld."+key,args); }
    @Override protected void init() {
        super.init();feedButtons.clear();
        search=new EditBox(font,leftPos+30,topPos+32,108,14,label("search"));search.setMaxLength(80);search.setHint(label("search"));
        search.setResponder(s->{page=0;refresh();});addRenderableWidget(search);
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;refresh();}).bounds(leftPos+194,topPos+190,24,18).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;refresh();}).bounds(leftPos+274,topPos+190,24,18).build());
        feedAll=addRenderableWidget(Button.builder(label("feed_all"),b->submit(new ResourceLocation("minecraft:air"),true)).bounds(leftPos+42,topPos+54,84,16).build());
        for(int i=0;i<PAGE_SIZE;i++) {
            final int index=i;
            feedButtons.add(addRenderableWidget(Button.builder(label("feed"),b->{if(index<visible.size())submit(visible.get(index).item(),false);})
                .bounds(cardX(i),cardY(i)+20,30,13).build()));
        }
        refresh();
    }
    private int cardX(int i) { return leftPos+(i<9?26:188)+(i%3)*43; }
    private int cardY(int i) { return topPos+81+(i<9?(i/3)*41:((i-9)/3)*51); }
    private List<BigPigNetwork.Entry> filtered() {
        String query=search==null?"":search.getValue().trim().toLowerCase(Locale.ROOT);
        return menu.entries.stream().filter(e->query.isEmpty()||BuiltInRegistries.ITEM.get(e.item()).getDescription().getString().toLowerCase(Locale.ROOT).contains(query)||e.item().toString().contains(query))
            .sorted(Comparator.comparing(BigPigNetwork.Entry::fed).thenComparing(e->e.count()==0)
                .thenComparing(e->BuiltInRegistries.ITEM.get(e.item()).getDescription().getString()).thenComparing(e->e.item().toString())).toList();
    }
    private void refresh() {
        var all=filtered();int pages=Math.max(1,(all.size()+PAGE_SIZE-1)/PAGE_SIZE);page=Math.max(0,Math.min(page,pages-1));
        visible=all.subList(Math.min(page*PAGE_SIZE,all.size()),Math.min((page+1)*PAGE_SIZE,all.size()));
        if(previous==null)return;
        previous.active=page>0;next.active=page+1<pages;
        feedAll.active=menu.ready&&!menu.blocked&&menu.entries.stream().anyMatch(e->!e.fed()&&e.count()>0);
        for(int i=0;i<feedButtons.size();i++) {
            var b=feedButtons.get(i);b.visible=i<visible.size();
            b.active=b.visible&&menu.ready&&!menu.blocked&&!visible.get(i).fed()&&visible.get(i).count()>0;
            b.setMessage(b.visible&&visible.get(i).fed()?label("fed"):label("feed"));
        }
    }
    private void submit(ResourceLocation item,boolean all) { BigPigNetwork.CHANNEL.sendToServer(new BigPigNetwork.Feed(menu.containerId,item,all)); }
    public static void receive(BigPigNetwork.Catalog msg) {
        var mc=Minecraft.getInstance();if(mc.player==null||!(mc.player.containerMenu instanceof BigPigMenu menu)||menu.containerId!=msg.menu())return;
        if(msg.reset()){menu.entries.clear();menu.ready=false;}
        menu.entries.addAll(msg.entries());menu.required=msg.required();menu.blocked=msg.blocked();
        if(msg.last()){menu.ready=true;if(mc.screen instanceof BigPigScreen screen)screen.refresh();}
    }
    private void centered(GuiGraphics g,Component text,int x,int y,int color){g.drawString(font,text,x-font.width(text)/2,y,color,false);}
    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY) {
        int x=leftPos,y=topPos;
        g.fill(x+3,y+4,x+327,y+223,0xFF5C372E);g.fill(x,y+2,x+330,y+218,0xFF8D5142);
        g.fill(x+7,y+6,x+163,y+213,0xFFC8AD80);g.fill(x+167,y+6,x+323,y+213,0xFFC8AD80);
        g.fill(x+10,y+7,x+161,y+210,0xFFF5E9CC);g.fill(x+169,y+7,x+320,y+210,0xFFF8EED6);
        g.fill(x+157,y+8,x+163,y+208,0xFFE0CBA5);g.fill(x+163,y+7,x+167,y+212,0xFF986D50);g.fill(x+167,y+8,x+173,y+208,0xFFE7D4B0);
        centered(g,title.copy().withStyle(s->s.withColor(0x94566F)),x+84,y+16,0xFF634235);
        int fed=(int)menu.entries.stream().filter(BigPigNetwork.Entry::fed).count();
        centered(g,label("progress",fed,menu.required),x+246,y+16,0xFF634235);
        g.fill(x+194,y+33,x+298,y+39,0xFFD7C2A0);g.fill(x+194,y+33,x+194+(int)(104*Math.min(1,fed/(double)Math.max(1,menu.required))),y+39,0xFFD991A6);
        centered(g,label("foods"),x+246,y+57,0xFF795A45);
        for(int i=0;i<visible.size();i++) {
            var e=visible.get(i);int cx=cardX(i),cy=cardY(i);var stack=BuiltInRegistries.ITEM.get(e.item()).getDefaultInstance();
            boolean dim=!e.fed()&&e.count()==0;
            if(dim)g.setColor(.35F,.35F,.35F,1F);
            g.renderItem(stack,cx+7,cy);
            if(dim)g.setColor(1F,1F,1F,1F);
            if(e.count()>1)g.renderItemDecorations(font,stack,cx+7,cy,Integer.toString(e.count()));
            if(e.fed())drawCheck(g,cx+26,cy+3);
        }
        int pages=Math.max(1,(filtered().size()+PAGE_SIZE-1)/PAGE_SIZE);
        centered(g,Component.literal((page+1)+" / "+pages),x+246,y+194,0xFF694B35);
    }
    private static void drawCheck(GuiGraphics g,int x,int y){
        for(int i=0;i<4;i++)g.fill(x+i,y+4+i,x+i+2,y+6+i,0xFF52844E);
        for(int i=0;i<7;i++)g.fill(x+3+i,y+7-i,x+5+i,y+9-i,0xFF52844E);
    }
    @Override protected void renderLabels(GuiGraphics g,int x,int y) { }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial) {
        renderBackground(g);super.render(g,mouseX,mouseY,partial);
        for(int i=0;i<visible.size();i++)if(mouseX>=cardX(i)&&mouseX<cardX(i)+37&&mouseY>=cardY(i)&&mouseY<cardY(i)+19)
            g.renderTooltip(font,BuiltInRegistries.ITEM.get(visible.get(i).item()).getDefaultInstance(),mouseX,mouseY);
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers) {
        if(search.isFocused()&&key!=256)return search.keyPressed(key,scan,modifiers)||search.canConsumeInput();
        return super.keyPressed(key,scan,modifiers);
    }
}
