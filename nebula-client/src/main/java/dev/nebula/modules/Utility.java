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
}
