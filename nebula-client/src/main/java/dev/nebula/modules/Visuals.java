package dev.nebula.modules;

import dev.nebula.settings.Setting;
import dev.nebula.util.Anim;
import dev.nebula.util.Draw;
import dev.nebula.util.Theme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import org.lwjgl.glfw.GLFW;

public final class Visuals {
    private Visuals() {}

    private static final String[] DIRS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    public static volatile long lastHit;

    /** Compass bearing: 0 = north, 90 = east. */
    public static float bearing(float yaw) {
        return ((yaw + 180f) % 360f + 360f) % 360f;
    }

    public static String dir(float yaw) {
        return DIRS[Math.round(bearing(yaw) / 45f) % 8];
    }

    // ------------------------------------------------------------------ Crosshair
    public static final class Crosshair extends Module {
        private final Setting.Num size = add(new Setting.Num("Size", 5, 1, 14, 1));
        private final Setting.Num gap = add(new Setting.Num("Gap", 3, 0, 10, 1));
        private final Setting.Num thick = add(new Setting.Num("Thickness", 1, 1, 3, 1));
        private final Setting.Bool dot = add(new Setting.Bool("Center Dot", false));
        private final Setting.Bool outline = add(new Setting.Bool("Outline", true));
        private final Setting.Bool dynamic = add(new Setting.Bool("Dynamic Gap", true));
        private final Setting.Bool hitMarker = add(new Setting.Bool("Hit Marker", true));
        private final Setting.Mode color = add(new Setting.Mode("Color", 0, "Accent", "White", "Green"));
        private final Anim extra = new Anim(0, 14f);

        public Crosshair() {
            super("Crosshair", "Animated custom crosshair with hit marker", Category.VISUAL);
            defaultOn();
        }

        public void draw(DrawContext c) {
            if (mc.player == null || mc.currentScreen != null || !mc.options.getPerspective().isFirstPerson()) return;
            int cx = c.getScaledWindowWidth() / 2, cy = c.getScaledWindowHeight() / 2;
            float e = 0;
            if (dynamic.value) {
                if (mc.player.getVelocity().horizontalLengthSquared() > 0.0004) e += 2;
                if (mc.player.isSprinting()) e += 2;
                if (!mc.player.isOnGround()) e += 2;
            }
            extra.set(e);
            int g = (int) gap.value + Math.round(extra.get());
            int s = (int) size.value, t = (int) thick.value, o = (t - 1) / 2;
            int col = color.index == 0 ? Theme.accent() : color.index == 1 ? 0xFFFFFFFF : 0xFF4ADE80;
            // horizontal arms, vertical arms
            bar(c, cx - g - s, cy - o, cx - g, cy - o + t, col);
            bar(c, cx + 1 + g, cy - o, cx + 1 + g + s, cy - o + t, col);
            bar(c, cx - o, cy - g - s, cx - o + t, cy - g, col);
            bar(c, cx - o, cy + 1 + g, cx - o + t, cy + 1 + g + s, col);
            if (dot.value) bar(c, cx - o, cy - o, cx - o + t, cy - o + t, col);
            if (hitMarker.value) {
                long age = System.currentTimeMillis() - lastHit;
                if (age < 260) {
                    int hc = Draw.alpha(0xFFFF5A5A, 1f - age / 260f);
                    for (int i = 0; i < 5; i++) {
                        c.fill(cx + 4 + i, cy - 4 - i, cx + 5 + i, cy - 3 - i, hc);
                        c.fill(cx - 4 - i, cy - 4 - i, cx - 3 - i, cy - 3 - i, hc);
                        c.fill(cx - 4 - i, cy + 4 + i, cx - 3 - i, cy + 5 + i, hc);
                        c.fill(cx + 4 + i, cy + 4 + i, cx + 5 + i, cy + 5 + i, hc);
                    }
                }
            }
        }

