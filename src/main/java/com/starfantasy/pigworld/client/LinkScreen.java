package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.PigWorldSounds;
import com.starfantasy.pigworld.table.LinkBoard;
import com.starfantasy.pigworld.table.LinkMenu;
import com.starfantasy.pigworld.table.TableGame;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

public final class LinkScreen extends GameTableScreen<LinkMenu> {
    private static final int CELL = 22, X = 18, Y = 37;
    private final TableHitStars stars = new TableHitStars();
    private record Pop(LinkMenu.Match match, long start) {}
    private final List<Pop> pops = new ArrayList<>();

    public LinkScreen(LinkMenu menu, Inventory inventory, Component title) {
        super(menu, title, TableGame.LINK);
        menu.onMatch(this::matched);
    }

    @Override public void removed() {
        menu.onMatch(null);
        super.removed();
    }

    @Override protected void resetEffects() {
        pops.clear();
        stars.clear();
    }

    @Override protected Component tierCondition(int tier) {
        if (tier == 1) return text("tier1");
        return text("time_remaining", tier == 3 ? LinkMenu.THREE_STAR_REMAINING_SECONDS : 0);
    }

    @Override protected int clickableCard(double mouseX, double mouseY) {
        double x = mouseX - X, y = mouseY - Y;
        if (x < 0 || y < 0 || x >= CELL * LinkBoard.WIDTH || y >= CELL * LinkBoard.HEIGHT) return -1;
        int slot = (int)(y / CELL) * LinkBoard.WIDTH + (int)(x / CELL);
        return menu.tile(slot) == 0 ? -1 : slot;
    }

    @Override protected void board(GuiGraphics g, float mx, float my) {
        boardFrame(g);
        timer(g, menu.seconds(), LinkMenu.LIMIT);
        long now = Util.getMillis();
        float pulse = .5f + .5f * Mth.cos((now % 1400L) / 1400f * Mth.TWO_PI);
        int hintFace = FastColor.ARGB32.lerp(pulse, 0xffffedac, 0xffffce44);
        int hintEdge = FastColor.ARGB32.lerp(pulse, 0xffb98128, 0xffffdc56);
        int count = 0;
        for (int i = 0; i < LinkBoard.SIZE; i++) {
            int tile = menu.tile(i);
            if (tile == 0) continue;
            count++;
            int x = X + i % LinkBoard.WIDTH * CELL, y = Y + i / LinkBoard.WIDTH * CELL;
            boolean selected = menu.selected() == i;
            boolean hover = canHover() && mx >= x && mx < x + CELL && my >= y && my < y + CELL;
            int color = selected ? 0xffa7efd1 : hover ? 0xffffe7c4 : 0xfffff8e9;
            boolean hinted = menu.isHinted(i);
            int edge = hinted ? hintEdge : selected ? 0xff4b9780 : 0xffac896a;
            card(g, x, y, tile, hinted && !selected ? hintFace : color, edge);
        }
        drawMatches(g, now);
        stars.draw(g, now);
        counter(g, text("remaining"), Component.literal(Integer.toString(count)));
    }

    private void card(GuiGraphics g, int x, int y, int icon, int face, int edge) {
        panel(g, x, y, CELL - 1, CELL - 2, face, edge);
        renderIcon(g, icon, x + 3, y + 2);
    }

    private void matched(LinkMenu.Match match) {
        long now = Util.getMillis();
        pops.add(new Pop(match, now));
        for (int cell : List.of(match.first(), match.second()))
            stars.burst(X + (cell % LinkBoard.WIDTH + .5f) * CELL, Y + (cell / LinkBoard.WIDTH + .5f) * CELL, now);
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(PigWorldSounds.GAME_TABLE_HIT.get(), 1));
    }

    private void drawMatches(GuiGraphics g, long now) {
        pops.removeIf(pop -> matchCardScale(now - pop.start()) == 0);
        for (Pop pop : pops) {
            long age = now - pop.start();
            var path = pop.match().path();
            for (int i = 1; i < path.size(); i++) {
                var a = path.get(i - 1); var b = path.get(i);
                int x1 = X + a.x() * CELL + CELL / 2, y1 = Y + a.y() * CELL + CELL / 2;
                int x2 = X + b.x() * CELL + CELL / 2, y2 = Y + b.y() * CELL + CELL / 2;
                g.fill(Math.min(x1,x2)-1, Math.min(y1,y2)-1, Math.max(x1,x2)+2, Math.max(y1,y2)+2, 0xffaff4d8);
            }
            float size = matchCardScale(age);
            shrinkCard(g, pop.match().first(), pop.match().icon(), size);
            shrinkCard(g, pop.match().second(), pop.match().icon(), size);
        }
    }

    private void shrinkCard(GuiGraphics g, int cell, int icon, float scale) {
        g.pose().pushPose();
        g.pose().translate(X + (cell % LinkBoard.WIDTH + .5f) * CELL, Y + (cell / LinkBoard.WIDTH + .5f) * CELL, 1);
        g.pose().scale(scale, scale, 1);
        card(g, -CELL / 2, -CELL / 2, icon, 0xffbeefd7, 0xff72a68a);
        g.pose().popPose();
    }

}
