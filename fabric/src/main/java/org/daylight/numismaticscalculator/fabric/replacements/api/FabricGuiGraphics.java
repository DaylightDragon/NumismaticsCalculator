package org.daylight.numismaticscalculator.fabric.replacements.api;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.daylight.numismaticscalculator.replacements.*;
import org.jetbrains.annotations.NotNull;

public class FabricGuiGraphics implements IGuiGraphics {
    private final GuiGraphics delegate;

    public FabricGuiGraphics(GuiGraphics delegate) {
        this.delegate = delegate;
    }

    public GuiGraphics getDelegate() {
        return delegate;
    }

    @Override
    public void drawString(@NotNull IFont font, @NotNull String text, int x, int y, int color) {
        if (!(font instanceof FabricFont fabricFont)) throw new IllegalArgumentException();
        delegate.drawString(fabricFont.getDelegate(), text, x, y, color, false);
    }

    @Override
    public void drawTexture(@NotNull IResourceLocation texture, int x, int y, int width, int height) {
        if (!(texture instanceof FabricResourceLocation fabricTexture)) throw new IllegalArgumentException();
        // GuiGraphics.blit(ResourceLocation, x, y, uOffset, vOffset, width, height, textureWidth, textureHeight)
        delegate.blit(fabricTexture.getDelegate(), x, y, 0f, 0f, width, height, width, height);
    }

    @Override
    public void blit(IResourceLocation image, int x, int y, int xOffset, int yOffset, int width, int height, int textureWidth, int textureHeight) {
        if (!(image instanceof FabricResourceLocation fabricTexture)) throw new IllegalArgumentException();
        delegate.blit(fabricTexture.getDelegate(), x, y, (float) xOffset, (float) yOffset, width, height, textureWidth, textureHeight);
    }

    @Override
    public void blit(IResourceLocation image, int x, int y, int xOffset, int yOffset, int width, int height) {
        if (!(image instanceof FabricResourceLocation fabricTexture)) throw new IllegalArgumentException();
        delegate.blit(fabricTexture.getDelegate(), x, y, (float) xOffset, (float) yOffset, width, height, width, height);
    }

    @Override
    public void blit(int x, int y, int i, int width, int height, ITextureAtlasSprite sprite) {
        if (!(sprite instanceof FabricTextureAtlasSprite atlasSprite)) throw new IllegalArgumentException();
        TextureAtlasSprite s = atlasSprite.getDelegate();

        delegate.blit(x, y, i, width, height, s);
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
