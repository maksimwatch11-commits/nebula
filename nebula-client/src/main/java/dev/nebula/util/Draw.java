package dev.nebula.util;

import dev.nebula.modules.Interface;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Small 2D drawing toolkit on top of DrawContext (rounded rects, gradients, glow, text). */
public final class Draw {
    private Draw() {}

    public static int radius() {
        return (int) Interface.I.radius.value;
    }

    public static int alpha(int argb, float a) {
        int al = Math.round((argb >>> 24) * Ease.clamp(a));
        return (al << 24) | (argb & 0xFFFFFF);
    }

    public static int lerp(int a, int b, float t) {
        t = Ease.clamp(t);
        int aa = a >>> 24, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = b >>> 24, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return ((int) (aa + (ba - aa) * t) << 24)
                | ((int) (ar + (br - ar) * t) << 16)
                | ((int) (ag + (bg - ag) * t) << 8)
                | (int) (ab + (bb - ab) * t);
    }

    public static void rrect(DrawContext c, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) {
            c.fill(x, y, x + w, y + h, color);
            return;
        }
        c.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * (double) r - dy * dy));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            c.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
    }

    public static void hGrad(DrawContext c, int x, int y, int w, int h, int c1, int c2) {
        if (w <= 0 || h <= 0) return;
        for (int i = 0; i < w; i += 2) {
            float t = w <= 1 ? 0f : i / (float) (w - 1);
            c.fill(x + i, y, x + Math.min(w, i + 2), y + h, lerp(c1, c2, t));
        }
    }

    /** Glass-like HUD panel with a soft shadow and an accent line on top. */
    public static void panel(DrawContext c, int x, int y, int w, int h, float a) {
        int r = radius();
        float op = (float) Interface.I.opacity.value * a;
        rrect(c, x - 1, y - 1, w + 2, h + 2, r + 1, alpha(0xFF000000, 0.28f * a));
        rrect(c, x, y, w, h, r, alpha(Theme.BG, op));
        hGrad(c, x + r, y, Math.max(1, w - 2 * r), 1, alpha(Theme.accent(), a), alpha(Theme.accent2(), a));
    }

    public static int width(String s) {
        return MinecraftClient.getInstance().textRenderer.getWidth(s);
    }

    public static void text(DrawContext c, String s, int x, int y, int color) {
        if ((color >>> 24) < 12) return; // very low alpha would be treated as opaque by the font renderer
        c.drawText(MinecraftClient.getInstance().textRenderer, s, x, y, color, Interface.I.shadow.value);
    }

    public static void textRight(DrawContext c, String s, int right, int y, int color) {
        text(c, s, right - width(s), y, color);
    }

    public static void textCenter(DrawContext c, String s, int cx, int y, int color) {
        text(c, s, cx - width(s) / 2, y, color);
    }

    public static void gradText(DrawContext c, String s, int x, int y, int c1, int c2, float a) {
        int cx = x;
        int n = s.length();
        for (int i = 0; i < n; i++) {
            String ch = String.valueOf(s.charAt(i));
            float t = n <= 1 ? 0f : i / (float) (n - 1);
            text(c, ch, cx, y, alpha(lerp(c1, c2, t), a));
            cx += width(ch);
        }
    }

    /** Soft coloured glow along all four screen edges. */
    public static void edgeGlow(DrawContext c, int w, int h, int thickness, int color, float a) {
        int solid = alpha(color, a);
        int clear = alpha(color, 0f);
        c.fillGradient(0, 0, w, thickness, solid, clear);
        c.fillGradient(0, h - thickness, w, h, clear, solid);
        hGrad(c, 0, thickness, thickness, h - 2 * thickness, solid, clear);
        hGrad(c, w - thickness, thickness, thickness, h - 2 * thickness, clear, solid);
    }
}
