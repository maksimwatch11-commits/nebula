package dev.nebula.modules;

import dev.nebula.settings.Setting;
import net.minecraft.client.gui.screen.DeathScreen;

public final class Utility {
    private Utility() {}

    public static final class ToggleSprint extends Module {
        private boolean pressedByUs;

        public ToggleSprint() {
            super("Toggle Sprint", "Sprint automatically while walking forward", Category.MOVEMENT);
            defaultOn();
        }

        @Override
        public void onTick() {
            if (mc.player == null) return;
            boolean fwd = mc.options.forwardKey.isPressed();
            boolean canSprint = fwd && !mc.player.isSneaking() && !mc.player.horizontalCollision
                    && (mc.player.getHungerManager().getFoodLevel() > 6 || mc.player.getAbilities().allowFlying);
            if (canSprint) {
                mc.options.sprintKey.setPressed(true);
                pressedByUs = true;
            } else if (pressedByUs) {
                mc.options.sprintKey.setPressed(false);
                pressedByUs = false;
            }
        }

        @Override
        public void onDisable() {
            if (pressedByUs) mc.options.sprintKey.setPressed(false);
            pressedByUs = false;
        }
    }

    public static final class AutoRespawn extends Module {
        private final Setting.Num delay = add(new Setting.Num("Delay (ticks)", 10, 0, 40, 1));
        private int wait;

        public AutoRespawn() {
            super("Auto Respawn", "Respawn automatically after dying", Category.MISC);
        }

        @Override
        public void onTick() {
            if (mc.player != null && mc.currentScreen instanceof DeathScreen) {
                if (++wait > (int) delay.value) {
                    mc.player.requestRespawn();
                    wait = 0;
                }
            } else wait = 0;
        }
    }

    /** Lowers heavy video options with one switch and restores the originals when turned off. */
    public static final class Optimization extends Module {
        private final Setting.Mode preset = add(new Setting.Mode("Preset", 1, "Balanced", "Performance", "Extreme", "Custom"));
        private final Setting.Num view = add(new Setting.Num("Custom View Distance", 10, 2, 24, 1));
        private final Setting.Num sim = add(new Setting.Num("Custom Simulation Dist.", 6, 5, 16, 1));
        private final Setting.Bool shadows = add(new Setting.Bool("Disable Entity Shadows", true));
        private final Setting.Bool blend = add(new Setting.Bool("Reduce Biome Blend", true));
        private boolean saved;
        private int oView, oSim, oBlend;
        private double oEnt;
        private boolean oShadow;
        private int tick;

        public Optimization() {
            super("Optimization", "More FPS: lower view distance, entity range, shadows and biome blend", Category.MISC);
        }

        private int[] values() {
            return switch (preset.index) {
                case 0 -> new int[]{12, 8, 100, 2};
                case 1 -> new int[]{8, 6, 75, 1};
                case 2 -> new int[]{6, 5, 50, 0};
                default -> new int[]{(int) view.value, (int) sim.value, 75, 1};
            };
        }

        private void apply() {
            if (mc.options == null) return;
            if (!saved) {
                oView = mc.options.getViewDistance().getValue();
                oSim = mc.options.getSimulationDistance().getValue();
                oEnt = mc.options.getEntityDistanceScaling().getValue();
                oShadow = mc.options.getEntityShadows().getValue();
                oBlend = mc.options.getBiomeBlendRadius().getValue();
                saved = true;
            }
            int[] v = values();
            mc.options.getViewDistance().setValue(Math.min(oView, v[0]));
            mc.options.getSimulationDistance().setValue(Math.min(oSim, v[1]));
            mc.options.getEntityDistanceScaling().setValue(Math.min(oEnt, v[2] / 100.0));
            if (shadows.value) mc.options.getEntityShadows().setValue(false);
            if (blend.value) mc.options.getBiomeBlendRadius().setValue(Math.min(oBlend, v[3]));
        }

        public void restore() {
            if (!saved || mc.options == null) return;
            saved = false;
            try {
                mc.options.getViewDistance().setValue(oView);
                mc.options.getSimulationDistance().setValue(oSim);
                mc.options.getEntityDistanceScaling().setValue(oEnt);
                mc.options.getEntityShadows().setValue(oShadow);
                mc.options.getBiomeBlendRadius().setValue(oBlend);
            } catch (Throwable ignored) {
            }
        }

        @Override
        public void onEnable() {
            tick = 0;
            try {
                apply();
            } catch (Throwable t) {
                System.err.println("[Nebula] Optimization: " + t);
            }
        }

        @Override
        public void onDisable() {
            restore();
        }

        @Override
        public void onTick() {
            if (++tick % 100 == 0) {
                try {
                    apply();
                } catch (Throwable ignored) {
                }
            }
        }
    }
}
