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
        super(Component.translatable("gui.numismaticscalculator.settings.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.addRenderableWidget(Button.builder(Component.translatable("gui.numismaticscalculator.settings.back"), b -> {
            handleClosing();
        }).pos(this.width / 2 - 50, this.height - 40).size(100, 20).build());
    }

    private void handleClosing() {
        if(parent != null) Minecraft.getInstance().setScreen(parent);
        else super.onClose();
        ConfigHandler.CONFIG.save();
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        this.renderBackground(graphics);
        // Draw the mod settings panel between the background and the screen title/widgets.
        SingletonInstances.MOD_SETTINGS_OVERLAY.render(new FabricGuiGraphics(graphics), delta, mouseX, mouseY);
        graphics.drawString(this.font, this.title, (this.width - this.font.width(this.title)) / 2, 20, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        handleClosing();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
