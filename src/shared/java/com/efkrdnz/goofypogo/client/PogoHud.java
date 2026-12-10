package com.efkrdnz.goofypogo.client;

import com.efkrdnz.goofypogo.PogoConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Lean bubble, the pogo bar (in place of the XP bar), combo counter and the shouty popups. Drawn with GuiGraphics only. */
public final class PogoHud {
    private static String popupText;
    private static int popupColor;
    private static int popupTicks;
    private static final int POPUP_LIFE = 30;
    private static int age;
    private static String freshPopup;

    private PogoHud() {}

    public static void popup(String text, int color) {
        popupText = text;
        popupColor = color;
        popupTicks = POPUP_LIFE;
        freshPopup = text;
    }

    /** The most recent popup text, or null. Used by the dev playtest log. */
    public static String takePopup() {
        String t = freshPopup;
        freshPopup = null;
        return t;
    }

    static void tick() {
        age++;
        if (popupTicks > 0) popupTicks--;
    }

    public static void render(GuiGraphics g, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (!PogoConfig.get().hud || mc.player == null || mc.options.hideGui) return;
        Font font = mc.font;
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();

        if (popupTicks > 0 && popupText != null) {
            float life = (popupTicks - partial) / POPUP_LIFE;
            int alpha = Mth.clamp((int) (Math.min(1f, life * 3f) * 255), 16, 255);
            int wobble = (int) Math.round(Math.sin((age + partial) * 0.9) * 2);
            int y = h / 2 + 18 - (int) ((1f - life) * 14);
            g.drawCenteredString(font, popupText, w / 2 + wobble, y, (alpha << 24) | (popupColor & 0xFFFFFF));
        }

        if (!PogoPhysics.isActive()) return;

        if (PogoConfig.get().leanOverlay) renderLeanOverlay(g, font, w, h, partial, mc);
        renderPogoBar(g, font, w, h);
    }

    /** Lean bubble and combo, right of the hotbar. The dot is the top of the stick. */
    private static void renderLeanOverlay(GuiGraphics g, Font font, int w, int h, float partial, Minecraft mc) {
        int size = 34;
        int cx = w / 2 + 91 + 8 + size / 2 + 4;
        int cy = h - size / 2 - 3;
        int r = size / 2;
        g.fill(cx - r - 1, cy - r - 1, cx + r + 1, cy + r + 1, 0xAA000000);
        g.fill(cx - r, cy - r, cx + r, cy + r, 0x66FF3333);
        int safe = (int) (r * 0.8);
        g.fill(cx - safe, cy - safe, cx + safe, cy + safe, 0x8822AA22);
        g.fill(cx - 1, cy - safe, cx, cy + safe, 0x44FFFFFF);
        g.fill(cx - safe, cy - 1, cx + safe, cy, 0x44FFFFFF);

        double[] t = PogoPhysics.viewTilt(partial, mc.player.getViewYRot(partial));
        double crash = PogoConfig.get().maxTilt;
        double danger = Math.hypot(t[0], t[1]) / crash;
        int dx = (int) Math.round(Mth.clamp(t[0] / crash, -1.25, 1.25) * safe);
        int dy = (int) Math.round(Mth.clamp(-t[1] / crash, -1.25, 1.25) * safe);
        int dot = danger < 0.6 ? 0xFF55FF55 : danger < 0.9 ? 0xFFFFDD33 : 0xFFFF3333;
        if (danger >= 0.9 && (age / 2) % 2 == 0) dot = 0xFFFFFFFF;
        g.fill(cx + dx - 2, cy + dy - 2, cx + dx + 2, cy + dy + 2, dot);

        int combo = PogoPhysics.combo();
        if (combo > 1) {
            int hue = (age * 12) % 360;
            String txt = "x" + combo + (combo >= 50 ? " BOINGS!!!" : combo >= 10 ? " BOINGS!" : " boings");
            g.drawString(font, txt, cx - r - 1, cy - r - 12, 0xFF000000 | hsv(hue), true);
        }
    }

