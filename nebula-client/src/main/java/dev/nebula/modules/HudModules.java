package dev.nebula.modules;

import dev.nebula.NebulaClient;
import dev.nebula.util.Anim;
import dev.nebula.util.ClickTracker;
import dev.nebula.util.Draw;
import dev.nebula.util.Theme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class HudModules {
    private HudModules() {}

    /** "LABEL value" pill. */
    public abstract static class Info extends HudModule {
        protected Info(String name, String desc, int corner) {
            super(name, desc, corner);
        }

        protected abstract String label();

        protected abstract String value();

        @Override
        public int w() {
            return 8 + Draw.width(label()) + 6 + Draw.width(value()) + 8;
        }

        @Override
        public int h() {
            return 16;
        }

        @Override
        public void draw(DrawContext c, int x, int y, float a) {
            Draw.panel(c, x, y, w(), h(), a);
            String l = label();
            Draw.text(c, l, x + 8, y + 4, Draw.alpha(Theme.accent(), a));
            Draw.text(c, value(), x + 8 + Draw.width(l) + 6, y + 4, Draw.alpha(Theme.TEXT, a));
        }
    }

    public static final class Watermark extends HudModule {
        public Watermark() {
            super("Watermark", "Client name and version", 0);
            defaultOn();
        }

        @Override
        public int w() {
            return 10 + Draw.width("NEBULA") + 6 + Draw.width("1.21.11") + 10;
        }

        @Override
        public int h() {
            return 18;
        }

        @Override
        public void draw(DrawContext c, int x, int y, float a) {
            Draw.panel(c, x, y, w(), h(), a);
            Draw.gradText(c, "NEBULA", x + 10, y + 5, Theme.accent(), Theme.accent2(), a);
            Draw.text(c, "1.21.11", x + 16 + Draw.width("NEBULA"), y + 5, Draw.alpha(Theme.MUTED, a));
        }
    }

    public static final class Fps extends Info {
        public Fps() {
            super("FPS", "Frames per second", 0);
            defaultOn();
        }

        protected String label() {
            return "FPS";
        }

        protected String value() {
            return String.valueOf(mc.getCurrentFps());
        }
    }

    public static final class Ping extends Info {
        public Ping() {
            super("Ping", "Latency to the server", 0);
            defaultOn();
        }

        protected String label() {
            return "PING";
        }

        protected String value() {
            if (mc.player == null || mc.getNetworkHandler() == null) return "-";
            PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            return e == null ? "-" : e.getLatency() + " ms";
        }
    }

    public static final class Cps extends Info {
        public Cps() {
            super("CPS", "Clicks per second (left | right)", 0);
            defaultOn();
        }

        protected String label() {
            return "CPS";
        }

        protected String value() {
            return ClickTracker.left() + " | " + ClickTracker.right();
        }
    }

    public static final class Coords extends Info {
        public Coords() {
            super("Coordinates", "XYZ and facing direction", 1);
            defaultOn();
        }

        protected String label() {
            return "XYZ";
        }

        protected String value() {
            if (mc.player == null) return "";
            return mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ()
                    + "  " + Visuals.dir(mc.player.getYaw());
        }
    }

    public static final class Speed extends Info {
        private double px, pz, speed;
        private boolean init;

        public Speed() {
            super("Speed", "Horizontal speed in blocks per second", 1);
        }

        @Override
        public void onTick() {
            if (mc.player == null) return;
            double x = mc.player.getX(), z = mc.player.getZ();
            if (init) speed += (Math.hypot(x - px, z - pz) * 20.0 - speed) * 0.35;
            px = x;
            pz = z;
            init = true;
        }

        protected String label() {
            return "SPEED";
        }

        protected String value() {
            return String.format(java.util.Locale.ROOT, "%.1f b/s", speed);
        }
    }

    public static final class Clock extends Info {
        private static final DateTimeFormatter F = DateTimeFormatter.ofPattern("HH:mm:ss");

        public Clock() {
            super("Clock", "Real-world time", 1);
        }

        protected String label() {
            return "TIME";
        }

        protected String value() {
            return LocalTime.now().format(F);
        }
    }

    public static final class Session extends Info {
        public Session() {
            super("Session", "Play time since the game started", 1);
        }

        protected String label() {
            return "SESSION";
        }

        protected String value() {
            long s = (System.currentTimeMillis() - NebulaClient.START) / 1000;
            return String.format(java.util.Locale.ROOT, "%d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60);
        }
    }

    // ------------------------------------------------------------------ Keystrokes
    public static final class Keystrokes extends HudModule {
        private static final int K = 22, G = 2, W = 3 * K + 2 * G;
        private final Anim[] anims = new Anim[8];

        public Keystrokes() {
            super("Keystrokes", "WASD, mouse buttons and jump with live CPS", 3);
            for (int i = 0; i < anims.length; i++) anims[i] = new Anim(0, 22f);
            defaultOn();
        }

        @Override
        public int w() {
            return W;
        }

        @Override
        public int h() {
            return 3 * K + 10 + 3 * G;
        }

        @Override
        public void draw(DrawContext c, int x, int y, float a) {
            var o = mc.options;
            tile(c, 0, "W", null, x + K + G, y, K, K, o.forwardKey.isPressed(), a);
            tile(c, 1, "A", null, x, y + K + G, K, K, o.leftKey.isPressed(), a);
            tile(c, 2, "S", null, x + K + G, y + K + G, K, K, o.backKey.isPressed(), a);
            tile(c, 3, "D", null, x + 2 * (K + G), y + K + G, K, K, o.rightKey.isPressed(), a);
            int my = y + 2 * (K + G), mw = (W - G) / 2;
            tile(c, 4, "LMB", String.valueOf(ClickTracker.left()), x, my, mw, K, ClickTracker.leftDown, a);
            tile(c, 5, "RMB", String.valueOf(ClickTracker.right()), x + mw + G, my, W - mw - G, K, ClickTracker.rightDown, a);
            tile(c, 6, null, null, x, my + K + G, W, 10, o.jumpKey.isPressed(), a);
        }

        private void tile(DrawContext c, int i, String label, String sub, int x, int y, int w, int h, boolean down, float a) {
            Anim an = anims[i];
            an.set(down ? 1 : 0);
            float p = an.get();
            int base = Draw.alpha(Theme.BG, (float) Interface.I.opacity.value * a);
            int hot = Draw.alpha(Theme.accent(), 0.9f * a);
            Draw.rrect(c, x, y, w, h, Math.max(2, Draw.radius() - 1), Draw.lerp(base, hot, p));
            int tc = Draw.alpha(Draw.lerp(Theme.MUTED, 0xFFFFFFFF, p), a);
            if (label == null) {
                c.fill(x + w / 2 - 10, y + h / 2, x + w / 2 + 10, y + h / 2 + 1, tc);
            } else if (sub == null) {
                Draw.textCenter(c, label, x + w / 2, y + (h - 8) / 2, tc);
            } else {
                Draw.textCenter(c, label, x + w / 2, y + 3, tc);
                Draw.textCenter(c, sub, x + w / 2, y + 12, Draw.alpha(Draw.lerp(Theme.DIM, 0xFFFFFFFF, p), a));
            }
        }
    }

    // ------------------------------------------------------------------ Armor
    public static final class Armor extends HudModule {
        private static final EquipmentSlot[] SLOTS = {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND
        };

        public Armor() {
            super("Armor Status", "Armor and held item with durability", 3);
        }

        @Override
        public int w() {
            return 8 + SLOTS.length * 18 + 2;
        }

        @Override
        public int h() {
            return 24;
        }

        @Override
        public void draw(DrawContext c, int x, int y, float a) {
            Draw.panel(c, x, y, w(), h(), a);
            if (mc.player == null || a < 0.6f) return;
            for (int i = 0; i < SLOTS.length; i++) {
                ItemStack s = mc.player.getEquippedStack(SLOTS[i]);
                if (s.isEmpty()) continue;
                c.drawItem(s, x + 5 + i * 18, y + 4);
                c.drawStackOverlay(mc.textRenderer, s, x + 5 + i * 18, y + 4);
            }
        }
    }
}
