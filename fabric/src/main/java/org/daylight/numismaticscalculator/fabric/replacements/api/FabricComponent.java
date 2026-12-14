package org.daylight.numismaticscalculator.fabric.replacements.api;

import net.minecraft.network.chat.Component;
import org.daylight.numismaticscalculator.replacements.IComponent;
import org.daylight.numismaticscalculator.replacements.IMutableComponent;

public class FabricComponent implements IComponent {
    private final Component delegate;

    public FabricComponent(Component delegate) {
        this.delegate = delegate;
    }

    public Component getDelegate() {
        return delegate;
    }

    @Override
    public String getString() {
        return delegate.getString();
    }

    @Override
    public IMutableComponent copy() {
        return new FabricMutableComponent(delegate.copy());
    }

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
