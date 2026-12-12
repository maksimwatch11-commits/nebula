package dev.nebula.modules;

import java.util.ArrayList;
import java.util.List;

public final class Modules {
    private Modules() {}

    public static final List<Module> ALL = new ArrayList<>();
    public static final List<HudModule> HUD = new ArrayList<>();
    public static Visuals.Crosshair crosshair;
    public static Visuals.Zoom zoom;
    public static Cosmetics.Hotbar hotbar;
    public static Cosmetics.StatusBars bars;

    public static void init() {
        if (!ALL.isEmpty()) return;
        // Visual
        crosshair = new Visuals.Crosshair();
        zoom = new Visuals.Zoom();
        reg(new Realistic());
        reg(crosshair);
        reg(new Visuals.Compass());
        reg(new Visuals.HealthGlow());
        reg(new Visuals.EdgeGlow());
        reg(new Visuals.Fullbright());
        reg(zoom);
        // HUD
        reg(new HudModules.Watermark());
        reg(new HudModules.Fps());
        reg(new HudModules.FpsGraph());
        reg(new HudModules.Ping());
        reg(new HudModules.Cps());
        reg(new HudModules.Coords());
        reg(new HudModules.Speed());
        reg(new HudModules.Clock());
        reg(new HudModules.Session());
        reg(new HudModules.Memory());
        reg(new HudModules.Combo());
        reg(new HudModules.Reach());
        reg(new HudModules.Keystrokes());
        reg(new HudModules.Armor());
        reg(new HudModules.Potions());
        reg(new HudModules.InventoryView());
        // Cosmetics
        hotbar = new Cosmetics.Hotbar();
        bars = new Cosmetics.StatusBars();
        reg(new Cosmetics.Aura());
        reg(hotbar);
        reg(bars);
        reg(new Cosmetics.TargetHud());
        reg(new Cosmetics.Menu());
        // Movement / Misc
        reg(new Utility.ToggleSprint());
        reg(new Utility.AutoRespawn());
        // Client
        reg(Interface.I);
    }

    private static void reg(Module m) {
        ALL.add(m);
        if (m instanceof HudModule h) HUD.add(h);
    }

    public static List<Module> of(Module.Category c) {
        List<Module> l = new ArrayList<>();
        for (Module m : ALL) if (m.category == c) l.add(m);
        return l;
    }
}
