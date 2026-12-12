package dev.nebula.ui;

import dev.nebula.Config;
import dev.nebula.modules.Interface;
import dev.nebula.modules.Module;
import dev.nebula.modules.Module.Category;
import dev.nebula.modules.Modules;
import dev.nebula.settings.Setting;
import dev.nebula.util.Anim;
import dev.nebula.util.Draw;
import dev.nebula.util.KeyNames;
import dev.nebula.util.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Random;

/**
 * Immediate-mode animated ClickGUI. Input is polled through GLFW so it does not depend on
 * Screen input method signatures. Left click: toggle / edit. Right click: expand settings.
 */
public final class ClickGui extends Screen {
    private static final int SIDE = 122, TOP = 44, HEADER = 32, GAP = 6;

    private final Anim open = new Anim(0, 11f);
    private final Anim pill = new Anim(0, 17f);
    private final Anim scrollA = new Anim(0, 18f);
    private final Anim[] catHover = new Anim[Category.values().length];
    private final boolean[] keysPrev = new boolean[350];
    private final float[][] parts = new float[48][5];

    private Category cat = Category.VISUAL;
    private float scrollTarget;
    private boolean prevL, prevR, prevKey = true;
    private Setting dragging;
    private Module binding;
    private long lastFrame = System.nanoTime();

    // per-frame state
    private float o;
    private int mx, my, cx, cw, ly, lh;
    private boolean cl, cr, down;

    public ClickGui() {
        super(Text.literal("Nebula"));
        open.set(1);
        for (int i = 0; i < catHover.length; i++) catHover[i] = new Anim(0, 16f);
        Random r = new Random();
        for (float[] p : parts) {
            p[0] = r.nextFloat();
            p[1] = r.nextFloat();
            p[2] = (r.nextFloat() - 0.5f) * 0.03f;
            p[3] = -(0.02f + r.nextFloat() * 0.05f);
            p[4] = r.nextFloat() * 6.28f;
        }
    }

    public boolean shouldPause() {
        return false;
    }

    public boolean shouldCloseOnEsc() {
        return binding == null;
    }

    public void removed() {
        Config.save();
    }

    public boolean mouseScrolled(double x, double y, double h, double v) {
        scrollTarget -= (float) v * 28f;
        return true;
    }

    // ------------------------------------------------------------------ helpers
    private int a(int color) {
        return Draw.alpha(color, o);
    }

    private int ax(int color, float k) {
        return Draw.alpha(color, o * k);
    }

