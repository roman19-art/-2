package com.example.realcold.client;

import com.example.realcold.ColdConfig;
import com.example.realcold.ColdModel;
import com.example.realcold.RealCold;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Иней и тёмные края экрана, две полоски (холод над едой, защита над бронёй) и значки обмороженных зон. */
@Mod.EventBusSubscriber(modid = RealCold.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ColdHud {
    private static final ResourceLocation FROST = new ResourceLocation("textures/misc/powder_snow_outline.png");
    private static final ResourceLocation ICONS = new ResourceLocation(RealCold.MODID, "textures/gui/frostbite.png");
    private static final int WIDTH = 81; // ширина ряда сердец и еды
    private static final int ICON = 10;  // значок зоны; в атласе 30x10 три значка: голова, руки, ступни
    /** Цвет значка по стадии: озноб, поверхностное, глубокое. */
    private static final float[][] TINT = {{0.75F, 0.92F, 1.0F}, {0.55F, 0.65F, 1.0F}, {0.65F, 0.30F, 0.90F}};

    private ColdHud() { }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.FROSTBITE.id(), "frost", ColdHud::frost);
        event.registerAbove(VanillaGuiOverlay.ARMOR_LEVEL.id(), "protection_bar", ColdHud::protectionBar);
        event.registerAbove(VanillaGuiOverlay.AIR_LEVEL.id(), "cold_bar", ColdHud::coldBar);
    }

    private static void frost(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        if (ColdConfig.OVERLAY.get()) rime(gui, graphics, partialTick, width, height);
        if (ColdConfig.VIGNETTE.get()) vignette(graphics, width, height, ClientColdState.zone(ColdModel.Zone.HEAD.ordinal()));
    }

    /** Ванильная обводка рыхлого снега: плавно проступает и густеет вместе со шкалой. */
    private static void rime(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        float cold = ClientColdState.cold(partialTick);
        float start = ColdConfig.OVERLAY_START.get().floatValue();
        float x = Mth.clamp((cold - start) / (100 - start), 0, 1);
        if (x <= 0) return;
        float alpha = x * x * (3 - 2 * x) * ColdConfig.OVERLAY_ALPHA.get().floatValue();
        if (cold > 90) {
            alpha *= 0.92F + 0.08F * Mth.sin((gui.getGuiTicks() + partialTick) * 0.15F); // «дыхание»
        }
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, alpha);
        graphics.blit(FROST, 0, 0, -90, 0.0F, 0.0F, width, height, width, height);
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    /** «Туннельное зрение» при обмороженной голове: края темнеют с 40%, к 90% почти чёрные. */
    private static void vignette(GuiGraphics graphics, int width, int height, float head) {
        float strength = Mth.clamp((head - 40) / 50, 0, 1);
        if (strength <= 0) return;
        final int steps = 24;
        float stepX = width * 0.28F / steps;
        float stepY = height * 0.28F / steps;
        for (int i = 0; i < steps; i++) {
            float fade = 1 - i / (float) steps;
            int color = (Math.round(255 * 0.85F * strength * fade * fade) << 24) | 0x050A14;
            int x0 = Math.round(i * stepX);
            int x1 = Math.round((i + 1) * stepX);
            int y0 = Math.round(i * stepY);
            int y1 = Math.round((i + 1) * stepY);
            graphics.fill(x0, y0, width - x0, y1, color);                   // верх
            graphics.fill(x0, height - y1, width - x0, height - y0, color); // низ
            graphics.fill(x0, y1, x1, height - y1, color);                  // лево
            graphics.fill(width - x1, y1, width - x0, height - y1, color);  // право
        }
    }

    private static void coldBar(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        if (!visible(gui)) return;
        float cold = ClientColdState.cold(partialTick) / 100F;
        int border = ClientColdState.nearHeat() ? 0xFFFF9A3C : 0xFF101820; // оранжевая рамка: рядом тепло
        int fill = cold < 0.75F ? 0xFF7EC8FF : 0xFFE8F6FF;
        bar(graphics, width / 2 + 10, height - gui.rightHeight, cold, border, fill);
        gui.rightHeight += 10;
        icons(gui, graphics, width, height);
    }

    /** Значки обмороженных зон над полоской холода; под значком тонкая полоска уровня. */
    private static void icons(ForgeGui gui, GuiGraphics graphics, int width, int height) {
        boolean any = false;
        for (int zone = 0; zone < ClientColdState.ZONES; zone++) any |= ClientColdState.stage(zone) > 0;
        if (!any) return;
        int y = height - gui.rightHeight;
        float pulse = 0.75F + 0.25F * Mth.sin(gui.getGuiTicks() * 0.3F);
        for (int zone = 0; zone < ClientColdState.ZONES; zone++) {
            int stage = ClientColdState.stage(zone);
            if (stage <= 0) continue;
            int x = width / 2 + 10 + zone * (ICON + 1);
            float[] tint = TINT[Math.min(stage, TINT.length) - 1];
            float k = stage >= 3 ? pulse : 1; // глубокое мигает
            graphics.setColor(tint[0] * k, tint[1] * k, tint[2] * k, 1);
            graphics.blit(ICONS, x, y, 0, (float) (zone * ICON), 0.0F, ICON, ICON, ICON * ClientColdState.ZONES, ICON);
            graphics.setColor(1, 1, 1, 1);
            int filled = Math.round((ICON - 2) * Mth.clamp(ClientColdState.zone(zone) / 100F, 0, 1));
            graphics.fill(x + 1, y + ICON, x + 1 + filled, y + ICON + 1, 0xFFE8F6FF);
        }
        gui.rightHeight += ICON + 2;
    }

    private static void protectionBar(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        float protection = ClientColdState.protection();
        if (!visible(gui) || protection <= 0) return;
        bar(graphics, width / 2 - 91, height - gui.leftHeight, protection, 0xFF101820, 0xFFC8925A);
        gui.leftHeight += 10;
    }

    private static boolean visible(ForgeGui gui) {
        return ColdConfig.HUD.get() && !Minecraft.getInstance().options.hideGui && gui.shouldDrawSurvivalElements();
    }

    private static void bar(GuiGraphics graphics, int x, int y, float part, int border, int fill) {
        graphics.fill(x, y, x + WIDTH, y + 7, border);
        graphics.fill(x + 1, y + 1, x + WIDTH - 1, y + 6, 0xFF26313D);
        graphics.fill(x + 1, y + 1, x + 1 + Math.round((WIDTH - 2) * Mth.clamp(part, 0, 1)), y + 6, fill);
    }
}
