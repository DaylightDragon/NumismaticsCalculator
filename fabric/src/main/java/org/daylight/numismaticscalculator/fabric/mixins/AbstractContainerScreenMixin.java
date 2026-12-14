package org.daylight.numismaticscalculator.fabric.mixins;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.daylight.numismaticscalculator.fabric.replacements.api.FabricGuiGraphics;
import org.daylight.numismaticscalculator.fabric.replacements.api.FabricScreen;
import org.daylight.numismaticscalculator.replacements.IScreen;
import org.daylight.numismaticscalculator.replacements.SingletonInstances;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws the calculator overlay and control buttons after the container screen content but before
 * the deferred tooltip is rendered (Screen.renderWithTooltip draws tooltips after Screen.render),
 * so tooltips always stay on top of the overlay. Fabric's ScreenEvents.afterRender runs after
 * renderWithTooltip and would draw the overlay on top of item tooltips instead.
 */
@Mixin(AbstractContainerScreen.class)
public class AbstractContainerScreenMixin {
    @Inject(method = "render", at = @At("TAIL"))
    public void renderOverlays(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        IScreen abstractScreen = new FabricScreen(screen);
        FabricGuiGraphics graphics = new FabricGuiGraphics(guiGraphics);

        if (SingletonInstances.CALCULATOR_OVERLAY != null
                && SingletonInstances.CALCULATOR_OVERLAY.shouldRenderOnScreen(abstractScreen)) {
            SingletonInstances.CALCULATOR_OVERLAY.render(graphics, partialTick, mouseX, mouseY);
        }
        if (SingletonInstances.GUI_MANAGER_OVERLAY != null) {
            SingletonInstances.GUI_MANAGER_OVERLAY.render(graphics, partialTick, mouseX, mouseY);
        }
    }
}
