package org.daylight.numismaticscalculator.neoforge.replacements.api;

import net.minecraft.client.gui.GuiGraphics;
import org.daylight.numismaticscalculator.replacements.IFont;
import org.daylight.numismaticscalculator.replacements.IGuiGraphics;
import org.daylight.numismaticscalculator.replacements.IResourceLocation;
import org.daylight.numismaticscalculator.replacements.ITextureAtlasSprite;

public class NeoForgeGuiGraphics implements IGuiGraphics {

    private final GuiGraphics delegate;

    public NeoForgeGuiGraphics(GuiGraphics delegate) {
        this.delegate = delegate;
    }

    public GuiGraphics getDelegate() {
        return delegate;
    }

    @Override
    public void drawString(IFont font, String text, int x, int y, int color) {
        if (!(font instanceof NeoForgeFont neoForgeFont)) throw new IllegalArgumentException();
        delegate.drawString(neoForgeFont.getDelegate(), text, x, y, color);
    }

    @Override
    public void drawTexture(IResourceLocation texture, int x, int y, int width, int height) {
        if (!(texture instanceof NeoForgeResourceLocation forgeTexture)) throw new IllegalArgumentException();
        delegate.blit(forgeTexture.getDelegate(), x, y, 0, 0, width, height, width, height);
    }

    @Override
    public void blit(IResourceLocation image, int x, int y, int xOffset, int yOffset, int width, int height, int textureWidth, int textureHeight) {
        if(!(image instanceof NeoForgeResourceLocation resourceLocation)) throw new IllegalArgumentException();
        delegate.blit(resourceLocation.getDelegate(), x, y, xOffset, yOffset, width, height, textureWidth, textureHeight);
    }

    @Override
    public void blit(IResourceLocation image, int x, int y, int xOffset, int yOffset, int width, int height) {
        if(!(image instanceof NeoForgeResourceLocation resourceLocation)) throw new IllegalArgumentException();
        delegate.blit(resourceLocation.getDelegate(), x, y, xOffset, yOffset, width, height);
    }

    @Override
    public void blit(int x, int y, int blitOffset, int width, int height, ITextureAtlasSprite image) {
        if (!(image instanceof NeoForgeTextureAtlasSprite textureAtlasSprite)) throw new IllegalArgumentException();
        delegate.blit(x, y, blitOffset, width, height, textureAtlasSprite.getDelegate());
    }

    @Override
    public Object pose() {
        return delegate.pose();
    }

    @Override
    public void pushPose() {
        delegate.pose().pushPose();
    }

    @Override
    public void popPose() {
        delegate.pose().popPose();
    }

    @Override
    public void translate(double x, double y, double z) {
        delegate.pose().translate((float) x, (float) y, (float) z);
    }

    @Override
    public void scale(float x, float y, float z) {
        delegate.pose().scale(x, y, z);
    }

    @Override
    public void pushScissor(int x1, int y1, int x2, int y2) {
        delegate.enableScissor(x1, y1, x2, y2);
    }

    @Override
    public void popScissor() {
        delegate.disableScissor();
    }
}
