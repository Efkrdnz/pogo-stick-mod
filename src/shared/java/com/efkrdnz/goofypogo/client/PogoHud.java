package com.efkrdnz.goofypogo.client;

import com.efkrdnz.goofypogo.PogoConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** Lean bubble, charge bar, combo counter and the shouty popups. Drawn with GuiGraphics only. */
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

        // Lean bubble: a box with the crash zone outside the yellow ring. The dot is the top of the stick.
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
        double crash = PogoConfig.get().crashAngle;
        double danger = Math.hypot(t[0], t[1]) / crash;
        int dx = (int) Math.round(Mth.clamp(t[0] / crash, -1.25, 1.25) * safe);
        int dy = (int) Math.round(Mth.clamp(-t[1] / crash, -1.25, 1.25) * safe);
        int dot = danger < 0.6 ? 0xFF55FF55 : danger < 0.9 ? 0xFFFFDD33 : 0xFFFF3333;
        if (danger >= 0.9 && (age / 2) % 2 == 0) dot = 0xFFFFFFFF;
        g.fill(cx + dx - 2, cy + dy - 2, cx + dx + 2, cy + dy + 2, dot);
        if (PogoPhysics.dizzy()) g.drawCenteredString(font, "@_@", cx, cy - r - 10, 0xFFFF88FF);

        // Charge bar, left of the hotbar.
        int bx = w / 2 - 91 - 12;
        int barH = 30;
        int by = h - 3 - barH;
        float charge = PogoPhysics.chargeFraction();
        g.fill(bx - 1, by - 1, bx + 6, by + barH + 1, 0xAA000000);
        int filled = (int) (barH * charge);
        int chargeColor = charge >= 1f ? ((age / 2) % 2 == 0 ? 0xFFFFFFFF : 0xFFFF55FF) : 0xFF33CCFF;
        if (filled > 0) g.fill(bx, by + barH - filled, bx + 5, by + barH, chargeColor);

        // Combo and height, above the hotbar on the right.
        int combo = PogoPhysics.combo();
        if (combo > 1) {
            int hue = (age * 12) % 360;
            String txt = "x" + combo + (combo >= 50 ? " BOINGS!!!" : combo >= 10 ? " BOINGS!" : " boings");
            g.drawString(font, txt, cx - r - 1, cy - r - 12 - (PogoPhysics.dizzy() ? 10 : 0), 0xFF000000 | hsv(hue), true);
        }
        String height = String.format("%.1fm", PogoPhysics.peakHeight());
        g.drawString(font, height, bx - font.width(height) - 3, h - 11, 0xFFDDDDDD, true);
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
