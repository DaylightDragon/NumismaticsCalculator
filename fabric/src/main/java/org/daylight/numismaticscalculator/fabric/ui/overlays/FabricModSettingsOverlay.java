package org.daylight.numismaticscalculator.fabric.ui.overlays;

import org.daylight.numismaticscalculator.fabric.config.ConfigHandler;
import org.daylight.numismaticscalculator.replacements.IBooleanConfigValue;
import org.daylight.numismaticscalculator.replacements.IIntConfigValue;
import org.daylight.numismaticscalculator.ui.overlays.IModSettingsOverlay;

public class FabricModSettingsOverlay extends IModSettingsOverlay {
    @Override
    protected IBooleanConfigValue getConfigRequireShiftForTotalTooltip() {
        return ConfigHandler.requireShiftForTotalTooltip;
    }

    @Override
    protected IBooleanConfigValue getConfigShowControlPanel() {
        return ConfigHandler.showControlPanel;
    }

    @Override
    protected IBooleanConfigValue getConfigOverlayAnimationEnabled() {
        return ConfigHandler.overlayAnimationEnabled;
    }

    @Override
    protected IIntConfigValue getConfigOverlayAnimationDuration() {
        return ConfigHandler.overlayAnimationDuration;
    }

    @Override
    protected IBooleanConfigValue getConfigAdaptiveOverlayScale() {
        return ConfigHandler.adaptiveOverlayScale;
    }
}