        private void bar(DrawContext c, int x1, int y1, int x2, int y2, int col) {
            if (outline.value) c.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, 0x99000000);
            c.fill(x1, y1, x2, y2, col);
        }
    }

    // ------------------------------------------------------------------ Compass
    public static final class Compass extends Module {
        private static final String[] N = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

        public Compass() {
            super("Compass", "Scrolling heading bar at the top of the screen", Category.VISUAL);
            defaultOn();
        }

        @Override
        public void onOverlay(DrawContext c, int sw, int sh) {
            if (mc.player == null) return;
            float a = toggle.get();
            int w = 210, h = 16, x = sw / 2 - w / 2, y = 6;
            // sit below the Top-Left/Right widgets only visually: centered, so no overlap
            Draw.panel(c, x, y, w, h, a);
            float cur = bearing(mc.player.getYaw());
            float range = 80f;
            for (int b = 0; b < 360; b += 15) {
                float d = ((b - cur + 540f) % 360f) - 180f;
                if (Math.abs(d) > range) continue;
                float f = 1f - Math.abs(d) / range;
                int px = sw / 2 + Math.round(d / range * (w / 2f - 8));
                if (b % 45 == 0) {
                    int col = b % 90 == 0 ? Theme.accent() : Theme.TEXT;
                    Draw.textCenter(c, N[b / 45], px, y + 4, Draw.alpha(col, a * f));
                } else {
                    c.fill(px, y + 6, px + 1, y + 10, Draw.alpha(Theme.MUTED, a * f));
                }
            }
            c.fill(sw / 2, y + h - 3, sw / 2 + 1, y + h, Draw.alpha(Theme.accent(), a));
            Draw.textCenter(c, Math.round(cur) + "°", sw / 2, y + h + 3, Draw.alpha(Theme.MUTED, a));
        }
    }

    // ------------------------------------------------------------------ Health glow
    public static final class HealthGlow extends Module {
        private final Setting.Num threshold = add(new Setting.Num("Threshold (hearts)", 5, 2, 10, 1));
        private final Anim level = new Anim(0, 8f);

        public HealthGlow() {
            super("Health Glow", "Pulsing red screen edges at low health", Category.VISUAL);
            defaultOn();
        }

        @Override
        public void onOverlay(DrawContext c, int sw, int sh) {
            if (mc.player == null) return;
            float hp = mc.player.getHealth();
            float lim = (float) threshold.value * 2f;
            float k = mc.player.isAlive() ? Math.max(0f, 1f - hp / lim) : 0f;
            level.set(k);
            float l = level.get();
            if (l < 0.01f) return;
            float pulse = 0.65f + 0.35f * (float) Math.sin(System.currentTimeMillis() / (260.0 - 120.0 * l));
            Draw.edgeGlow(c, sw, sh, Math.max(30, sh / 7), 0xFFFF2040, 0.6f * l * pulse * toggle.get());
        }
    }

    // ------------------------------------------------------------------ Edge glow
    public static final class EdgeGlow extends Module {
        private final Setting.Num power = add(new Setting.Num("Intensity", 0.25, 0.05, 0.6, 0.05));

        public EdgeGlow() {
            super("Edge Glow", "Soft accent-colored glow around the screen", Category.VISUAL);
        }

        @Override
        public void onOverlay(DrawContext c, int sw, int sh) {
            Draw.edgeGlow(c, sw, sh, Math.max(24, sh / 10), Theme.accent(), (float) power.value * toggle.get());
        }
    }

    // ------------------------------------------------------------------ Fullbright
    public static final class Fullbright extends Module {
        public Fullbright() {
            super("Fullbright", "See clearly in caves and at night (client-side)", Category.VISUAL);
        }

        @Override
        public void onTick() {
            if (mc.player != null && !mc.player.hasStatusEffect(StatusEffects.NIGHT_VISION)) {
                mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 32767, 0, false, false, false));
            }
        }

        @Override
        public void onDisable() {
            if (mc.player != null) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }

    // ------------------------------------------------------------------ Zoom
    public static final class Zoom extends Module {
        private final Setting.Num fov = add(new Setting.Num("Zoom FOV", 30, 30, 70, 1));
        private final Anim t = new Anim(0, 12f);
        private boolean active;
        private int base;

        public Zoom() {
            super("Zoom", "Hold the key to smoothly zoom in", Category.VISUAL);
            key = GLFW.GLFW_KEY_C;
            keyLabel = "Zoom key (hold)";
            defaultOn();
        }

        @Override
        public void onKey() {
            // hold-to-zoom, the key is polled in onFrame
        }

        @Override
        public void onFrame() {
            boolean held = key >= 0 && mc.currentScreen == null
                    && GLFW.glfwGetKey(mc.getWindow().getHandle(), key) == GLFW.GLFW_PRESS;
            t.set(held ? 1 : 0);
            float v = t.get();
            if (v > 0.002f) {
                if (!active) {
                    base = mc.options.getFov().getValue();
                    active = true;
                }
                int f = Math.round(base + ((float) fov.value - base) * v);
                if (f != mc.options.getFov().getValue()) mc.options.getFov().setValue(f);
            } else restore();
        }

        public void restore() {
            if (active) {
                mc.options.getFov().setValue(base);
                active = false;
            }
        }

        @Override
        public void onDisable() {
            restore();
        }
    }
}