    private boolean in(int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Hover test restricted to the scrolling list area. */
    private boolean hov(int x, int y, int w, int h) {
        return in(x, y, w, h) && my >= ly && my < ly + lh && mx >= cx && mx < cx + cw + 8;
    }

    private static boolean keyDown(long win, int k) {
        return GLFW.glfwGetKey(win, k) == GLFW.GLFW_PRESS;
    }

    private int settingsHeight(Module m) {
        int h = 6 + 22;
        for (Setting s : m.settings) h += s instanceof Setting.Num ? 30 : 22;
        return h;
    }

    // ------------------------------------------------------------------ render
    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long win = mc.getWindow().getHandle();
        mx = mouseX;
        my = mouseY;
        down = GLFW.glfwGetMouseButton(win, 0) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(win, 1) == GLFW.GLFW_PRESS;
        cl = down && !prevL;
        cr = r && !prevR;
        prevL = down;
        prevR = r;
        if (!down) dragging = null;

        int gk = Interface.I.key;
        boolean gdown = gk >= 0 && keyDown(win, gk);
        if (gdown && !prevKey && binding == null) {
            close();
            return;
        }
        prevKey = gdown;

        if (binding != null) pollBinding(win);

        o = Math.min(1f, open.get());
        int sw = width, sh = height;
        int W = Math.min(640, sw - 30), H = Math.min(390, sh - 30);
        int x = (sw - W) / 2, y = (sh - H) / 2 + Math.round((1f - o) * 16f);
        int R = Draw.radius() + 3;

        // background: dim, bottom glow, particles
        c.fill(0, 0, sw, sh, a(Draw.alpha(0xFF04040A, (float) Interface.I.dim.value)));
        c.fillGradient(0, sh - sh / 3, sw, sh, ax(Theme.accent(), 0f), ax(Theme.accent(), 0.14f));
        drawParticles(c, sw, sh);

        // window
        Draw.rrect(c, x - 3, y - 3, W + 6, H + 6, R + 3, ax(0xFF000000, 0.18f));
        Draw.rrect(c, x - 1, y - 1, W + 2, H + 2, R + 1, ax(0xFF000000, 0.35f));
        Draw.rrect(c, x, y, W, H, R, a(Theme.BG));
        Draw.hGrad(c, x + R, y, W - 2 * R, 1, a(Theme.accent()), a(Theme.accent2()));

        drawSidebar(c, x, y, H, R);

        // content
        cx = x + SIDE + 10;
        cw = W - SIDE - 24;
        ly = y + TOP;
        lh = H - TOP - 12;
        List<Module> mods = Modules.of(cat);
        int on = 0;
        for (Module m : mods) if (m.enabled && !m.alwaysOn) on++;
        Draw.text(c, cat.label, cx + 4, y + 15, a(Theme.TEXT));
        Draw.textRight(c, on + "/" + mods.size() + " enabled", cx + cw, y + 15, a(Theme.MUTED));
        c.fill(cx, y + 34, cx + cw, y + 35, ax(Theme.TRACK, 0.8f));

        int total = 0;
        for (Module m : mods) total += HEADER + Math.round(m.expand.get() * settingsHeight(m)) + GAP;
        total -= GAP;
        float max = Math.max(0, total - lh);
        scrollTarget = Math.max(0, Math.min(max, scrollTarget));
        scrollA.set(scrollTarget);
        float sc = scrollA.get();

        c.enableScissor(cx, ly, cx + cw, ly + lh);
        int cy = ly - Math.round(sc);
        for (Module m : mods) {
            float ex = m.expand.get();
            int ch = HEADER + Math.round(ex * settingsHeight(m));
            if (cy + ch > ly && cy < ly + lh) drawCard(c, m, cy, ch, ex);
            cy += ch + GAP;
        }
        c.disableScissor();

        if (max > 0) {
            int bh = Math.max(20, Math.round(lh * (lh / (float) total)));
            int by = ly + Math.round((sc / max) * (lh - bh));
            Draw.rrect(c, cx + cw + 4, by, 2, bh, 1, ax(Theme.accent(), 0.7f));
        }
    }

    // ------------------------------------------------------------------ sidebar
    private void drawSidebar(DrawContext c, int x, int y, int H, int R) {
        Draw.rrect(c, x + 6, y + 6, SIDE - 6, H - 12, R, a(0xFF12121C));
        Draw.gradText(c, "NEBULA", x + 18, y + 17, Theme.accent(), Theme.accent2(), o);
        Draw.text(c, "CLIENT  1.21.11", x + 18, y + 30, a(Theme.DIM));

        Category[] cats = Category.values();
        int top = y + 56;
        for (int i = 0; i < cats.length; i++) {
            if (cats[i] == cat) pill.set(i * 28);
        }
        int py = top + Math.round(pill.get());
        Draw.rrect(c, x + 14, py, SIDE - 22, 26, Math.max(3, Draw.radius() - 1), ax(Theme.accent(), 0.20f));
        Draw.rrect(c, x + 14, py + 6, 2, 14, 1, a(Theme.accent()));

        for (int i = 0; i < cats.length; i++) {
            int iy = top + i * 28;
            boolean h = in(x + 14, iy, SIDE - 22, 26);
            catHover[i].set(h ? 1 : 0);
            float hv = catHover[i].get();
            boolean sel = cats[i] == cat;
            int col = sel ? Theme.TEXT : Draw.lerp(Theme.MUTED, Theme.TEXT, hv);
            Draw.text(c, cats[i].label, x + 28 + Math.round(hv * 2f), iy + 9, a(col));
            Draw.textRight(c, String.valueOf(Modules.of(cats[i]).size()), x + SIDE - 18, iy + 9, a(Theme.DIM));
            if (h && cl && !sel) {
                cat = cats[i];
                scrollTarget = 0;
                dragging = null;
            }
        }

        String k = KeyNames.of(Interface.I.key);
        Draw.text(c, "[" + k + "] close", x + 18, y + H - 40, a(Theme.DIM));
        Draw.text(c, "LMB toggle", x + 18, y + H - 28, a(Theme.DIM));
        Draw.text(c, "RMB settings", x + 18, y + H - 18, a(Theme.DIM));
    }

