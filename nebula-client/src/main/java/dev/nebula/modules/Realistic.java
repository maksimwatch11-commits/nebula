package dev.nebula.modules;

import dev.nebula.settings.Setting;
import dev.nebula.util.Anim;
import dev.nebula.util.Draw;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.Perspective;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Realistic mode: screen-space lighting. The real sun position is projected onto the screen from the
 * world time and camera angles; volumetric sun rays, bloom, lens flare, time-of-day color grading,
 * vignette and rain drops on the lens are drawn around it. Disabled indoors and in other dimensions.
 */
public final class Realistic extends Module {
    private final Setting.Bool rays = add(new Setting.Bool("Sun Rays", true));
    private final Setting.Num power = add(new Setting.Num("Ray Intensity", 1.0, 0.2, 2.0, 0.1));
    private final Setting.Mode quality = add(new Setting.Mode("Ray Quality", 1, "Low", "Medium", "High"));
    private final Setting.Bool flare = add(new Setting.Bool("Bloom & Lens Flare", true));
    private final Setting.Bool grading = add(new Setting.Bool("Color Grading", true));
    private final Setting.Num vignette = add(new Setting.Num("Vignette", 0.35, 0.0, 0.8, 0.05));
    private final Setting.Bool drops = add(new Setting.Bool("Rain Lens Drops", true));

    private final Anim outdoor = new Anim(1, 3f);
    private final List<float[]> dropList = new ArrayList<>();
    private long last = System.nanoTime();

    private static final int[] FLARE = {0xFFFFE2A8, 0xFFA8D4FF, 0xFFFFB4C8, 0xFFB8FFD0, 0xFFFFD1A0};
    private static final float[] FLARE_T = {0.3f, 0.55f, 0.85f, 1.2f, 1.6f};

    public Realistic() {
        super("Realistic", "Sun rays, bloom, color grading and rain on the lens", Category.VISUAL);
        effect = true;
    }

    private static float hash(int i) {
        double s = Math.sin(i * 127.1 + 311.7) * 43758.5453;
        return (float) (s - Math.floor(s));
    }

    private static float clamp01(double v) {
        return (float) Math.max(0, Math.min(1, v));
    }

    @Override
    public void onOverlay(DrawContext c, int sw, int sh) {
        if (mc.world == null || mc.player == null) return;
        float k = toggle.get();
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1.0e9f);
        last = now;

        boolean over = mc.world.getRegistryKey() == World.OVERWORLD;
        float rain = over ? mc.world.getRainGradient(1f) : 0f;
        int sky = mc.world.getLightLevel(LightType.SKY, mc.player.getBlockPos().up());
        outdoor.set(over ? clamp01((sky - 8) / 7.0) : 0f);
        float out = outdoor.get();

        // ---- sun direction from world time (vanilla sky angle formula)
        long tod = mc.world.getTimeOfDay();
        double d = (tod % 24000L) / 24000.0 - 0.25;
        d -= Math.floor(d);
        double e = 0.5 - Math.cos(d * Math.PI) / 2.0;
        double th = ((d * 2.0 + e) / 3.0) * Math.PI * 2.0;
        double sx = -Math.sin(th), sy = Math.cos(th);
        float day = clamp01((sy + 0.12) / 0.4);
        float night = clamp01(-sy * 1.6);
        float warm = 1f - clamp01(sy / 0.55);

        // ---- camera basis
        double yaw = Math.toRadians(mc.player.getYaw()), pitch = Math.toRadians(mc.player.getPitch());
        if (mc.options.getPerspective() == Perspective.THIRD_PERSON_FRONT) {
            yaw += Math.PI;
            pitch = -pitch;
        }
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double ux = -rz * fy, uy = rz * fx - rx * fz;
        double zf = sx * fx + sy * fy;
        double xr = sx * rx, yu = sx * ux + sy * uy;

        // ---- color grading
        if (grading.value && k > 0.01f) {
            c.fill(0, 0, sw, sh, Draw.alpha(0xFFFF9A4D, 0.07f * warm * day * out * k));
            c.fill(0, 0, sw, sh, Draw.alpha(0xFF0A1C4A, 0.12f * night * out * k));
            c.fill(0, 0, sw, sh, Draw.alpha(0xFF2B3138, 0.12f * rain * out * k));
        }

