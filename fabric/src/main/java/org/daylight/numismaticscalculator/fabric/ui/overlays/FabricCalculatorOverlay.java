package org.daylight.numismaticscalculator.fabric.ui.overlays;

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
import org.daylight.numismaticscalculator.fabric.config.ConfigHandler;
import org.daylight.numismaticscalculator.fabric.replacements.api.FabricAbstractContainerScreen;
import org.daylight.numismaticscalculator.fabric.replacements.api.FabricGuiGraphics;
import org.daylight.numismaticscalculator.fabric.replacements.api.FabricScreen;
import org.daylight.numismaticscalculator.fabric.replacements.api.FabricSlot;
import org.daylight.numismaticscalculator.fabric.ui.FabricSelectionRenderer;
import org.daylight.numismaticscalculator.replacements.*;
import org.daylight.numismaticscalculator.ui.overlays.ICalculatorOverlay;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class FabricCalculatorOverlay extends ICalculatorOverlay {
    @Override
    public boolean shouldRenderOnScreen(IScreen screenOriginal) {
        if(!(screenOriginal instanceof FabricScreen FabricScreen)) throw new IllegalArgumentException();
        Screen screen = FabricScreen.getDelegate();

        return screen instanceof AbstractContainerScreen<?>;
    }

    @Override
    public void render(@NotNull IGuiGraphics guiGraphics, float partialTick, Integer mouseX, Integer mouseY) {
        if(!(guiGraphics instanceof FabricGuiGraphics forgeGraphics)) throw new IllegalArgumentException();

//        System.out.println(UiState.coinCalculatorOverlayActive);
        if(!UiState.coinCalculatorOverlayActive) return;
        if (shouldRenderOnScreen(new FabricScreen(Minecraft.getInstance().screen))) {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) Minecraft.getInstance().screen;
            IAbstractContainerScreen<?> abstractScreen = new FabricAbstractContainerScreen<>(screen);
            if (mainFloatingPanel == null) {
                init(abstractScreen);
            }
            FabricSelectionRenderer.renderSelection(forgeGraphics.getDelegate(), screen);
//            System.out.println("runPositionAnimation");
            setPositionAnimationDuration(ConfigHandler.overlayAnimationDuration.get());

//            System.out.println(mainFloatingPanel);
            if (mainFloatingPanel != null) {
                Minecraft mc = Minecraft.getInstance();
                if (mouseX == null) mouseX = SingletonInstances.INPUT_UTILS.getMouseX();
                if (mouseY == null) mouseY = SingletonInstances.INPUT_UTILS.getMouseY();

//                System.out.println("Rendering actual ui");
                renderPanel(guiGraphics, abstractScreen, mouseX, mouseY, partialTick);
            }
        }
    }

    @Override
    protected boolean isAdaptiveScaleEnabled() {
        return ConfigHandler.adaptiveOverlayScale.get();
    }

    @Override
    protected boolean isPositionAnimationEnabled() {
        return ConfigHandler.overlayAnimationEnabled.get();
    }

    @Override
    protected boolean isSlotValidForSelection(IAbstractContainerScreen<?> screenOrig, ISlot slotOrig) {
        if(slotOrig == null) return false;
        if(!(slotOrig instanceof FabricSlot fabricSlot)) return false;
        Slot slot = fabricSlot.getDelegate();
        if(slot == null) return false;

        // Player inventory: only main inventory (0-26) and hotbar (27-35); skip armor (36-39) and offhand (40).
        if(slot.container instanceof Inventory) {
            Slot realSlot = unwrapCreativeSlot(slot);
            return realSlot.getContainerSlot() >= 0 && realSlot.getContainerSlot() < 36;
        }

        // Crafting grids and their result slots are not storage.
        if(slot.container instanceof CraftingContainer || slot.container instanceof ResultContainer) return false;

        // Creative item palette and trash slot use a SimpleContainer too, but they are not real storage.
        if(screenOrig instanceof FabricAbstractContainerScreen<?> abstractScreen
                && abstractScreen.getDelegate() instanceof CreativeModeInventoryScreen) {
            return false;
        }

        // Anything else (chests, barrels, shulkers, hoppers, machines, custom backpack containers)
        // is allowed, so modded grids of any width work; selection is done by slot coordinates.
        return true;
    }

    /**
     * In creative mode the "Inventory" tab replaces the menu slots with SlotWrapper objects around
     * the real InventoryMenu slots. A SlotWrapper stores its menu slot id in the container-slot
     * field, so it has to be mapped back to the wrapped slot to know which inventory slot it is.
     */
    private static Slot unwrapCreativeSlot(Slot slot) {
        if(!slot.getClass().getName().endsWith("CreativeModeInventoryScreen$SlotWrapper")) return slot;
        var player = Minecraft.getInstance().player;
        if(player == null) return slot;
        int menuSlot = slot.getContainerSlot();
        if(menuSlot < 0 || menuSlot >= player.inventoryMenu.slots.size()) return slot;
        return player.inventoryMenu.slots.get(menuSlot);
    }

    @Override
    public List<ISlot> getPlayerInventorySlots(IAbstractContainerScreen<?> screenOrig) {
        if(!(screenOrig instanceof FabricAbstractContainerScreen<?> forgeAbstractContainerScreen)) throw new IllegalArgumentException();
        AbstractContainerScreen<?> screen = forgeAbstractContainerScreen.getDelegate();

        AbstractContainerMenu menu = screen.getMenu();
        List<ISlot> slots = new ArrayList<>(Collections.nCopies(menu.slots.size(), null));
        for(Slot slot : menu.slots) {
            if(slot.container instanceof Inventory playerInventory) {
                slots.set(playerInventory.items.indexOf(slot.getItem()), new FabricSlot(slot));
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
        if(!(screenOrig instanceof FabricAbstractContainerScreen<?> abstractScreen)) throw new IllegalArgumentException();
        AbstractContainerScreen<?> screen = abstractScreen.getDelegate();

        if(!(slotOrig instanceof FabricSlot fabricSlot)) return -1;
        Slot slot = fabricSlot.getDelegate();
        if(slot == null) return -1;
        return screen.getMenu().slots.indexOf(slot);
    }

    @Override
    public ISlot getRealInventorySlot(IAbstractContainerScreen<?> screenOrig, int slotIndex) {
        if(!(screenOrig instanceof FabricAbstractContainerScreen<?> abstractScreen)) throw new IllegalArgumentException();
        AbstractContainerScreen<?> screen = abstractScreen.getDelegate();

        List<Slot> slots = screen.getMenu().slots;
        if(slotIndex < 0 || slotIndex >= slots.size()) return null;
        return new FabricSlot(slots.get(slotIndex));
    }

    @Override
    public void requestInventorySnapshot() {
        SingletonInstances.MINECRAFT_UTILS.execute(() ->
                backgroundProcessor.submit(() ->
                        processInventory(SingletonInstances.MINECRAFT_UTILS.getInventoryItems())));
    }
}
