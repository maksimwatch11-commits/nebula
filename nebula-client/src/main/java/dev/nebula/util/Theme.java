package dev.nebula.util;

import dev.nebula.modules.Interface;
import net.minecraft.util.math.MathHelper;

public final class Theme {
    private Theme() {}

    public static final int BG = 0xFF0F0F17;
    public static final int CARD = 0xFF171722;
    public static final int CARD_HOVER = 0xFF1F1F2E;
    public static final int TEXT = 0xFFF2F2FA;
    public static final int MUTED = 0xFF8B8BA3;
    public static final int DIM = 0xFF5A5A72;
    public static final int TRACK = 0xFF2B2B3A;

    // Violet, Ocean, Rose, Emerald, Amber (index 5 = Rainbow)
    private static final int[][] PALETTE = {
            {0xFF8B5CF6, 0xFFEC4899},
            {0xFF06B6D4, 0xFF3B82F6},
            {0xFFF43F5E, 0xFFFB923C},
            {0xFF10B981, 0xFF84CC16},
            {0xFFF59E0B, 0xFFEF4444},
    };

    public static int accent() {
        int i = Interface.I.accent.index;
        return i >= PALETTE.length ? rainbow(0f) : PALETTE[i][0];
    }

    public static int accent2() {
        int i = Interface.I.accent.index;
        return i >= PALETTE.length ? rainbow(0.14f) : PALETTE[i][1];
    }

    private static int rainbow(float offset) {
        float h = (((System.currentTimeMillis() % 8000L) / 8000f) + offset) % 1f;
        return 0xFF000000 | (MathHelper.hsvToRgb(h, 0.62f, 1f) & 0xFFFFFF);
    }
}
