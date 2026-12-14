package org.daylight.numismaticscalculator.fabric;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import org.daylight.numismaticscalculator.fabric.client.CoinsCalculator;
import org.daylight.numismaticscalculator.fabric.ui.FabricModSettingsScreenImpl;
import org.daylight.numismaticscalculator.replacements.SingletonInstances;
import org.lwjgl.glfw.GLFW;

public class ModKeyBindings {
    public static KeyMapping TOGGLE_GUI;
    public static KeyMapping MOD_SETTINGS;

    private static boolean prevToggleDown = false;
    private static boolean prevSettingsDown = false;

    public static void register() {
        TOGGLE_GUI = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key." + CoinsCalculator.MOD_ID + ".toggle_overlay",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                "key.categories." + CoinsCalculator.MOD_ID
        ));

        MOD_SETTINGS = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key." + CoinsCalculator.MOD_ID + ".mod_settings",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                "key.categories." + CoinsCalculator.MOD_ID
        ));

        // Обработка нажатий
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client == null || client.getWindow() == null) return;
            long window = client.getWindow().getWindow();

            if(client.screen instanceof KeyBindsScreen || isTextFieldFocused(client)) return;

            // TOGGLE GUI
            InputConstants.Key toggleBound = KeyBindingHelper.getBoundKeyOf(TOGGLE_GUI);
            if (toggleBound.getType() == InputConstants.Type.KEYSYM && toggleBound.getValue() != -1) {
                boolean down = InputConstants.isKeyDown(window, toggleBound.getValue());
                if (down && !prevToggleDown && !isTextFieldFocused(client)) {
                    SingletonInstances.GUI_MANAGER_OVERLAY.toggleMainOverlayState();
                }
                prevToggleDown = down;
            }

            // MOD SETTINGS
            InputConstants.Key settingsBound = KeyBindingHelper.getBoundKeyOf(MOD_SETTINGS);
            if (settingsBound.getType() == InputConstants.Type.KEYSYM && settingsBound.getValue() != -1) {
                boolean down = InputConstants.isKeyDown(window, settingsBound.getValue());
                if (down && !prevSettingsDown && !isTextFieldFocused(client)) {
                    FabricModSettingsScreenImpl.setAsScreen();
                }
                prevSettingsDown = down;
            }
        });


    }

    private static boolean isTextFieldFocused(Minecraft client) {
        if (client.screen == null) return false;
        return client.screen.getFocused() instanceof net.minecraft.client.gui.components.EditBox;
        // delegate.isFocused()
    }
}
