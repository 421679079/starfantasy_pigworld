package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.pigbin.client.PigBinTheme;
import com.starfantasy.pigworld.table.TableGame;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class GameTableTip {
    private static final int GAP = 5;
    private static final float TEXT_SCALE = .9f;
    private static final ItemStack CARROT = new ItemStack(Items.CARROT);
    private final TableGame game;
    private final Font font;
    private final List<FormattedCharSequence> lines;
    private final float textScale, width;
    private final int iconWidth;

    GameTableTip(TableGame game, Font font, int maxWidth) {
        this.game = game;
        this.font = font;
        iconWidth = switch (game) {
            case TRIPLE -> 44;
            case MEMORY -> 31;
            case HIDE_PIG -> 24;
            case LINK -> 39;
            case WHACK_PIG -> 20;
            case MERGE_PIG -> 16;
        };
        Component caption = Component.translatable(game.titleKey() + ".tip");
        int available = maxWidth - iconWidth - GAP;
        float fit = (float)available / Math.max(1, font.width(caption));
        if (fit >= .8f) {
            textScale = Math.min(TEXT_SCALE, fit);
            lines = List.of(caption.getVisualOrderText());
        } else {
            textScale = TEXT_SCALE;
            lines = font.split(caption, (int)(available / textScale));
        }
        int longest = lines.stream().mapToInt(font::width).max().orElse(0);
        width = iconWidth + GAP + longest * textScale;
    }

    void draw(GuiGraphics g, int centerX, int centerY) {
        var pose = g.pose();
        pose.pushPose();
        pose.translate(centerX - width / 2, centerY, 0);
        switch (game) {
            case TRIPLE -> {
                for (int i = 0; i < 3; i++) card(g, i * 15, -8, 14, 0xffa87962);
            }
            case MEMORY -> {
                card(g, 0, -9, 16, 0xffbc986f);
                card(g, 17, -9, 16, 0xffbc986f);
            }
            case HIDE_PIG -> {
                pose.pushPose();
                pose.translate(12, -3, 0);
                pose.scale(.60f, .60f, 1);
                GameTableScreen.chest(g, 0, 0, 1, false, () -> PigBinTheme.drawPig(g, -16, -16, 32, 0));
                pose.popPose();
            }
            case LINK -> {
                int mint = 0xffaff4d8;
                g.fill(12, -5, 21, -3, mint);
                g.fill(19, -5, 21, 6, mint);
                g.fill(19, 4, 28, 6, mint);
                card(g, 0, -12, 14, 0xffac896a);
                card(g, 25, -3, 14, 0xffac896a);
            }
            case MERGE_PIG -> MergePigScreen.drawBall(g, 8, 0, 8, 5, 0);
            case WHACK_PIG -> WhackPigScreen.drawBombPig(g, 0, -10, iconWidth);
        }
        pose.translate(iconWidth + GAP, -lines.size() * font.lineHeight * textScale / 2, 0);
        pose.scale(textScale, textScale, 1);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), 0, i * font.lineHeight, 0xffffffff, true);
        }
        pose.popPose();
    }

    private static void card(GuiGraphics g, int x, int y, int height, int edge) {
        GameTableScreen.panel(g, x, y, 14, height, 0xfffff8e9, edge);
        g.pose().pushPose();
        g.pose().translate(x + 1, y + (height - 12) / 2f, 1);
        g.pose().scale(.75f, .75f, .08f);
        g.renderItem(CARROT, 0, 0);
        g.pose().popPose();
    }
}