    /** True while the pogo bar replaces the experience bar. */
    public static boolean hidesXpBar() {
        Minecraft mc = Minecraft.getInstance();
        return PogoConfig.get().hud && mc.player != null && PogoPhysics.isActive();
    }

    // The pogo bar, drawn where the experience bar goes: pink charge while you squash the spring, and a
    // dim bar showing how hard your last bounce was otherwise. The number above it is your peak height.
    private static final int BAR_EDGE = 0xFF2A0A24, BAR_BACK = 0xFF4A1640, BAR_NOTCH = 0xFF2A0A24;
    private static final int CHARGE_TOP = 0xFFFF9BE6, CHARGE = 0xFFFF3DB8, LAST_BOUNCE = 0xFF9B3E8A, HEIGHT_TEXT = 0xFFFF6FD0;

    private static void renderPogoBar(GuiGraphics g, Font font, int w, int h) {
        int x0 = w / 2 - 91, y0 = h - 29, width = 182;
        g.fill(x0, y0, x0 + width, y0 + 5, BAR_EDGE);
        g.fill(x0 + 1, y0 + 1, x0 + width - 1, y0 + 4, BAR_BACK);

        int fill;
        int color, top;
        if (PogoPhysics.isCompressing()) {
            float charge = PogoPhysics.chargeFraction();
            fill = Math.round((width - 2) * charge);
            boolean flash = charge >= 1f && (age / 2) % 2 == 0;
            color = flash ? 0xFFFFFFFF : CHARGE;
            top = flash ? 0xFFFFFFFF : CHARGE_TOP;
        } else {
            fill = (int) Math.round((width - 2) * Mth.clamp(PogoPhysics.lastLaunchPower() / PogoConfig.get().maxBounce, 0, 1));
            color = top = LAST_BOUNCE;
        }
        if (fill > 0) {
            g.fill(x0 + 1, y0 + 1, x0 + 1 + fill, y0 + 4, color);
            g.fill(x0 + 1, y0 + 1, x0 + 1 + fill, y0 + 2, top);
        }
        for (int i = 1; i < 10; i++) {
            int nx = x0 + i * width / 10;
            g.fill(nx, y0 + 1, nx + 1, y0 + 4, BAR_NOTCH);
        }

        double peak = PogoPhysics.peakHeight();
        if (peak >= 0.05) {
            String txt = String.format(java.util.Locale.ROOT, "%.1fm", peak);
            int tx = (w - font.width(txt)) / 2, ty = h - 35;
            // Outlined like the experience level.
            g.drawString(font, txt, tx + 1, ty, 0xFF000000, false);
            g.drawString(font, txt, tx - 1, ty, 0xFF000000, false);
            g.drawString(font, txt, tx, ty + 1, 0xFF000000, false);
            g.drawString(font, txt, tx, ty - 1, 0xFF000000, false);
            g.drawString(font, txt, tx, ty, HEIGHT_TEXT, false);
        }
    }

    /** Left click with a pogo: show or hide the lean overlay. Saved to the config. */
    public static void toggleLeanOverlay() {
        PogoConfig c = PogoConfig.get();
        c.leanOverlay = !c.leanOverlay;
        PogoConfig.save();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal("Lean overlay: " + (c.leanOverlay ? "§aON" : "§cOFF")), true);
        }
    }

    private static int hsv(int hue) {
        float hh = hue / 60f;
        int i = (int) hh % 6;
        float f = hh - (int) hh;
        int q = (int) (255 * (1 - f));
        int t = (int) (255 * f);
        switch (i) {
            case 0: return 0xFF0000 | (t << 8);
            case 1: return (q << 16) | 0xFF00;
            case 2: return 0xFF00 | t;
            case 3: return (q << 8) | 0xFF;
            case 4: return (t << 16) | 0xFF;
            default: return 0xFF0000 | q;
        }
    }
}
