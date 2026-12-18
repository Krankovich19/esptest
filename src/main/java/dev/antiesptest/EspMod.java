// Java 21, Fabric client mod, Minecraft 1.21.11
package dev.antiesptest;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class EspMod implements ClientModInitializer {
    private static KeyBinding menu_key;
    private static KeyBinding master_key;

    @Override
    public void onInitializeClient() {
        EspConfig.load();

        KeyBinding.Category cat = KeyBinding.Category.create(Identifier.of("esptest", "main"));
        menu_key = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.esptest.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, cat));
        master_key = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.esptest.master", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_CONTROL, cat));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu_key.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new EspScreen());
            }
            while (master_key.wasPressed()) {
                EspConfig.I.master = !EspConfig.I.master;
                EspConfig.save();
            }
            EspRenderer.tick(client);
        });

        HudElementRegistry.attachElementBefore(
            VanillaHudElements.CHAT,
            Identifier.of("esptest", "overlay"),
            EspRenderer::render);
    }
}
