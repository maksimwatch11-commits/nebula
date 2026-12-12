package dev.nebula.ui;

import dev.nebula.util.Draw;
import dev.nebula.util.Ease;
import dev.nebula.util.Theme;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

/** Slide-in toasts shown when a module is toggled. */
public final class Notifications {
    private Notifications() {}

    private record Toast(String name, boolean on, long born) {}

    private static final long LIFE = 2200, IN = 380, OUT = 320;
    private static final List<Toast> LIST = new ArrayList<>();

    public static void push(String name, boolean on) {
        LIST.removeIf(t -> t.name.equals(name));
        LIST.add(new Toast(name, on, System.currentTimeMillis()));
        if (LIST.size() > 5) LIST.remove(0);
    }

    public static void render(DrawContext c, int sw, int sh) {
        long now = System.currentTimeMillis();
        LIST.removeIf(t -> now - t.born > LIFE);
        int i = 0;
        for (Toast t : LIST) {
            long age = now - t.born;
            float in = Ease.outBack(Math.min(1f, age / (float) IN));
            float out = age > LIFE - OUT ? Ease.inOutCubic((age - (LIFE - OUT)) / (float) OUT) : 0f;
            String msg = t.on ? "enabled" : "disabled";
            int w = 28 + Draw.width(t.name) + 6 + Draw.width(msg) + 10, h = 24;
            float a = 1f - out;
            int x = sw - 10 - w + Math.round(((1f - in) + out) * (w + 20));
            int y = sh / 2 + 24 + i * (h + 6);
            Draw.panel(c, x, y, w, h, a);
            Draw.rrect(c, x + 10, y + h / 2 - 3, 6, 6, 3, Draw.alpha(t.on ? 0xFF34D399 : 0xFFF87171, a));
            Draw.text(c, t.name, x + 24, y + 8, Draw.alpha(Theme.TEXT, a));
            Draw.text(c, msg, x + 30 + Draw.width(t.name), y + 8, Draw.alpha(Theme.MUTED, a));
            int bw = Math.round((w - 12) * (1f - age / (float) LIFE));
            c.fill(x + 6, y + h - 3, x + 6 + bw, y + h - 2, Draw.alpha(Theme.accent(), a * 0.8f));
            i++;
        }
    }
}
