package org.daylight.numismaticscalculator.forge.ui.overlays;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import org.daylight.numismaticscalculator.UiState;
import org.daylight.numismaticscalculator.forge.config.ConfigData;
import org.daylight.numismaticscalculator.forge.replacements.api.ForgeAbstractContainerScreen;
import org.daylight.numismaticscalculator.forge.replacements.api.ForgeGuiGraphics;
import org.daylight.numismaticscalculator.forge.replacements.api.ForgeScreen;
import org.daylight.numismaticscalculator.forge.replacements.api.ForgeSlot;
import org.daylight.numismaticscalculator.forge.ui.ForgeSelectionRenderer;
import org.daylight.numismaticscalculator.replacements.*;
import org.daylight.numismaticscalculator.ui.overlays.ICalculatorOverlay;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ForgeCalculatorOverlay extends ICalculatorOverlay {
    @Override
    public boolean shouldRenderOnScreen(IScreen screenOriginal) {
        if(!(screenOriginal instanceof ForgeScreen forgeScreen)) throw new IllegalArgumentException();
        Screen screen = forgeScreen.getDelegate();

        return screen instanceof AbstractContainerScreen;
    }

    @Override
    public void render(@NotNull IGuiGraphics guiGraphics, float partialTick, Integer mouseX, Integer mouseY) {
        if(!(guiGraphics instanceof ForgeGuiGraphics forgeGraphics)) throw new IllegalArgumentException();

        if(!UiState.coinCalculatorOverlayActive) return;
        if (shouldRenderOnScreen(new ForgeScreen(Minecraft.getInstance().screen))) {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) Minecraft.getInstance().screen;
            IAbstractContainerScreen<?> abstractScreen = new ForgeAbstractContainerScreen<>(screen);
            if (mainFloatingPanel == null) {
                init(abstractScreen);
            }
            ForgeSelectionRenderer.renderSelection(forgeGraphics.getDelegate(), screen);
            setPositionAnimationDuration(ConfigData.overlayAnimationDuration.get());

            if (mainFloatingPanel != null) {
                Minecraft mc = Minecraft.getInstance();
                if (mouseX == null)
                    mouseX = (int) (mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getWidth());
                if (mouseY == null)
                    mouseY = (int) (mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getHeight());

                renderPanel(guiGraphics, abstractScreen, mouseX, mouseY, partialTick);
            }
        }
    }

    @Override
    protected boolean isAdaptiveScaleEnabled() {
        return ConfigData.adaptiveOverlayScale.get();
    }

    @Override
    protected boolean isPositionAnimationEnabled() {
        return ConfigData.overlayAnimationEnabled.get();
    }

    @Override
    protected boolean isSlotValidForSelection(IAbstractContainerScreen<?> screenOrig, ISlot slotOrig) {
        if(!(slotOrig instanceof ForgeSlot forgeSlot)) return false;
        Slot slot = forgeSlot.getDelegate();
        if(slot == null) return false;

        // Player inventory: only main inventory (0-26) and hotbar (27-35); skip armor (36-39) and offhand (40).
        // getSlotIndex() is used instead of getContainerSlot() because creative inventory wraps the
        // player inventory in SlotWrapper, which only delegates getSlotIndex() to the real slot.
        if(slot.container instanceof Inventory) {
            return slot.getSlotIndex() >= 0 && slot.getSlotIndex() < 36;
        }

        // Crafting grids and their result slots are not storage.
        if(slot.container instanceof CraftingContainer || slot.container instanceof ResultContainer) return false;

        // Creative item palette and trash slot use a SimpleContainer too, but they are not real storage.
        if(screenOrig instanceof ForgeAbstractContainerScreen<?> abstractScreen
                && abstractScreen.getDelegate() instanceof CreativeModeInventoryScreen) {
            return false;
        }

        // Anything else (chests, barrels, shulkers, hoppers, machines, custom backpack containers)
        // is allowed, so modded grids of any width work; selection is done by slot coordinates.
        return true;
    }

    @Override
    public List<ISlot> getPlayerInventorySlots(IAbstractContainerScreen<?> screenOrig) {
        if(!(screenOrig instanceof ForgeAbstractContainerScreen<?> forgeAbstractContainerScreen)) throw new IllegalArgumentException();
        AbstractContainerScreen<?> screen = forgeAbstractContainerScreen.getDelegate();

        AbstractContainerMenu menu = screen.getMenu();
        List<ISlot> slots = new ArrayList<>(Collections.nCopies(Inventory.INVENTORY_SIZE, null));
        for(Slot slot : menu.slots) {
            if(slot.container instanceof Inventory inventory) {
                slots.set(inventory.items.indexOf(slot.getItem()), new ForgeSlot(slot));
            }
        }
        return slots;
    }

    /**
     * Slot identity used by the selection is the position in the menu's slot list. It is unique for
     * every slot in a screen regardless of how many containers of the same type it has, and does
     * not depend on grid width or slot ordering.
     */
    @Override
    public int getRealSlotIndex(IAbstractContainerScreen<?> screenOrig, ISlot slotOrig, Class<?> overwriteTargetClass) {
        if(!(screenOrig instanceof ForgeAbstractContainerScreen<?> abstractScreen)) throw new IllegalArgumentException();
        AbstractContainerScreen<?> screen = abstractScreen.getDelegate();

        if(!(slotOrig instanceof ForgeSlot forgeSlot)) return -1;
        Slot slot = forgeSlot.getDelegate();
        if(slot == null) return -1;
        return screen.getMenu().slots.indexOf(slot);
    }

    @Override
    public ISlot getRealInventorySlot(IAbstractContainerScreen<?> screenOrig, int slotIndex) {
        if(!(screenOrig instanceof ForgeAbstractContainerScreen<?> abstractScreen)) throw new IllegalArgumentException();
        AbstractContainerScreen<?> screen = abstractScreen.getDelegate();

        List<Slot> slots = screen.getMenu().slots;
        if(slotIndex < 0 || slotIndex >= slots.size()) return null;
        return new ForgeSlot(slots.get(slotIndex));
    }

    @Override
    public void requestInventorySnapshot() {
        SingletonInstances.MINECRAFT_UTILS.execute(() ->
                backgroundProcessor.submit(() ->
                        processInventory(SingletonInstances.MINECRAFT_UTILS.getInventoryItems())));
    }
}
