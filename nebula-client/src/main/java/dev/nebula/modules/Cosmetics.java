package dev.nebula.modules;

import dev.nebula.settings.Setting;
import dev.nebula.ui.ClickGui;
import dev.nebula.util.Anim;
import dev.nebula.util.Draw;
import dev.nebula.util.Theme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

public final class Cosmetics {
    private Cosmetics() {}

    // ------------------------------------------------------------------ menu key (J)
    public static final class Menu extends Module {
        public Menu() {
            super("Cosmetics Menu", "Press the key anywhere to open this tab", Category.COSMETICS);
            alwaysOn = true;
            enabled = true;
            toggle.snap(1);
            key = GLFW.GLFW_KEY_J;
            keyLabel = "Open key";
        }

        @Override
        public void onKey() {
            mc.setScreen(new ClickGui(Category.COSMETICS));
        }
    }

    // ------------------------------------------------------------------ particle aura / wings
    public static final class Aura extends Module {
        private final Setting.Mode style = add(new Setting.Mode("Style", 4, "Trail", "Halo", "Spiral", "Rain", "Wings"));
        private final Setting.Mode particle = add(new Setting.Mode("Particle", 0, "End Rod", "Flame", "Soul Fire", "Heart", "Enchant", "Snowflake", "Spark", "Cherry"));
        private final Setting.Num amount = add(new Setting.Num("Density", 3, 1, 6, 1));
        private final Setting.Bool firstPerson = add(new Setting.Bool("First Person", false));
        private int t;

        public Aura() {
            super("Particle Aura", "Wings, halo, trails and spirals made of particles", Category.COSMETICS);
        }

        private ParticleEffect type() {
            return switch (particle.index) {
                case 1 -> ParticleTypes.FLAME;
                case 2 -> ParticleTypes.SOUL_FIRE_FLAME;
                case 3 -> ParticleTypes.HEART;
                case 4 -> ParticleTypes.ENCHANT;
                case 5 -> ParticleTypes.SNOWFLAKE;
                case 6 -> ParticleTypes.ELECTRIC_SPARK;
                case 7 -> ParticleTypes.CHERRY_LEAVES;
                default -> ParticleTypes.END_ROD;
            };
        }

        private void add(ParticleEffect p, double x, double y, double z, double vx, double vy, double vz) {
            mc.particleManager.addParticle(p, x, y, z, vx, vy, vz);
        }

        private static double rnd(double r) {
            return (Math.random() * 2 - 1) * r;
        }

        @Override
        public void onTick() {
            if (mc.player == null || mc.world == null) return;
            if (!firstPerson.value && mc.options.getPerspective().isFirstPerson()) return;
            t++;
            ParticleEffect p = type();
            PlayerEntity pl = mc.player;
            double x = pl.getX(), y = pl.getY(), z = pl.getZ(), h = pl.getHeight();
            int n = (int) amount.value;
            switch (style.index) {
                case 0 -> {
                    if (pl.getVelocity().horizontalLengthSquared() > 0.002) {
                        for (int i = 0; i < n; i++) add(p, x + rnd(0.3), y + 0.15, z + rnd(0.3), 0, 0.02, 0);
                    }
                }
                case 1 -> {
                    for (int i = 0; i < n; i++) {
                        double a = t * 0.3 + i * Math.PI * 2 / n;
                        add(p, x + Math.cos(a) * 0.4, y + h + 0.3, z + Math.sin(a) * 0.4, 0, 0, 0);
                    }
                }
                case 2 -> {
                    for (int i = 0; i < n; i++) {
                        double a = t * 0.35 + i * Math.PI * 2 / n;
                        double yy = y + ((t * 0.03 + i / (double) n) % 1.0) * h;
                        add(p, x + Math.cos(a) * 0.65, yy, z + Math.sin(a) * 0.65, 0, 0, 0);
                    }
                }
                case 3 -> {
                    for (int i = 0; i < n * 2; i++) add(p, x + rnd(0.6), y + h + 0.7, z + rnd(0.6), 0, -0.04, 0);
                }
                default -> wings(p, x, y, z, pl);
            }
        }

