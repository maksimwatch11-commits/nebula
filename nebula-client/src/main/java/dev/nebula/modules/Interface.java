package dev.nebula.modules;

import dev.nebula.settings.Setting;
import dev.nebula.ui.ClickGui;

/** Look & feel settings. Its key (default Right Shift) opens the ClickGUI. */
public final class Interface extends Module {
    public static final Interface I = new Interface();

    public final Setting.Mode accent = add(new Setting.Mode("Accent", 0, "Violet", "Ocean", "Rose", "Emerald", "Amber", "Rainbow"));
    public final Setting.Num radius = add(new Setting.Num("Corner Radius", 5, 1, 9, 1));
    public final Setting.Num opacity = add(new Setting.Num("HUD Opacity", 0.8, 0.3, 1.0, 0.05));
    public final Setting.Num dim = add(new Setting.Num("Background Dim", 0.45, 0.0, 0.85, 0.05));
    public final Setting.Bool shadow = add(new Setting.Bool("Text Shadow", true));
    public final Setting.Bool particles = add(new Setting.Bool("GUI Particles", true));
    public final Setting.Bool toasts = add(new Setting.Bool("Toast Notifications", true));

    private Interface() {
        super("Interface", "Colors, shapes and effects of the client", Category.CLIENT);
        alwaysOn = true;
        enabled = true;
        toggle.snap(1);
        key = 344; // Right Shift
        keyLabel = "GUI key";
    }

    @Override
    public void onKey() {
        mc.setScreen(new ClickGui());
    }
}
