package com.reelcraft;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class ReelcraftClient implements ClientModInitializer {
    private static KeyBinding startKey;
    private static KeyBinding stopKey;
    private static KeyBinding menuKey;

    @Override
    public void onInitializeClient() {
        Config.load();

        startKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.reelcraft.start", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, "category.reelcraft"));
        stopKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.reelcraft.stop", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_ALT, "category.reelcraft"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.reelcraft.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F8, "category.reelcraft"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (startKey.wasPressed()) {
                Recorder.start(client);
            }
            while (stopKey.wasPressed()) {
                Recorder.stop();
            }
            while (menuKey.wasPressed()) {
                if (!(client.currentScreen instanceof ReelcraftScreen)) {
                    client.setScreen(new ReelcraftScreen(client.currentScreen));
                }
            }
        });

        HudRenderCallback.EVENT.register((ctx, tickCounter) -> Toast.render(ctx));

        // zamkniecie gry w trakcie nagrywania = dokoncz plik, zeby sie dalo odtworzyc
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Recorder.stopAndWait());
    }
}
