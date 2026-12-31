package ru.bix.maniac;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BixManiacClient implements ClientModInitializer {
    public static final String ID = "bix_maniac";
    public static final Logger LOG = LoggerFactory.getLogger(ID);

    private static KeyBinding superToolKey;
    private static KeyBinding testKey;

    public static Identifier id(String path) {
        return Identifier.of(ID, path);
    }

    @Override
    public void onInitializeClient() {
        Config.load();
        Music.init();

        KeyBinding.Category category = KeyBinding.Category.create(id("main"));
        superToolKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bix_maniac.super_tool", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, category));
        testKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bix_maniac.test_combat", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category));

        ClientTickEvents.START_CLIENT_TICK.register(SuperTool::beforeInput);
        ClientTickEvents.END_CLIENT_TICK.register(BixManiacClient::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(BixManiacClient::reset));
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(context -> Trajectories.render());
        HudElementRegistry.addLast(id("hud"), Hud::render);
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> MusicPanel.attach(screen));
    }

    private static void tick(MinecraftClient client) {
        if (client.player == null || client.world == null || client.isPaused()) return;
        while (superToolKey.wasPressed()) SuperTool.toggle(client);
        while (testKey.wasPressed()) Combat.toggleTest();
        SuperTool.tick(client);
        Combat.tick(client);
        Monitor.tick(client);
        Trajectories.tick(client);
        FallWarning.tick(client);
        Music.tick(client);
    }

    private static void reset() {
        Combat.end();
        SuperTool.reset();
        Monitor.reset();
        Trajectories.clear();
        FallWarning.reset();
        Toasts.clear();
    }
}