        // ---- sun rays, bloom, flare
        float inten = (float) (day * out * (1f - 0.85f * rain) * Math.pow(Math.max(0, zf), 2.0)) * k;
        if (zf > 0.05 && inten > 0.01f) {
            double tanHalf = Math.tan(Math.toRadians(mc.options.getFov().getValue()) / 2.0);
            double scale = (sh / 2.0) / tanHalf;
            float px = (float) (sw / 2.0 + xr / zf * scale), py = (float) (sh / 2.0 - yu / zf * scale);
            float tm = (System.currentTimeMillis() % 100000L) / 1000f;
            int core = Draw.lerp(0xFFFFF3D0, 0xFFFFA24A, warm);
            float pw = (float) power.value;

            if (rays.value) {
                int n = quality.index == 0 ? 10 : quality.index == 1 ? 18 : 28;
                Matrix3x2fStack m = c.getMatrices();
                for (int i = 0; i < n; i++) {
                    float h1 = hash(i), h2 = hash(i + 101);
                    float ang = (float) (i * 2 * Math.PI / n + h1 * 0.5f + tm * 0.015f);
                    float len = sh * (0.55f + 0.7f * h1), w = 10 + 26 * h2;
                    float al = 0.11f * inten * pw * (0.65f + 0.35f * (float) Math.sin(tm * 0.5 + i * 1.9));
                    m.pushMatrix();
                    m.translate(px, py);
                    m.rotate(ang);
                    c.fillGradient(Math.round(-w / 2), 0, Math.round(w / 2), Math.round(len), Draw.alpha(core, al), Draw.alpha(core, 0f));
                    c.fillGradient(Math.round(-w / 5), 0, Math.round(w / 5), Math.round(len * 0.8f), Draw.alpha(0xFFFFFFFF, al * 1.4f), Draw.alpha(0xFFFFFFFF, 0f));
                    m.popMatrix();
                }
            }
            if (flare.value) {
                Draw.discFast(c, px, py, 46, Draw.alpha(core, 0.07f * inten));
                Draw.discFast(c, px, py, 22, Draw.alpha(core, 0.16f * inten));
                Draw.discFast(c, px, py, 9, Draw.alpha(0xFFFFFFFF, 0.55f * inten));
                if (inten > 0.15f) {
                    float dx = sw / 2f - px, dy = sh / 2f - py;
                    for (int i = 0; i < FLARE_T.length; i++) {
                        float t = FLARE_T[i], r = 5 + 13 * hash(i + 7);
                        Draw.discFast(c, px + dx * t, py + dy * t, r, Draw.alpha(FLARE[i], 0.07f * inten));
                    }
                }
            }
        }

        // ---- vignette
        float v = (float) vignette.value * k * (1f + 0.5f * rain);
        if (v > 0.01f) {
            float t = sh * 0.38f;
            Draw.vGrad(c, 0, 0, sw, t, Draw.alpha(0xFF000000, v), 0);
            Draw.vGrad(c, 0, sh - t, sw, t, 0, Draw.alpha(0xFF000000, v));
            Draw.hGrad(c, 0, 0, t, sh, Draw.alpha(0xFF000000, v), 0);
            Draw.hGrad(c, sw - t, 0, t, sh, 0, Draw.alpha(0xFF000000, v));
        }

        // ---- rain drops on the lens
        if (drops.value && rain > 0.15f && out > 0.5f && dropList.size() < 30 && Math.random() < 0.25 * rain) {
            dropList.add(new float[]{(float) Math.random() * sw, (float) Math.random() * sh,
                    3f + (float) Math.random() * 6f, 1f, 4f + (float) Math.random() * 14f});
        }
        for (Iterator<float[]> it = dropList.iterator(); it.hasNext(); ) {
            float[] p = it.next();
            p[3] -= dt * 0.22f;
            p[1] += p[4] * dt;
            if (p[3] <= 0) {
                it.remove();
                continue;
            }
            float al = Math.min(1f, p[3] * 2f) * k;
            Draw.discFast(c, p[0], p[1], p[2], Draw.alpha(0xFFCFE4FF, 0.10f * al));
            Draw.discFast(c, p[0] - p[2] * 0.3f, p[1] - p[2] * 0.3f, p[2] * 0.28f, Draw.alpha(0xFFFFFFFF, 0.35f * al));
        }
    }
}
