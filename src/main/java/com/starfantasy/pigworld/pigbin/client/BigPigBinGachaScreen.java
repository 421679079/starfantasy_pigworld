package com.starfantasy.pigworld.pigbin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.starfantasy.pigworld.pigbin.PigBinModule;
import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import com.starfantasy.pigworld.pigbin.config.SyncedPigBinConfig;
import com.starfantasy.pigworld.pigbin.gacha.GachaRollResult;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinGachaMenu;
import com.starfantasy.pigworld.pigbin.network.OpenGachaHistoryPacket;
import com.starfantasy.pigworld.pigbin.network.OpenGachaRatesPacket;
import com.starfantasy.pigworld.pigbin.network.GachaRollPacket;
import com.starfantasy.pigworld.pigbin.network.OpenBigPigBinPacket;
import com.starfantasy.pigworld.pigbin.network.PigBinNetwork;
import com.starfantasy.pigworld.pigbin.registry.PigBinRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class BigPigBinGachaScreen extends AbstractContainerScreen<BigPigBinGachaMenu> {
    private static final ResourceLocation BURST = gachaTexture("gacha_burst");
    private static final ResourceLocation[] GACHA_START_FRAMES = numberedGachaFrames("gacha_start_", 32);
    private static final ResourceLocation[] GACHA_CARDS = rarityGachaTextures("gacha_card_", 4);
    private static final ResourceLocation[][] GACHA_SPIN_FRAMES = spinGachaFrames();
    private static final ResourceLocation[] GACHA_BALLS = rarityGachaTextures("gacha_ball_", 4);
    private static final ResourceLocation[] GACHA_BEAM_FRAMES = numberedGachaFrames("gacha_beam_", 8);
    private static final int TOP_LEFT_BUTTON_X = 74;
    private static final int TOP_RIGHT_BUTTON_X = 162;
    private static final int BOTTOM_LEFT_BUTTON_X = 18;
    private static final int BOTTOM_CENTER_BUTTON_X = 113;
    private static final int BOTTOM_RIGHT_BUTTON_X = 208;
    private static final int TOP_BUTTON_Y = 174;
    private static final int BOTTOM_BUTTON_Y = 202;
    private static final int BUTTON_WIDTH = 80;
    private static final int BOTTOM_BUTTON_WIDTH = 90;
    private static final int BUTTON_HEIGHT = 20;
    private static final int STAGE_NONE = 0;
    private static final int STAGE_CHARGE = 1;
    private static final int STAGE_REVEAL = 2;
    private static final int NORMAL_CHARGE_TICKS = 80;
    private static final int UPGRADE_CHARGE_TICKS = 100;
    private static final int START_FRAME_TICKS = 32;
    private static final int CARD_POP_TICKS = 6;
    private static final int FAKE_CARD_HOLD_TICKS = 24;
    private static final int SPIN_FRAME_TICKS = 8;
    private static final int CARD_POP_END_TICK = START_FRAME_TICKS + CARD_POP_TICKS;
    private static final int FAKE_CARD_HOLD_END_TICK = CARD_POP_END_TICK + FAKE_CARD_HOLD_TICKS;
    private static final int SPIN_END_TICK = FAKE_CARD_HOLD_END_TICK + SPIN_FRAME_TICKS;
    private static final int EFFECT_CENTER_X = 158;
    private static final int EFFECT_CENTER_Y = 99;
    private static final int GACHA_CANVAS_SIZE = 100;
    private static final int GACHA_BALL_TEXTURE_SIZE = 6;
    private static final int BURST_FRAME_COUNT = 4;
    private static final int BURST_FRAME_SIZE = 64;
    private static final int BURST_DISPLAY_SIZE = 32;
    private static final int PARTICLE_LIFETIME_TICKS = 15;
    private static final int PARTICLE_FADE_TICKS = 5;
    private static final float PARTICLE_MIN_SPEED = 5.0F;
    private static final float PARTICLE_MAX_SPEED = 10.0F;
    private static final float RESULT_SCALE = 1.1F;

    private TexturedButton historyButton;
    private TexturedButton ratesButton;
    private TexturedButton backButton;
    private TexturedButton singleButton;
    private TexturedButton tenButton;
    private int animationStage = STAGE_NONE;
    private int animationTick;
    private int revealCount;
    private int[] revealTicks = new int[0];
    private int highestRarity;
    private int chargeActualRarity = 1;
    private int chargeDisplayRarity = 1;
    private boolean chargeUpgradeReveal;
    private final Random animationRandom = new Random();
    private final List<GachaParticle> chargeParticles = new ArrayList<>();
    private List<GachaRollResult> results = List.of();

    public BigPigBinGachaScreen(BigPigBinGachaMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 316;
        imageHeight = 232;
        titleLabelY = 13;
        titleLabelX = 38;
        inventoryLabelY = 1000;
    }

    public BlockPos pos() {
        return menu.pos();
    }

    public void playResults(List<GachaRollResult> newResults, int highestPityRarity) {
        results = List.copyOf(newResults);
        highestRarity = 1;
        for (GachaRollResult result : results) {
            highestRarity = Math.max(highestRarity, result.rarity());
        }
        animationStage = STAGE_CHARGE;
        animationTick = 0;
        revealCount = 0;
        revealTicks = new int[results.size()];
        for (int i = 0; i < revealTicks.length; i++) {
            revealTicks[i] = -1;
        }
        chargeActualRarity = highestRarity;
        int displayFloor = Math.max(1, Math.min(highestRarity, highestPityRarity));
        chargeUpgradeReveal = highestRarity > displayFloor && animationRandom.nextFloat() < 0.5F;
        chargeDisplayRarity = chargeUpgradeReveal ? displayFloor + animationRandom.nextInt(highestRarity - displayFloor) : highestRarity;
        chargeParticles.clear();
    }

    @Override
    protected void init() {
        super.init();
        historyButton = new TexturedButton(leftPos + TOP_LEFT_BUTTON_X, topPos + TOP_BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT,
                Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_history"), button -> openHistory());
        addRenderableWidget(historyButton);
        ratesButton = new TexturedButton(leftPos + TOP_RIGHT_BUTTON_X, topPos + TOP_BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT,
                Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_rates"), button -> openRates());
        addRenderableWidget(ratesButton);
        backButton = new TexturedButton(leftPos + BOTTOM_LEFT_BUTTON_X, topPos + BOTTOM_BUTTON_Y, BOTTOM_BUTTON_WIDTH, BUTTON_HEIGHT,
                Component.translatable("screen.starfantasy_pigworld.big_pig_bin.back"), button -> {
                    stopChargeAnimation();
                    PigBinNetwork.channel.sendToServer(new OpenBigPigBinPacket(menu.pos()));
                });
        addRenderableWidget(backButton);
        singleButton = new TexturedButton(leftPos + BOTTOM_CENTER_BUTTON_X, topPos + BOTTOM_BUTTON_Y, BOTTOM_BUTTON_WIDTH, BUTTON_HEIGHT,
                rollLabel("screen.starfantasy_pigworld.big_pig_bin.gacha_single", gachaCost(1)), button -> requestRoll(1));
        addRenderableWidget(singleButton);
        tenButton = new TexturedButton(leftPos + BOTTOM_RIGHT_BUTTON_X, topPos + BOTTOM_BUTTON_Y, BOTTOM_BUTTON_WIDTH, BUTTON_HEIGHT,
                rollLabel("screen.starfantasy_pigworld.big_pig_bin.gacha_ten", gachaCost(10)), button -> requestRoll(10));
        addRenderableWidget(tenButton);
        updateRollButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateRollButtons();
        tickAnimation();
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderAnimation(guiGraphics, partialTick);
        renderTooltip(guiGraphics, mouseX, mouseY);
        ItemStack hovered = hoveredResult(mouseX, mouseY);
        if (!hovered.isEmpty()) guiGraphics.renderTooltip(font, hovered, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        PigBinTheme.shell(guiGraphics, leftPos, topPos, imageWidth, imageHeight);
        PigBinTheme.panel(guiGraphics, leftPos + 16, topPos + 38, 284, 128);
        guiGraphics.fill(leftPos + 20, topPos + 161, leftPos + 296, topPos + 162, 0xFF927684);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title, titleLabelX, titleLabelY, ShopButton.TEXT, false);
        guiGraphics.drawString(font, Component.translatable("screen.starfantasy_pigworld.big_pig_bin.balance", PigBinConfig.formatMoney(menu.balanceUnits())), 210, 13, ShopButton.GOLD, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && animationStage != STAGE_NONE && !isActionButtonClick(mouseX, mouseY)) {
            skipAnimation();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void requestRoll(int rolls) {
        stopChargeAnimation();
        playBuySound();
        PigBinNetwork.channel.sendToServer(new GachaRollPacket(menu.pos(), rolls));
    }

    private void openHistory() {
        stopChargeAnimation();
        PigBinNetwork.channel.sendToServer(new OpenGachaHistoryPacket(menu.pos()));
    }

    private void openRates() {
        stopChargeAnimation();
        PigBinNetwork.channel.sendToServer(new OpenGachaRatesPacket(menu.pos()));
    }

    private void stopChargeAnimation() {
        animationStage = STAGE_NONE;
        chargeParticles.clear();
    }

    private void updateRollButtons() {
        if (singleButton != null) {
            singleButton.setMessage(rollLabel("screen.starfantasy_pigworld.big_pig_bin.gacha_single", gachaCost(1)));
            singleButton.active = menu.balanceUnits() >= gachaCost(1);
        }
        if (tenButton != null) {
            tenButton.setMessage(rollLabel("screen.starfantasy_pigworld.big_pig_bin.gacha_ten", gachaCost(10)));
            tenButton.active = menu.balanceUnits() >= gachaCost(10);
        }
    }

    private Component rollLabel(String key, long cost) {
        return Component.empty()
                .append(Component.translatable(key))
                .append(Component.literal(" (-" + PigBinConfig.formatMoney(cost) + ")").withStyle(ChatFormatting.GOLD));
    }

    private long gachaCost(int rolls) {
        return SyncedPigBinConfig.gachaSingleCost() * rolls;
    }

    private void tickAnimation() {
        if (animationStage == STAGE_NONE || results.isEmpty()) {
            return;
        }
        if (animationStage == STAGE_CHARGE) {
            playChargeSound(animationTick);
            spawnChargeParticles(animationTick);
            pruneChargeParticles(animationTick);
            animationTick++;
            if (animationTick >= chargeTotalTicks()) {
                startReveal();
            }
            return;
        }

        if (animationStage == STAGE_REVEAL) {
            if (results.size() == 1) {
                if (revealCount == 0) {
                    revealTicks[0] = animationTick;
                    revealCount = 1;
                    playRevealTierSound(results.get(0).rarity());
                }
                animationTick++;
                return;
            }
            if (animationTick % 10 == 0 && revealCount < results.size()) {
                revealTicks[revealCount] = animationTick;
                playRevealTierSound(results.get(revealCount).rarity());
                revealCount++;
            }
            animationTick++;
        }
    }

    private void playChargeSound(int tick) {
        if (tick == START_FRAME_TICKS) {
            int firstRarity = chargeUpgradeReveal ? chargeDisplayRarity : chargeActualRarity;
            playTierSound(firstRarity >= 4 ? 4 : 3);
        }
        if (chargeUpgradeReveal && tick == FAKE_CARD_HOLD_END_TICK) {
            playTierSound(4);
        }
    }

    private void spawnChargeParticles(int tick) {
        int rarity = chargeParticleRarityAt(tick);
        if (rarity <= 0) {
            return;
        }
        int particleCount = 3;
        for (int i = 0; i < particleCount; i++) {
            double angle = animationRandom.nextDouble() * Math.PI * 2.0D;
            int size = 1 + animationRandom.nextInt(3);
            float speed = PARTICLE_MIN_SPEED + animationRandom.nextFloat() * (PARTICLE_MAX_SPEED - PARTICLE_MIN_SPEED);
            float startRadius = animationRandom.nextFloat() * 5.0F;
            chargeParticles.add(new GachaParticle(rarity, tick, angle, speed, size, startRadius));
        }
    }

    private int chargeParticleRarityAt(int tick) {
        if (tick < START_FRAME_TICKS || tick >= chargeTotalTicks()) {
            return 0;
        }
        if (!chargeUpgradeReveal) {
            return chargeActualRarity;
        }
        if (tick < FAKE_CARD_HOLD_END_TICK) {
            return chargeDisplayRarity;
        }
        if (tick >= SPIN_END_TICK) {
            return chargeActualRarity;
        }
        return 0;
    }

    private int chargeTotalTicks() {
        return chargeUpgradeReveal ? UPGRADE_CHARGE_TICKS : NORMAL_CHARGE_TICKS;
    }

    private void pruneChargeParticles(int tick) {
        chargeParticles.removeIf(particle -> tick - particle.spawnTick > PARTICLE_LIFETIME_TICKS);
    }

    private void startReveal() {
        animationStage = STAGE_REVEAL;
        animationTick = 0;
        revealCount = 0;
        chargeParticles.clear();
        revealTicks = new int[results.size()];
        for (int i = 0; i < revealTicks.length; i++) {
            revealTicks[i] = -1;
        }
    }

    private void skipAnimation() {
        if (animationStage == STAGE_CHARGE) {
            startReveal();
            chargeParticles.clear();
            return;
        }
        if (animationStage == STAGE_REVEAL && revealCount < results.size()) {
            int highestRemaining = 1;
            for (int i = revealCount; i < results.size(); i++) {
                highestRemaining = Math.max(highestRemaining, results.get(i).rarity());
                revealTicks[i] = animationTick;
            }
            revealCount = results.size();
            playRevealTierSound(highestRemaining);
        }
    }

    private boolean isActionButtonClick(double mouseX, double mouseY) {
        return isButtonClick(historyButton, mouseX, mouseY)
                || isButtonClick(ratesButton, mouseX, mouseY)
                || isButtonClick(backButton, mouseX, mouseY)
                || isButtonClick(singleButton, mouseX, mouseY)
                || isButtonClick(tenButton, mouseX, mouseY);
    }

    private boolean isButtonClick(TexturedButton button, double mouseX, double mouseY) {
        return button != null && button.visible && button.active && button.isMouseOver(mouseX, mouseY);
    }

    private void renderAnimation(GuiGraphics guiGraphics, float partialTick) {
        if (animationStage == STAGE_NONE || results.isEmpty()) {
            return;
        }
        if (animationStage == STAGE_CHARGE) {
            renderCharge(guiGraphics, partialTick);
        } else {
            renderReveal(guiGraphics);
        }
    }

    private void renderCharge(GuiGraphics guiGraphics, float partialTick) {
        int tick = Math.min(animationTick, chargeTotalTicks() - 1);
        int centerX = leftPos + EFFECT_CENTER_X;
        int centerY = topPos + EFFECT_CENTER_Y;
        if (tick < START_FRAME_TICKS) {
            renderGachaTexture(guiGraphics, GACHA_START_FRAMES[tick], 256, centerX, centerY, 1.0F);
            return;
        }

        if (!chargeUpgradeReveal) {
            if (tick < CARD_POP_END_TICK) {
                renderGachaTexture(guiGraphics, GACHA_CARDS[chargeActualRarity], 256, centerX, centerY, cardPopScale(tick));
            } else {
                renderChargeCardPhase(guiGraphics, partialTick, tick, chargeActualRarity, chargeActualRarity, 1.0F);
            }
            return;
        }

        if (tick < CARD_POP_END_TICK) {
            renderGachaTexture(guiGraphics, GACHA_CARDS[chargeDisplayRarity], 256, centerX, centerY, cardPopScale(tick));
            return;
        }
        if (tick < FAKE_CARD_HOLD_END_TICK) {
            renderChargeCardPhase(guiGraphics, partialTick, tick, chargeDisplayRarity, chargeDisplayRarity, 1.0F);
            return;
        }
        if (tick < SPIN_END_TICK) {
            int spinFrame = tick - FAKE_CARD_HOLD_END_TICK;
            renderGachaTexture(guiGraphics, GACHA_SPIN_FRAMES[chargeDisplayRarity][spinFrame], 256, centerX, centerY, 1.0F);
            return;
        }

        renderChargeCardPhase(guiGraphics, partialTick, tick, chargeActualRarity, chargeActualRarity, finalCardScale(tick));
    }

    private void renderChargeCardPhase(GuiGraphics guiGraphics, float partialTick, int tick, int cardRarity, int particleRarity, float cardScale) {
        int centerX = leftPos + EFFECT_CENTER_X;
        int centerY = topPos + EFFECT_CENTER_Y;
        if (cardRarity == 4) {
            int beamFrame = Math.floorMod(tick - CARD_POP_END_TICK, GACHA_BEAM_FRAMES.length);
            renderGachaTexture(guiGraphics, GACHA_BEAM_FRAMES[beamFrame], 480, centerX, centerY, 1.0F);
        }
        renderChargeParticles(guiGraphics, tick, partialTick, particleRarity, centerX, centerY);
        renderGachaTexture(guiGraphics, GACHA_CARDS[cardRarity], 256, centerX, centerY, cardScale);
    }

    private float cardPopScale(int tick) {
        int age = Math.max(0, tick - START_FRAME_TICKS);
        if (age >= CARD_POP_TICKS - 1) {
            return 1.0F;
        }
        return 0.5F + age * (0.5F / (CARD_POP_TICKS - 1));
    }

    private float finalCardScale(int tick) {
        int age = Math.max(0, tick - SPIN_END_TICK);
        return switch (age) {
            case 0 -> 1.3F;
            case 1 -> 1.2F;
            case 2 -> 1.1F;
            default -> 1.0F;
        };
    }

    private void renderChargeParticles(GuiGraphics guiGraphics, int tick, float partialTick, int rarity, int centerX, int centerY) {
        ResourceLocation texture = GACHA_BALLS[rarity];
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (GachaParticle particle : chargeParticles) {
            if (particle.rarity != rarity) {
                continue;
            }
            float age = Math.max(0.0F, tick - particle.spawnTick + partialTick);
            if (age > PARTICLE_LIFETIME_TICKS) {
                continue;
            }
            float alpha = particleAlpha(age);
            float distance = particle.startRadius + age * particle.speed;
            int size = GACHA_BALL_TEXTURE_SIZE * particle.size;
            int x = Math.round(centerX + (float) Math.cos(particle.angle) * distance - size / 2.0F);
            int y = Math.round(centerY + (float) Math.sin(particle.angle) * distance - size / 2.0F);
            guiGraphics.setColor(1.0F, 1.0F, 1.0F, alpha);
            guiGraphics.blit(texture, x, y, size, size, 0.0F, 0.0F, GACHA_BALL_TEXTURE_SIZE, GACHA_BALL_TEXTURE_SIZE,
                    GACHA_BALL_TEXTURE_SIZE, GACHA_BALL_TEXTURE_SIZE);
        }
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private float particleAlpha(float age) {
        int fadeStart = PARTICLE_LIFETIME_TICKS - PARTICLE_FADE_TICKS;
        if (age <= fadeStart) {
            return 1.0F;
        }
        return Math.max(0.0F, 1.0F - (age - fadeStart) / PARTICLE_FADE_TICKS);
    }

    private void renderGachaTexture(GuiGraphics guiGraphics, ResourceLocation texture, int textureSize, int centerX, int centerY, float scale) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(centerX, centerY, 0.0F);
        guiGraphics.pose().scale(scale, scale, 1.0F);
        int halfSize = GACHA_CANVAS_SIZE / 2;
        guiGraphics.blit(texture, -halfSize, -halfSize, GACHA_CANVAS_SIZE, GACHA_CANVAS_SIZE, 0.0F, 0.0F,
                textureSize, textureSize, textureSize, textureSize);
        guiGraphics.pose().popPose();
    }

    private void renderReveal(GuiGraphics guiGraphics) {
        if (results.size() == 1) {
            renderSingleResult(guiGraphics, results.get(0), animationTick);
            return;
        }
        for (int i = 0; i < Math.min(revealCount, results.size()); i++) {
            renderResultItem(guiGraphics, results.get(i), resultX(i), resultY(i), resultAge(i), RESULT_SCALE);
        }
    }

    // Hit boxes follow each revealed prize as it scales into view.
    ItemStack hoveredResult(double mouseX, double mouseY) {
        if (animationStage != STAGE_REVEAL || results.isEmpty()) return ItemStack.EMPTY;
        int visible = results.size() == 1 ? 1 : Math.min(revealCount, results.size());
        for (int i = visible - 1; i >= 0; i--) {
            float halfSize = 8 * RESULT_SCALE * resultPop(resultAge(i));
            if (mouseX >= resultX(i) - halfSize && mouseX < resultX(i) + halfSize
                    && mouseY >= resultY(i) - halfSize && mouseY < resultY(i) + halfSize) {
                return results.get(i).createStack();
            }
        }
        return ItemStack.EMPTY;
    }

    private int resultX(int index) { return leftPos + (results.size() == 1 ? EFFECT_CENTER_X : 80 + index % 5 * 38); }
    private int resultY(int index) { return topPos + (results.size() == 1 ? EFFECT_CENTER_Y : 77 + index / 5 * 38); }
    private int resultAge(int index) {
        if (results.size() == 1) return animationTick;
        int startTick = revealTicks.length > index ? revealTicks[index] : animationTick;
        return Math.max(0, animationTick - startTick);
    }

    private static float resultPop(int age) {
        return age < 5 ? 1.0F + (5 - age) * 0.18F : (age < 12 ? 1.0F - (12 - age) * 0.025F : 1.0F);
    }

    private void renderSingleResult(GuiGraphics guiGraphics, GachaRollResult result, int age) {
        renderResultItem(guiGraphics, result, leftPos + EFFECT_CENTER_X, topPos + EFFECT_CENTER_Y, age, RESULT_SCALE);
    }

    private void renderResultItem(GuiGraphics guiGraphics, GachaRollResult result, int centerX, int centerY, int age, float baseScale) {
        float pop = resultPop(age);
        int frame = Math.min(3, Math.max(0, age / 2));
        setTierColor(guiGraphics, result.rarity(), 0.85F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(centerX, centerY, 0.0F);
        guiGraphics.pose().scale(baseScale, baseScale, 1.0F);
        guiGraphics.blit(BURST, -BURST_DISPLAY_SIZE / 2, -BURST_DISPLAY_SIZE / 2, BURST_DISPLAY_SIZE, BURST_DISPLAY_SIZE,
                frame * BURST_FRAME_SIZE, 0.0F, BURST_FRAME_SIZE, BURST_FRAME_SIZE, BURST_FRAME_SIZE * BURST_FRAME_COUNT, BURST_FRAME_SIZE);
        guiGraphics.pose().popPose();
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);

        ItemStack stack = result.createStack();
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(centerX, centerY, 100.0F);
        guiGraphics.pose().scale(baseScale * pop, baseScale * pop, 1.0F);
        guiGraphics.renderItem(stack, -8, -8);
        guiGraphics.renderItemDecorations(font, stack, -8, -8);
        guiGraphics.pose().popPose();
    }

    private void setTierColor(GuiGraphics guiGraphics, int rarity, float alpha) {
        int color = tierColor(rarity);
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        guiGraphics.setColor(r, g, b, alpha);
    }

    private int tierColor(int rarity) {
        return switch (Math.max(1, Math.min(4, rarity))) {
            case 2 -> 0x66CCFF;
            case 3 -> 0xB266FF;
            case 4 -> 0xFFB347;
            default -> 0x55FF55;
        };
    }

    private void playBuySound() {
        if (minecraft == null || minecraft.player == null) {
            return;
        }
        minecraft.player.playSound(PigBinRegistry.BUY.get(), 0.8F, 1.0F);
    }

    private void playTierSound(int rarity) {
        if (minecraft == null || minecraft.player == null) {
            return;
        }
        minecraft.player.playSound(PigBinRegistry.gachaTierSound(rarity).get(), 0.75F, 1.0F);
    }

    private void playRevealTierSound(int rarity) {
        int soundRarity = switch (Math.max(1, Math.min(4, rarity))) {
            case 3 -> 2;
            case 4 -> 4;
            default -> 1;
        };
        playTierSound(soundRarity);
    }

    private static ResourceLocation gachaTexture(String name) {
        return new ResourceLocation(PigBinModule.MOD_ID, "textures/gui/gacha/" + name + ".png");
    }

    private static ResourceLocation[] numberedGachaFrames(String prefix, int count) {
        ResourceLocation[] textures = new ResourceLocation[count];
        for (int i = 0; i < count; i++) {
            textures[i] = gachaTexture(prefix + twoDigits(i + 1));
        }
        return textures;
    }

    private static ResourceLocation[] rarityGachaTextures(String prefix, int count) {
        ResourceLocation[] textures = new ResourceLocation[count + 1];
        for (int rarity = 1; rarity <= count; rarity++) {
            textures[rarity] = gachaTexture(prefix + rarity);
        }
        return textures;
    }

    private static ResourceLocation[][] spinGachaFrames() {
        ResourceLocation[][] textures = new ResourceLocation[4][];
        textures[0] = new ResourceLocation[0];
        for (int rarity = 1; rarity <= 3; rarity++) {
            textures[rarity] = numberedGachaFrames("gacha_spin_" + rarity + "_", 8);
        }
        return textures;
    }

    private static String twoDigits(int value) {
        return value < 10 ? "0" + value : Integer.toString(value);
    }

    private static final class GachaParticle {
        private final int rarity;
        private final int spawnTick;
        private final double angle;
        private final float speed;
        private final int size;
        private final float startRadius;

        private GachaParticle(int rarity, int spawnTick, double angle, float speed, int size, float startRadius) {
            this.rarity = rarity;
            this.spawnTick = spawnTick;
            this.angle = angle;
            this.speed = speed;
            this.size = size;
            this.startRadius = startRadius;
        }
    }
}
