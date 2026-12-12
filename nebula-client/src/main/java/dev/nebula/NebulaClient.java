package dev.nebula;

import dev.nebula.modules.Module;
import dev.nebula.modules.Modules;
import dev.nebula.modules.Visuals;
import dev.nebula.ui.Hud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class NebulaClient implements ClientModInitializer {
    public static final long START = System.currentTimeMillis();

    @Override
    public void onInitializeClient() {
        Modules.init();
        Config.load();

        ClientTickEvents.END_CLIENT_TICK.register(NebulaClient::tick);

        // all widgets / overlays
        HudElementRegistry.addLast(Identifier.of("nebula", "hud"), (ctx, tickCounter) -> Hud.render(ctx));

        // replace the vanilla crosshair with ours while the module is enabled
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (ctx, tickCounter) -> {
            if (Modules.crosshair != null && Modules.crosshair.enabled) Modules.crosshair.draw(ctx);
            else original.render(ctx, tickCounter);
        });

        // hit marker
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient()) Visuals.lastHit = System.currentTimeMillis();
            return ActionResult.PASS;
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            if (Modules.zoom != null) Modules.zoom.restore();
            Config.save();
        });
    }

    private static void tick(MinecraftClient mc) {
        long win = mc.getWindow().getHandle();
        boolean inWorld = mc.player != null && mc.world != null;
        for (Module m : Modules.ALL) {
            if (inWorld && m.enabled) m.onTick();
            if (m.key >= 0) {
                boolean d = GLFW.glfwGetKey(win, m.key) == GLFW.GLFW_PRESS;
                if (d && !m.keyDown && inWorld && mc.currentScreen == null) m.onKey();
                m.keyDown = d;
            } else m.keyDown = false;
        }
    }
}
