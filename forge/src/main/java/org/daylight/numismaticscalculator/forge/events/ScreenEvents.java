package org.daylight.numismaticscalculator.forge.events;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraftforge.client.event.ContainerScreenEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.daylight.numismaticscalculator.UiState;
import org.daylight.numismaticscalculator.forge.ModKeyBindings;
import org.daylight.numismaticscalculator.forge.replacements.api.ForgeGuiGraphics;
import org.daylight.numismaticscalculator.forge.replacements.api.ForgeRegisterListenersEvent;
import org.daylight.numismaticscalculator.forge.replacements.api.ForgeScreen;
import org.daylight.numismaticscalculator.forge.ui.ForgeSelectionRenderer;
import org.daylight.numismaticscalculator.forge.ui.screens.ForgeModSettingsScreenImpl;
import org.daylight.numismaticscalculator.replacements.IGuiGraphics;
import org.daylight.numismaticscalculator.replacements.IRegisterListenersEvent;
import org.daylight.numismaticscalculator.replacements.IScreen;
import org.daylight.numismaticscalculator.replacements.SingletonInstances;
import org.daylight.numismaticscalculator.ui.overlays.ICalculatorOverlay;

public class ScreenEvents {
    @SubscribeEvent
    public void onClientSetup(FMLClientSetupEvent event) {

    }

    /**
     * Container overlays must be drawn in the container foreground pass, which runs before the
     * tooltip is rendered. ScreenEvent.Render.Post fires after tooltips in 1.20.1, so drawing there
     * puts the overlay on top of item tooltips.
     */
    @SubscribeEvent
    public void onContainerScreenForeground(ContainerScreenEvent.Render.Foreground event) {
        IGuiGraphics abstractGraphics = new ForgeGuiGraphics(event.getGuiGraphics());
        AbstractContainerScreen<?> screen = event.getContainerScreen();
        float partialTick = Minecraft.getInstance().getFrameTime();

        // ContainerScreenEvent.Render.Foreground is fired while the pose is translated by
        // (guiLeft, guiTop). Our overlays use absolute screen coordinates, so undo that shift.
        var pose = event.getGuiGraphics().pose();
        pose.pushPose();
        pose.translate(-screen.getGuiLeft(), -screen.getGuiTop(), 0f);
        try {
            SingletonInstances.CALCULATOR_OVERLAY.render(abstractGraphics, partialTick, event.getMouseX(), event.getMouseY());
            ForgeSelectionRenderer.renderSelection(event.getGuiGraphics(), screen);
            SingletonInstances.GUI_MANAGER_OVERLAY.render(abstractGraphics, partialTick, event.getMouseX(), event.getMouseY());
        } finally {
            pose.popPose();
        }
    }

    /**
     * The settings overlay is part of the screen background: drawing it right after the background
     * keeps the screen title and the vanilla Back button on top of it instead of being covered.
     */
    @SubscribeEvent
    public void onScreenBackgroundRendered(ScreenEvent.BackgroundRendered event) {
        IGuiGraphics abstractGraphics = new ForgeGuiGraphics(event.getGuiGraphics());
        SingletonInstances.MOD_SETTINGS_OVERLAY.render(abstractGraphics, 0f,
                SingletonInstances.INPUT_UTILS.getMouseX(), SingletonInstances.INPUT_UTILS.getMouseY());
    }

    @SubscribeEvent
    public void onScreenInit(ScreenEvent.Init.Post event) {
        IRegisterListenersEvent abstractEvent = new ForgeRegisterListenersEvent(event);
        IScreen abstractScreen = new ForgeScreen(event.getScreen());

        if (SingletonInstances.CALCULATOR_OVERLAY.shouldRenderOnScreen(abstractScreen)) {
//            System.out.println("Relink main");
            SingletonInstances.CALCULATOR_OVERLAY.relinkListeners(abstractEvent);
            SingletonInstances.CALCULATOR_OVERLAY.updateOverlayPosition(abstractScreen);
        }
        if(SingletonInstances.GUI_MANAGER_OVERLAY.shouldRenderOnScreen(abstractScreen)) {
            SingletonInstances.GUI_MANAGER_OVERLAY.relinkListeners(abstractEvent);
            SingletonInstances.GUI_MANAGER_OVERLAY.updateOverlayPosition(abstractScreen);
        }
        if(SingletonInstances.MOD_SETTINGS_OVERLAY.shouldRenderOnScreen(abstractScreen)) {
            SingletonInstances.MOD_SETTINGS_OVERLAY.relinkListeners(abstractEvent);
            SingletonInstances.MOD_SETTINGS_OVERLAY.updateOverlayPosition(abstractScreen);
        }
    }

    @SubscribeEvent
    public void onScreenOpen(ScreenEvent.Opening event) {
//        Screen newScreen = event.getScreen();
        SingletonInstances.CALCULATOR_OVERLAY.onScreenChange(new ForgeScreen(event.getScreen()));
    }

    @SubscribeEvent
    public void onScreenClose(ScreenEvent.Closing event) {
        SingletonInstances.CALCULATOR_OVERLAY.onScreenClosed();
    }

    @SubscribeEvent
    public void onScreenKey(ScreenEvent.KeyPressed.Post event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?>) {
            InputConstants.Key key = InputConstants.getKey(event.getKeyCode(), event.getScanCode());
            if (ModKeyBindings.TOGGLE_GUI.isActiveAndMatches(key)) {
                SingletonInstances.GUI_MANAGER_OVERLAY.toggleMainOverlayState();
            }
            if (ModKeyBindings.MOD_SETTINGS.isActiveAndMatches(key)) {
                ForgeModSettingsScreenImpl.setAsScreen();
            }
        }
    }

    // Unused
    @SubscribeEvent
    public void onRenderOverlay(RenderGuiOverlayEvent.Post event) {
//        Minecraft mc = Minecraft.getInstance();
//        if(mc.screen == null) return;
////        if (event.getOverlay() != VanillaGuiOverlay.ALL) return;
//
////        CoinsCalculator.LOGGER.info(mc.screen.getClass().getSimpleName());
//        if (!(mc.screen instanceof InventoryScreen || mc.screen instanceof CreativeModeInventoryScreen)) return;
////        CoinsCalculator.LOGGER.info("INVENTORY");
//
//        int width = event.getWindow().getGuiScaledWidth();
//        int height = event.getWindow().getGuiScaledHeight();
//
//        int x = width / 2 + 10;  // пример позиции справа от игрока
//        int y = height / 2 - 20; // пример позиции выше центра
//
//        MainWidget.drawWidget(mc, event, x, y);
    }
}
