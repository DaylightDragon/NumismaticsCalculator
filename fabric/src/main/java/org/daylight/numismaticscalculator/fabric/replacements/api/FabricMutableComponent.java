package org.daylight.numismaticscalculator.fabric.replacements.api;

import net.minecraft.network.chat.MutableComponent;
import org.daylight.numismaticscalculator.replacements.IComponent;
import org.daylight.numismaticscalculator.replacements.IMutableComponent;

public class FabricMutableComponent extends FabricComponent implements IMutableComponent {
    public FabricMutableComponent(MutableComponent delegate) {
        super(delegate);
    }

    @Override
    public MutableComponent getDelegate() {
        return (MutableComponent) super.getDelegate();
    }

    @Override
    public IMutableComponent append(String text) {
        getDelegate().append(text);
        return this;
    }

    @Override
    public IMutableComponent append(IComponent component) {
        if (!(component instanceof FabricComponent fabricComponent)) {
            throw new IllegalArgumentException("Expected FabricComponent");
        }
        getDelegate().append(fabricComponent.getDelegate());
        return this;
    }
}
