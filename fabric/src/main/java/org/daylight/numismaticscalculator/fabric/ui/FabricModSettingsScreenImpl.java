package org.daylight.numismaticscalculator.fabric.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.daylight.numismaticscalculator.fabric.config.ConfigHandler;
import org.daylight.numismaticscalculator.fabric.replacements.api.FabricGuiGraphics;
import org.daylight.numismaticscalculator.replacements.SingletonInstances;
import org.jetbrains.annotations.NotNull;

public class FabricModSettingsScreenImpl extends Screen {
    private final Screen parent;

    public static void setAsScreen() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof FabricModSettingsScreenImpl) return;
        mc.setScreen(new FabricModSettingsScreenImpl(mc.screen));
    }

    public FabricModSettingsScreenImpl(Screen parent) {
        super(Component.literal("Calculator Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.addRenderableWidget(Button.builder(Component.literal("Back"), b -> {
            Minecraft.getInstance().setScreen(parent);
            ConfigHandler.CONFIG.save();
        }).pos(this.width / 2 - 50, this.height - 40).size(100, 20).build());
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderBackground(graphics, mouseX, mouseY, delta);
        // Draw the mod settings panel between the blurred background and the screen widgets.
        SingletonInstances.MOD_SETTINGS_OVERLAY.render(new FabricGuiGraphics(graphics), delta, mouseX, mouseY);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        // Screen.render() calls renderBackground() (which also draws the settings panel) and then
        // renders the widgets; the title is drawn last so neither the blur nor the panel covers it.
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawString(this.font, this.title, (this.width - this.font.width(this.title)) / 2, 20, 0xFFFFFF);
    }

    @Override
    public void onClose() {
        super.onClose();
        ConfigHandler.CONFIG.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
