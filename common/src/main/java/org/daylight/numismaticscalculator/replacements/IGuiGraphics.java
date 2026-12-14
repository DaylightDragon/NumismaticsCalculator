package org.daylight.numismaticscalculator.replacements;

import org.jetbrains.annotations.NotNull;

public interface IGuiGraphics {
    void drawString(@NotNull IFont font, @NotNull String text, int x, int y, int color);
    void drawTexture(@NotNull IResourceLocation texture, int x, int y, int width, int height);
    void blit(IResourceLocation image, int x, int y, int xOffset, int yOffset, int width, int height, int textureWidth, int textureHeight);
    void blit(IResourceLocation image, int x, int y, int xOffset, int yOffset, int width, int height);
    void blit(int x, int y, int i, int width, int height, ITextureAtlasSprite image);

    Object pose();

    void pushPose();

    void popPose();

    void translate(double x, double y, double z);

    void scale(float x, float y, float z);

    void pushScissor(int x1, int y1, int x2, int y2);

    void popScissor();
}