    private void drawParticles(DrawContext c, int sw, int sh) {
        if (!Interface.I.particles.value) return;
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastFrame) / 1.0e9f);
        lastFrame = now;
        for (float[] p : parts) {
            p[0] += p[2] * dt;
            p[1] += p[3] * dt;
            p[4] += dt * 1.4f;
            if (p[1] < -0.02f) {
                p[1] = 1.02f;
                p[0] = (float) Math.random();
            }
            if (p[0] < 0f) p[0] += 1f;
            if (p[0] > 1f) p[0] -= 1f;
            float tw = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(p[4]));
            int px = Math.round(p[0] * sw), py = Math.round(p[1] * sh);
            c.fill(px, py, px + 2, py + 2, ax(Theme.accent(), 0.5f * tw));
        }
    }

    // ------------------------------------------------------------------ cards
    private void drawCard(DrawContext c, Module m, int cy, int ch, float ex) {
        boolean hh = hov(cx, cy, cw, HEADER);
        m.hover.set(hh ? 1 : 0);
        float hv = m.hover.get(), t = m.toggle.get();
        int R = Draw.radius();

        Draw.rrect(c, cx, cy, cw, ch, R, a(Draw.lerp(Theme.CARD, Theme.CARD_HOVER, hv)));
        if (t > 0.01f) Draw.rrect(c, cx + 5, cy + 8, 3, HEADER - 16, 1, ax(Theme.accent(), t));
        Draw.text(c, m.name, cx + 16, cy + 7, a(Draw.lerp(Theme.MUTED, Theme.TEXT, Math.max(t, hv * 0.8f))));
        Draw.text(c, m.desc, cx + 16, cy + 19, a(Theme.DIM));

        int right = cx + cw - 12;
        if (!m.alwaysOn) {
            drawSwitch(c, right - 28, cy + 9, 28, 14, t, 1f);
            right -= 40;
        }
        // "..." expander
        int dx = right - 12;
        int dc = a(Draw.lerp(Theme.DIM, Theme.TEXT, Math.max(ex, hv * 0.7f)));
        for (int i = 0; i < 3; i++) c.fill(dx + i * 4, cy + HEADER / 2 - 1, dx + i * 4 + 2, cy + HEADER / 2 + 1, dc);
        if (m.key >= 0 && !m.alwaysOn) {
            Draw.textRight(c, "[" + KeyNames.of(m.key) + "]", dx - 6, cy + 12, a(Theme.DIM));
        }

        if (hh) {
            if (cl) {
                if (m.alwaysOn || hov(dx - 6, cy, 24, HEADER)) toggleExpand(m);
                else m.toggle();
            } else if (cr) toggleExpand(m);
        }

        if (ex > 0.01f) {
            c.enableScissor(cx, cy + HEADER, cx + cw, cy + ch);
            boolean live = ex > 0.85f;
            int sy = cy + HEADER + 3, ix = cx + 16, iw = cw - 32;
            for (Setting s : m.settings) sy += drawSetting(c, s, ix, sy, iw, ex, live);
            drawBind(c, m, ix, sy, iw, ex, live);
            c.disableScissor();
        }
    }

    private void toggleExpand(Module m) {
        m.expanded = !m.expanded;
        m.expand.set(m.expanded ? 1 : 0);
    }

    private void drawSwitch(DrawContext c, int x, int y, int w, int h, float t, float k) {
        Draw.rrect(c, x, y, w, h, h / 2, ax(Draw.lerp(Theme.TRACK, Theme.accent(), t), k));
        int kn = h - 4;
        int kx = x + 2 + Math.round(t * (w - kn - 4));
        Draw.rrect(c, kx, y + 2, kn, kn, kn / 2, ax(0xFFFFFFFF, k));
    }

    private int drawSetting(DrawContext c, Setting s, int x, int y, int w, float k, boolean live) {
        if (s instanceof Setting.Bool b) {
            boolean h = live && hov(x - 6, y, w + 12, 22);
            Draw.text(c, b.name, x, y + 7, ax(h ? Theme.TEXT : Theme.MUTED, k));
            drawSwitch(c, x + w - 24, y + 5, 24, 12, b.anim.get(), k);
            if (h && cl) b.set(!b.value);
            return 22;
        }
        if (s instanceof Setting.Num n) {
            boolean h = live && hov(x - 6, y + 12, w + 12, 18);
            Draw.text(c, n.name, x, y + 4, ax(h || dragging == n ? Theme.TEXT : Theme.MUTED, k));
            Draw.textRight(c, n.text(), x + w, y + 4, ax(Theme.accent(), k));
            int ty = y + 19;
            Draw.rrect(c, x, ty, w, 4, 2, ax(Theme.TRACK, k));
            int fw = Math.round(w * n.anim.get());
            if (fw > 0) Draw.rrect(c, x, ty, Math.max(4, fw), 4, 2, ax(Theme.accent(), k));
            Draw.rrect(c, x + fw - 4, ty - 2, 8, 8, 4, ax(0xFFFFFFFF, k));
            if (h && cl) dragging = n;
            if (dragging == n && down) n.set(n.min + (mx - x) / (double) w * (n.max - n.min));
            return 30;
        }
        if (s instanceof Setting.Mode md) {
            boolean h = live && hov(x - 6, y, w + 12, 22);
            Draw.text(c, md.name, x, y + 7, ax(h ? Theme.TEXT : Theme.MUTED, k));
            pill(c, md.get(), x + w, y, k, false);
            if (h && cl) md.cycle(1);
            else if (h && cr) md.cycle(-1);
            return 22;
        }
        return 0;
    }

    private void drawBind(DrawContext c, Module m, int x, int y, int w, float k, boolean live) {
        boolean h = live && hov(x - 6, y, w + 12, 22);
        Draw.text(c, m.keyLabel, x, y + 7, ax(h ? Theme.TEXT : Theme.MUTED, k));
        boolean listening = binding == m;
        pill(c, listening ? "press a key..." : KeyNames.of(m.key), x + w, y, k, listening);
        if (h && cl && !listening) startBinding(m);
        else if (h && cr && !listening) m.key = -1;
    }

    private void pill(DrawContext c, String text, int right, int y, float k, boolean hot) {
        int pw = Draw.width(text) + 14;
        Draw.rrect(c, right - pw, y + 3, pw, 16, 8, ax(Theme.accent(), hot ? 0.38f : 0.2f));
        Draw.text(c, text, right - pw + 7, y + 7, ax(Theme.TEXT, k));
    }

    // ------------------------------------------------------------------ key binding
    private void startBinding(Module m) {
        binding = m;
        long win = MinecraftClient.getInstance().getWindow().getHandle();
        for (int k = 32; k < keysPrev.length; k++) keysPrev[k] = keyDown(win, k);
    }

    private void pollBinding(long win) {
        for (int k = 32; k < keysPrev.length; k++) {
            boolean d = keyDown(win, k);
            if (d && !keysPrev[k]) {
                if (k == GLFW.GLFW_KEY_ESCAPE) binding = null;
                else {
                    binding.key = (k == GLFW.GLFW_KEY_BACKSPACE || k == GLFW.GLFW_KEY_DELETE) ? -1 : k;
                    binding = null;
                }
                prevKey = true; // do not let the same press close the GUI
            }
            keysPrev[k] = d;
        }
    }
}