        private void wings(ParticleEffect p, double x, double y, double z, PlayerEntity pl) {
            if (t % 2 != 0) return;
            double yaw = Math.toRadians(pl.getYaw());
            double cs = Math.cos(yaw), sn = Math.sin(yaw);
            double flap = 0.45 + 0.35 * Math.sin(t * 0.12);
            double step = 0.12 + (7 - amount.value) * 0.03;
            for (int s = -1; s <= 1; s += 2) {
                for (int j = 0; j < 5; j++) {
                    double al = Math.toRadians(8 + j * 17), len = 1.0 - j * 0.1;
                    for (double d = 0.18; d <= len; d += step) {
                        double lx = s * (0.18 + Math.cos(al) * d * Math.cos(flap));
                        double ly = 1.25 + Math.sin(al) * d * 1.1;
                        double lz = -0.22 - Math.cos(al) * d * Math.sin(flap);
                        add(p, x - cs * lx - sn * lz, y + ly, z - sn * lx + cs * lz, 0, 0, 0);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ custom hotbar
    public static final class Hotbar extends Module {
        private final Anim sel = new Anim(0, 22f);
        private boolean init;

        public Hotbar() {
            super("Custom Hotbar", "Glass hotbar with an animated selector", Category.COSMETICS);
            defaultOn();
        }

        public void draw(DrawContext c) {
            if (mc.player == null) return;
            int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            float cx = sw / 2f, x0 = cx - 91, y0 = sh - 22;
            Draw.panel(c, x0 - 2, y0 - 2, 186, 25, 1f);
            int slot = mc.player.getInventory().getSelectedSlot();
            if (!init) {
                sel.snap(slot);
                init = true;
            }
            sel.set(slot);
            float sx = x0 + 1 + sel.get() * 20;
            Draw.halo(c, sx, y0 + 1, 20, 20, 7, 5, Theme.accent(), 0.5f, 0);
            Draw.rrectV(c, sx, y0 + 1, 20, 20, 7, Draw.alpha(Theme.accent(), 0.38f), Draw.alpha(Theme.accent2(), 0.18f));
            Draw.rrect(c, sx + 5, y0 + 19.5f, 10, 1.6f, 0.8f, Theme.accent());
            for (int i = 0; i < 9; i++) Draw.item(c, mc.player.getInventory().getStack(i), x0 + 3 + i * 20, y0 + 3, 1f);
            ItemStack off = mc.player.getOffHandStack();
            if (!off.isEmpty()) {
                Draw.panel(c, x0 - 30, y0 - 2, 24, 25, 1f);
                Draw.item(c, off, x0 - 28, y0 + 3, 1f);
            }
        }
    }

    // ------------------------------------------------------------------ status bars
    public static final class StatusBars extends Module {
        private final Anim hp = new Anim(0, 12f), ghost = new Anim(0, 2.2f), food = new Anim(0, 12f), armor = new Anim(0, 10f);
        private boolean init;

        public StatusBars() {
            super("Status Bars", "Smooth health, hunger and armor bars with damage trail", Category.COSMETICS);
            defaultOn();
        }

        public void draw(DrawContext c) {
            if (mc.player == null || mc.player.isCreative() || mc.player.isSpectator()) return;
            int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
            float cx = sw / 2f, y = sh - 43, bw = 86, bh = 9;
            float max = Math.max(1f, mc.player.getMaxHealth());
            float hpF = Math.min(1f, mc.player.getHealth() / max);
            float foodF = mc.player.getHungerManager().getFoodLevel() / 20f;
            float armF = Math.min(1f, mc.player.getArmor() / 20f);
            if (!init) {
                hp.snap(hpF);
                ghost.snap(hpF);
                food.snap(foodF);
                armor.snap(armF);
                init = true;
            }
            hp.set(hpF);
            ghost.set(hpF);
            food.set(foodF);
            armor.set(armF);

            float low = 1f - Math.min(1f, hpF * 3f);
            int hc1 = Draw.lerp(0xFFFF4D6D, 0xFFFF2040, low), hc2 = 0xFFFF8FA3;
            String hpText = String.valueOf(Math.round(mc.player.getHealth()));
            float abs = mc.player.getAbsorptionAmount();
            if (abs > 0) hpText += "+" + Math.round(abs);
            bar(c, cx - 91, y, bw, bh, hp.get(), ghost.get(), hc1, hc2, hpText);
            bar(c, cx + 5, y, bw, bh, food.get(), 0, 0xFFFF9F43, 0xFFFFD166, String.valueOf(mc.player.getHungerManager().getFoodLevel()));
            if (armor.get() > 0.01f) bar(c, cx - 91, y - 7, bw, 3.5f, armor.get(), 0, 0xFF7AA2F7, 0xFFB4C8FF, null);
            if (abs > 0) bar(c, cx - 91, y - 7 - (armor.get() > 0.01f ? 6 : 0), bw, 3.5f, Math.min(1f, abs / 20f), 0, 0xFFFBBF24, 0xFFFDE68A, null);
        }

        private void bar(DrawContext c, float x, float y, float w, float h, float f, float gf, int c1, int c2, String label) {
            Draw.rrectV(c, x, y, w, h, h / 2f, 0xCC0C0C14, 0xCC181824);
            if (gf > f + 0.005f) Draw.rrect(c, x, y, Math.max(h, w * gf), h, h / 2f, 0x66FFFFFF);
            if (f > 0.005f) {
                Draw.halo(c, x, y, Math.max(h, w * f), h, h / 2f, 3, c1, 0.4f, 0);
                Draw.rrectV(c, x, y, Math.max(h, w * f), h, h / 2f, c2, c1);
            }
            if (label != null) Draw.textMC(c, label, x + w / 2f, y + h / 2f, 0xFFFFFFFF, 7f, true);
        }
    }

    // ------------------------------------------------------------------ target hud
    public static final class TargetHud extends Module {
        private final Anim fade = new Anim(0, 10f), hp = new Anim(0, 10f);
        private LivingEntity last;
        private long seen;

        public TargetHud() {
            super("Target HUD", "Health and distance of the entity you look at", Category.COSMETICS);
            defaultOn();
        }

        @Override
        public void onOverlay(DrawContext c, int sw, int sh) {
            if (mc.player == null) return;
            long now = System.currentTimeMillis();
            Entity e = mc.targetedEntity;
            if (e instanceof LivingEntity le && le != mc.player) {
                if (le != last) hp.snap(le.getHealth() / Math.max(1f, le.getMaxHealth()));
                last = le;
                seen = now;
            }
            boolean show = last != null && last.isAlive() && now - seen < 2200 && mc.currentScreen == null;
            fade.set(show ? 1 : 0);
            float a = fade.get() * toggle.get();
            if (a < 0.02f || last == null) return;
            float max = Math.max(1f, last.getMaxHealth());
            hp.set(Math.min(1f, last.getHealth() / max));
            float w = 138, h = 38, x = sw / 2f + 26, y = sh / 2f + 14;
            Draw.panel(c, x, y, w, h, a);
            String name = last.getDisplayName().getString();
            while (name.length() > 3 && Draw.widthF(name, 9f, true) > w - 20) name = name.substring(0, name.length() - 2);
            Draw.textM(c, name, x + 10, y + 11, Draw.alpha(Theme.TEXT, a), 9f, true);
            float bx = x + 10, bw = w - 20, by = y + 21;
            Draw.rrect(c, bx, by, bw, 6, 3, Draw.alpha(0xFF08080E, 0.8f * a));
            float f = Math.max(0.02f, hp.get());
            int col = Draw.lerp(0xFFFF4D6D, 0xFF34D399, f);
            Draw.rrectV(c, bx, by, Math.max(6f, bw * f), 6, 3, Draw.alpha(col, a), Draw.alpha(Draw.lerp(col, 0xFF000000, 0.25f), a));
            String s = String.format(Locale.ROOT, "%.1f / %.0f", last.getHealth(), max);
            Draw.textM(c, s, x + 10, y + 32, Draw.alpha(Theme.MUTED, a), 7f, false);
            Draw.textMR(c, String.format(Locale.ROOT, "%.1f m", mc.player.distanceTo(last)), x + w - 10, y + 32, Draw.alpha(Theme.MUTED, a), 7f, false);
        }
    }
}
