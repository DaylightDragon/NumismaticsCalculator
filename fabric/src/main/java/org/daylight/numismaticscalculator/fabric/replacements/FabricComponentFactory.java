package org.daylight.numismaticscalculator.fabric.replacements;

import net.minecraft.network.chat.Component;
import org.daylight.numismaticscalculator.fabric.replacements.api.FabricMutableComponent;
import org.daylight.numismaticscalculator.replacements.IComponentFactory;
import org.daylight.numismaticscalculator.replacements.IMutableComponent;

public class FabricComponentFactory implements IComponentFactory {
    @Override
    public IMutableComponent empty() {
        return new FabricMutableComponent(Component.empty());
    }

    @Override
    public IMutableComponent literal(String text) {
        return new FabricMutableComponent(Component.literal(text));
    }

    @Override
    public IMutableComponent translatable(String key) {
        return new FabricMutableComponent(Component.translatable(key));
    }

    @Override
    public IMutableComponent translatable(String key, Object... args) {
        return new FabricMutableComponent(Component.translatable(key, args));
    }
}
