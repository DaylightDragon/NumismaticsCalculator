package org.daylight.numismaticscalculator.forge.replacements.api;

import net.minecraft.network.chat.MutableComponent;
import org.daylight.numismaticscalculator.replacements.IComponent;
import org.daylight.numismaticscalculator.replacements.IMutableComponent;

public class ForgeMutableComponent extends ForgeComponent implements IMutableComponent {
    public ForgeMutableComponent(MutableComponent delegate) {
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
        if (!(component instanceof ForgeComponent forgeComponent)) {
            throw new IllegalArgumentException("Expected ForgeComponent");
        }
        getDelegate().append(forgeComponent.getDelegate());
        return this;
    }
}
