package org.daylight.numismaticscalculator.ui.overlays;

import org.daylight.numismaticscalculator.replacements.IGuiGraphics;

/**
 * Maps the calculator overlay's design-space (unscaled) coordinates onto the screen.
 * <p>
 * All layout code keeps working in design space: the panel is laid out at {@code (0, 0)} and the
 * viewport takes care of positioning and uniformly scaling it during rendering. Hit testing has to
 * go through {@link #toDesignX(double)} / {@link #toDesignY(double)} so clicks and hover match what
 * is drawn.
 */
public class OverlayViewport {
    private int x;
    private int y;
    private float scale = 1f;
    private int designWidth = 1;
    private int designHeight = 1;

    private boolean clipEnabled;
    private int clipX1;
    private int clipY1;
    private int clipX2;
    private int clipY2;

    public void copyFrom(OverlayViewport other) {
        this.x = other.x;
        this.y = other.y;
        this.scale = other.scale;
        this.designWidth = other.designWidth;
        this.designHeight = other.designHeight;
        this.clipEnabled = other.clipEnabled;
        this.clipX1 = other.clipX1;
        this.clipY1 = other.clipY1;
        this.clipX2 = other.clipX2;
        this.clipY2 = other.clipY2;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public float getScale() {
        return scale;
    }

    public int getDesignWidth() {
        return designWidth;
    }

    public int getDesignHeight() {
        return designHeight;
    }

    public void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public void setScale(float scale) {
        this.scale = scale;
    }

    public void setDesignSize(int designWidth, int designHeight) {
        this.designWidth = Math.max(1, designWidth);
        this.designHeight = Math.max(1, designHeight);
    }

    public void setClip(int x1, int y1, int x2, int y2) {
        this.clipX1 = x1;
        this.clipY1 = y1;
        this.clipX2 = x2;
        this.clipY2 = y2;
    }

    public void setClipEnabled(boolean clipEnabled) {
        this.clipEnabled = clipEnabled;
    }

    public boolean isClipEnabled() {
        return clipEnabled;
    }

    public int getClipY1() {
        return clipY1;
    }

    public int getClipY2() {
        return clipY2;
    }

    public int getScreenWidth() {
        return Math.max(1, Math.round(designWidth * scale));
    }

    public int getScreenHeight() {
        return Math.max(1, Math.round(designHeight * scale));
    }

    public int getScreenRight() {
        return x + getScreenWidth();
    }

    public int getScreenBottom() {
        return y + getScreenHeight();
    }

    public float toDesignX(double screenX) {
        return (float) ((screenX - x) / scale);
    }

    public float toDesignY(double screenY) {
        return (float) ((screenY - y) / scale);
    }

    /** Whether a screen-space point is inside the part of the overlay the player can actually see. */
    public boolean containsScreenPoint(double screenX, double screenY) {
        if (screenX < x || screenX > getScreenRight() || screenY < y || screenY > getScreenBottom()) return false;
        if (clipEnabled && (screenX < clipX1 || screenX > clipX2 || screenY < clipY1 || screenY > clipY2)) return false;
        return true;
    }

    /** Applies the transform and (optionally) the clipping rectangle to the underlying graphics. */
    public void apply(IGuiGraphics graphics) {
        if (clipEnabled && clipX2 > clipX1 && clipY2 > clipY1) {
            graphics.pushScissor(clipX1, clipY1, clipX2, clipY2);
        }
        graphics.pushPose();
        graphics.translate(x, y, 0);
        graphics.scale(scale, scale, 1f);
    }

    /** Reverts everything {@link #apply(IGuiGraphics)} changed. */
    public void reset(IGuiGraphics graphics) {
        graphics.popPose();
        if (clipEnabled && clipX2 > clipX1 && clipY2 > clipY1) {
            graphics.popScissor();
        }
    }
}
