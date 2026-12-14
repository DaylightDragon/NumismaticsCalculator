package org.daylight.numismaticscalculator.ui.overlays;

import org.daylight.numismaticscalculator.ModColors;
import org.daylight.numismaticscalculator.UiState;
import org.daylight.numismaticscalculator.replacements.*;
import org.daylight.numismaticscalculator.ui.UIUpdateRequests;
import org.daylight.numismaticscalculator.ui.elements.*;
import org.daylight.numismaticscalculator.util.CoinChangeLimited;
import org.daylight.numismaticscalculator.util.tuples.Quartet;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;

public abstract class ICalculatorOverlay implements IOverlay {
    protected UIPanel mainFloatingPanel;
    UIVerticalLayout modesAndStackPanel;
    protected UIStackLayout pagesStackPanel;
    final AtomicReference<UIAxisLayout> modesPanel = new AtomicReference<>();
    protected UIVerticalLayout page1VLayout;
    protected UIVerticalLayout page2VLayout;
    protected UIEditBox conversionInput;
    protected UIButton selectSwitchBtn;
    protected Quartet<Integer, Integer, Integer, Integer> lastOverlayPosition = new Quartet<>(0, 0, 0, 0);

    public Quartet<Integer, Integer, Integer, Integer> getLastOverlayPosition() {
        return lastOverlayPosition;
    }

    private float fontScaleText = 1.0f; // 0.7f;
    private float fontScaleTitle = 1.0f; // 0.9f;
    private float fontScaleButton = 1.0f; // 0.8f;

    public void setOverlayActive(boolean value) {
        if(mainFloatingPanel != null) {
            mainFloatingPanel.setEnabled(value);
        }
    }

    public boolean isInitialized() {
        return mainFloatingPanel != null;
    }

    public abstract boolean shouldRenderOnScreen(IScreen screen);

    //    @Override
    public abstract void render(@NotNull IGuiGraphics IGuiGraphics, float partialTick, Integer mouseX, Integer mouseY);

    public void updateLayout() {
        if(mainFloatingPanel != null) mainFloatingPanel.layoutElements();
    }

    protected final OverlayViewport viewport = new OverlayViewport();
    private int viewportY = Integer.MIN_VALUE;
    private boolean viewportInitialized = false;

    // Smoothing state. The overlay position follows the live layout target every frame instead of
    // travelling to a Y that was frozen when the tab was clicked: the second page only settles its
    // height a frame or two later, and a stale target used to end with a visible snap.
    private int animationDurationMs = 0;
    private long lastFrameNanos = 0;
    private float animatedDesignHeight = 1f;

    private static final int VIEWPORT_MARGIN = 4;
    private static final int VIEWPORT_GAP_TO_INVENTORY = 10;
    private static final float MIN_VIEWPORT_SCALE = 0.2f;

    /** Runtime switch: shrink the overlay so it fits into the free space left of the inventory. */
    protected abstract boolean isAdaptiveScaleEnabled();

    /** Runtime switch: animate the overlay when its height changes between pages. */
    protected abstract boolean isPositionAnimationEnabled();

    public OverlayViewport getViewport() {
        return viewport;
    }

    /** Bottom edge of the overlay as it is actually drawn, in screen coordinates. */
    public int getOverlayScreenBottom() {
        if(!viewportInitialized) return 0;
        return viewport.getY() + Math.max(1, Math.round(animatedDesignHeight * viewport.getScale()));
    }

    /**
     * Computes where the overlay should be drawn. The panel keeps its own (design) size; only the
     * viewport scale changes, so every element - text, buttons, icons - shrinks by the same factor.
     */
    protected OverlayViewport computeTargetViewport(IAbstractContainerScreen<?> screen) {
        int designWidth = Math.max(1, mainFloatingPanel.getPreferredWidth());
        int designHeight = Math.max(1, mainFloatingPanel.getPreferredHeight());
        // Scale must not depend on the active page or on the currently visible conversion rows,
        // otherwise the whole overlay would resize (and its width would jump) when switching tabs.
        int scaleDesignWidth = quantizeWidth(designWidth);
        int scaleDesignHeight = getStableDesignHeight();

        int screenWidth = screen.width();
        int screenHeight = screen.height();
        int guiLeft = screen.getGuiLeft();

        int availX = VIEWPORT_MARGIN;
        int availY = VIEWPORT_MARGIN;
        int availRight = Math.max(availX + 1, guiLeft - VIEWPORT_MARGIN);
        int availBottom = Math.max(availY + 1, screenHeight - VIEWPORT_MARGIN);

        boolean adaptive = isAdaptiveScaleEnabled();
        float scale = 1f;
        if (adaptive) {
            float byWidth = (availRight - availX) / (float) scaleDesignWidth;
            float byHeight = (availBottom - availY) / (float) scaleDesignHeight;
            scale = Math.min(1f, Math.min(byWidth, byHeight));
            if (scale < MIN_VIEWPORT_SCALE) scale = MIN_VIEWPORT_SCALE;
            scale = snapScaleDown(scale);
        }

        OverlayViewport result = new OverlayViewport();
        result.setScale(scale);
        result.setDesignSize(designWidth, designHeight);

        int scaledWidth = result.getScreenWidth();
        int scaledHeight = result.getScreenHeight();

        int x = guiLeft - VIEWPORT_GAP_TO_INVENTORY - scaledWidth;
        if (x < availX) x = availX;

        int y = (screenHeight - scaledHeight) / 2;
        if (y < availY) y = availY;
        if (y + scaledHeight > availBottom) y = Math.max(availY, availBottom - scaledHeight);

        result.setPosition(x, y);

        if (adaptive) {
            result.setClip(availX, availY, availRight, availBottom);
            result.setClipEnabled(true);
        }

        return result;
    }

    /** 1/32 steps: keeps the visual size stable while never growing beyond the available space. */
    private static float snapScaleDown(float scale) {
        float snapped = (float) Math.floor(scale * 32f) / 32f;
        if (snapped < 0.05f) return scale;
        return snapped;
    }

    /** Rounds the width used for scaling up to a coarse grid so coin totals do not resize the overlay. */
    private static int quantizeWidth(int width) {
        return ((width + 15) / 16) * 16;
    }

    /**
     * Tallest possible version of the overlay: the real height with the overhead of the root panel
     * plus the tallest of both pages (including conversion rows that are currently hidden).
     */
    private int getStableDesignHeight() {
        int current = Math.max(1, mainFloatingPanel.getPreferredHeight());
        if (pagesStackPanel == null || page1VLayout == null || page2VLayout == null) return current;

        int stackCurrent = pagesStackPanel.getPreferredHeight();
        int tallestPage = Math.max(page1VLayout.getMaxPreferredHeight(), page2VLayout.getMaxPreferredHeight());
        return Math.max(1, current - stackCurrent + tallestPage);
    }

    /** Called by the platform overlay every frame: how long the overlay should take to settle. */
    protected void setPositionAnimationDuration(int durationMs) {
        this.animationDurationMs = Math.max(0, durationMs);
    }

    /**
     * Moves the viewport towards the target with an exponential (frame-rate independent) soft-follow.
     * Like the old animation it takes roughly {@code animationDurationMs} to settle, but it reacts to
     * a target that changes mid-flight instead of jumping when the page finally lays out.
     */
    private void updateAnimatedPose(OverlayViewport target) {
        int targetY = target.getY();
        int targetHeight = target.getDesignHeight();

        long now = System.nanoTime();
        float dtMs = lastFrameNanos == 0 ? 16f : Math.min(200f, (now - lastFrameNanos) / 1_000_000f);
        lastFrameNanos = now;

        if(!viewportInitialized || !isPositionAnimationEnabled() || animationDurationMs <= 0) {
            viewportY = targetY;
            animatedDesignHeight = targetHeight;
            viewportInitialized = true;
            return;
        }

        // ~95% of the distance is covered by the time the configured duration has elapsed.
        float timeConstant = Math.max(16f, animationDurationMs / 3f);
        float k = 1f - (float) Math.exp(-dtMs / timeConstant);

        viewportY += Math.round((targetY - viewportY) * k);
        if(Math.abs(targetY - viewportY) <= 1) viewportY = targetY;

        animatedDesignHeight += (targetHeight - animatedDesignHeight) * k;
        if(Math.abs(targetHeight - animatedDesignHeight) < 0.5f) animatedDesignHeight = targetHeight;
    }

    /**
     * Draws the overlay through the viewport transform. Mouse coordinates are converted back to
     * design space so hover states and clicks stay aligned with what is on screen.
     */
    protected void renderPanel(IGuiGraphics graphics, IAbstractContainerScreen<?> screen, Integer mouseX, Integer mouseY, float partialTick) {
        if(mainFloatingPanel == null) return;

        OverlayViewport target = computeTargetViewport(screen);
        updateAnimatedPose(target);

        target.setPosition(target.getX(), viewportY);
        viewport.copyFrom(target);

        int designMouseX = Math.round(viewport.toDesignX(mouseX == null ? 0 : mouseX));
        int designMouseY = Math.round(viewport.toDesignY(mouseY == null ? 0 : mouseY));
        if (mouseX == null || mouseY == null || !viewport.containsScreenPoint(mouseX, mouseY)) {
            // Keep hover states off when the mouse is outside the (possibly clipped) overlay.
            designMouseX = -10000;
            designMouseY = -10000;
        }

        viewport.apply(graphics);
        try {
            mainFloatingPanel.render(graphics, designMouseX, designMouseY, partialTick);
        } finally {
            viewport.reset(graphics);
        }

        lastOverlayPosition = new Quartet<>(viewport.getX(), viewport.getY(), viewport.getScreenWidth(),
                Math.max(1, getOverlayScreenBottom() - viewport.getY()));
        if(SingletonInstances.GUI_MANAGER_OVERLAY != null) {
            SingletonInstances.GUI_MANAGER_OVERLAY.updateOverlayPosition(screen);
        }
    }

    private void updateVisibilityIfAvailable(UIElement el, int amountNow) {
        el.setEnabled(amountNow > 0);
    }

    public void setConversionText(UIText text, IComponent name, int amount) {
//        updateVisibilityIfAvailable(text, amount);
        if(amount > 0) text.setText(SingletonInstances.COMPONENTS.literal(amount + " * ").append(name));
    }

    private void onConversionTextUpdate(String text) {
        if(text.isBlank()) text = "0";
        int value;
        try {
            value = Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return;
        }
        UiState.conversionValue = value;

        int[] values = {4096, 512, 64, 16, 8, 1};

        CoinChangeLimited.Result res;

//        System.out.println("Method " + UiState.conversionModeUseAvailable);

        if(UiState.conversionModeUseAvailable) {
            int i = 0;
            int[] types = new int[UiState.inventorySnapshotCoinsAmounts.size()];
            int[] amounts = new int[UiState.inventorySnapshotCoinsAmounts.size()];
            for (Map.Entry<Integer, Integer> entry : UiState.inventorySnapshotCoinsAmounts.entrySet()) {
                types[i] = entry.getKey();
                amounts[i] = entry.getValue();
                i++;
            }

            res = CoinChangeLimited.solveLimitedFast(value, types, amounts);
        }
        else res = CoinChangeLimited.solveInfinite(value, values);
        if(res == null) return;
//        System.out.println(res);
        setConversionValues(res);

        UIUpdateRequests.updateConversionValuesMain = true;
        UIUpdateRequests.updateConversionReturns = true;

        conversionOutputMain.updateInternalValues();
        conversionOutputMain.layoutElements(); // MAY BE OPTIMIZED IN LAZY WAY IDK
        conversionOutputReturns.updateInternalValues();
//            conversionOutputReturns.layoutElements();
        mainFloatingPanel.layoutElements();
    }

    private UIElement createConversionLine(String itemName, IComponent displayName, Supplier<Integer> amount, IFont font) {
        UIHorizontalLayout coinMain = new UIHorizontalLayout() {
            private boolean updatedInternalValues = false;
            @Override
            public void updateInternalValues() {
                super.updateInternalValues();
//                System.out.println("main amount for " + displayName + ": " + amount.get());
                if(!updatedInternalValues || UIUpdateRequests.updateConversionValuesMain || UIUpdateRequests.updateConversionReturns) updateVisibilityIfAvailable(this, amount.get());
                updatedInternalValues = true;
            }
        };
        UiImage sunCoinImage = new UiImage(SingletonInstances.COIN_VALUES.getAtlasSpriteByName(itemName), 16, 16);
        coinMain.setEnabled(false);
        coinMain.addElement(sunCoinImage);
        coinMain.addElement(new UIText(SingletonInstances.COMPONENTS.empty(), font, fontScaleText, ModColors.uiSecondaryText) {
            private boolean updatedInternalValues = false;
            @Override
            public void updateInternalValues() {
                super.updateInternalValues();
                if(!updatedInternalValues || UIUpdateRequests.updateConversionValuesMain || UIUpdateRequests.updateConversionReturns) setConversionText(this, displayName, amount.get());
                updatedInternalValues = true;
            }
        });
        return coinMain;
    }

    private UIVerticalLayout conversionOutputMain;
    private UIVerticalLayout conversionOutputReturns;

    public void init(IAbstractContainerScreen<?> screen) {
        if(mainFloatingPanel != null) return;
//        System.out.println("INIT");
        IFont font = SingletonInstances.MINECRAFT_UTILS.getMinecraftFont();
//        Font font1 = new Font()

        conversionOutputMain = createConversionMainLayout();
        conversionOutputReturns = createConversionReturnsLayout();

        mainFloatingPanel = new UIVerticalLayout() {
            @Override
            public void layoutElements() {
                super.layoutElements();

                // The vertical layout only measures the *enabled* children, so the panel would shrink
                // to the active page and visibly jump when switching tabs. getPreferredWidth() takes
                // every child into account (both pages, all translations), so the width stays stable.
                this.width = clampWidth(getPreferredWidth());

                UIAxisLayout modesPanelT = modesPanel.get();
                if (modesPanelT != null) {
                    modesPanelT.setBounds(modesPanelT.getX(), modesPanelT.getY(),
                            (int) Math.max(1, getWidth() - getPadding() * 2), modesPanelT.getHeight());
                }
            }
        };
        mainFloatingPanel.setId("Main Pages VERTICAL Panel");
        mainFloatingPanel.setPadding(7);
        mainFloatingPanel.setMinWidth(135);
//        mainFloatingPanel.setPosition(invLeft - 120, IScreen.getGuiTop());
        mainFloatingPanel.setBackgroundVisible(true);
        mainFloatingPanel.setBackgroundColor(ModColors.uiBg);
        mainFloatingPanel.setOutlineWidth(2);
        mainFloatingPanel.setOutlineColor(ModColors.uiOutline);

        pagesStackPanel = new UIStackLayout();
        pagesStackPanel.setId("Main Pages STACK Panel");
        pagesStackPanel.setPadding(0);

        modesPanel.set(new UIHorizontalLayout());
        modesPanel.get().setId("Modes Panel");
        modesPanel.get().setBackgroundVisible(true);
        modesPanel.get().setBackgroundColor(ModColors.modeSwitchPanelBg);
        modesPanel.get().setOutlineColor(ModColors.modeSwitchPanelOutline);
        modesPanel.get().setOutlineWidth(1);
        modesPanel.get().setPadding(6);
        modesPanel.get().setSpacing(8);
//        modesPanel.get().setMinWidth(100);
        modesPanel.get().setCrossAxisExcludedFromLayout(true);

        modesPanel.get().setCrossAlignment(CrossAlignment.STRETCH);
        modesPanel.get().setMainDistribution(MainDistribution.FILL);

        final AtomicReference<UIButton> sumModeBtn = new AtomicReference<>();
        final AtomicReference<UIButton> conversionModeBtn = new AtomicReference<>();

        sumModeBtn.set(new UIButton(SingletonInstances.COMPONENTS.empty(), font, fontScaleButton, () -> {}) {
            @Override
            public boolean onClick(double mouseX, double mouseY) {
                boolean result = super.onClick(mouseX, mouseY);
                if(!result) return false;

                setBgColorNormal(ModColors.modeSwitchButtonBgSelected);
                setOutlineColor(ModColors.modeSwitchButtonOutlineSelected);
                setOutlineWidth(1);
                if(conversionModeBtn.get() != null) {
//                    conversionModeBtn.get().setOutlineWidth(0);
                    conversionModeBtn.get().setBgColorNormal(ModColors.modeSwitchButtonBgNormal);
                    conversionModeBtn.get().setOutlineColor(ModColors.modeSwitchButtonOutlineNormal);
                }

                if(pagesStackPanel != null) pagesStackPanel.setActiveIndex(0);
                if(mainFloatingPanel != null) mainFloatingPanel.layoutElements();
                return true;
            }
        });
        sumModeBtn.get().setPadding(2, 2);
        sumModeBtn.get().setBgColorNormal(ModColors.modeSwitchButtonBgNormal);
        sumModeBtn.get().setBgColorHover(ModColors.modeSwitchButtonBgHovered);
        sumModeBtn.get().setOutlineColor(ModColors.modeSwitchButtonOutlineSelected);
        sumModeBtn.get().setBgColorNormal(ModColors.modeSwitchButtonBgSelected); // since it's default
        sumModeBtn.get().setImagePosition(UIButton.ImagePosition.IMAGE_RIGHT_KINDA);
        sumModeBtn.get().setIcon(SingletonInstances.MOD_RESOURCES.getResourceLocation(IModResources.Type.SUM_ICON), 12, 12);
        sumModeBtn.get().setOutlineWidth(1);
        modesPanel.get().addElement(sumModeBtn.get());

        conversionModeBtn.set(new UIButton(SingletonInstances.COMPONENTS.empty(), font, fontScaleButton, () -> {}) {
            @Override
            public boolean onClick(double mouseX, double mouseY) {
                boolean result = super.onClick(mouseX, mouseY);
                if(!result) return false;

                setBgColorNormal(ModColors.modeSwitchButtonBgSelected);
                setOutlineColor(ModColors.modeSwitchButtonOutlineSelected);
                setOutlineWidth(1);
                if(sumModeBtn.get() != null) {
//                    sumModeBtn.get().setOutlineWidth(0);
                    sumModeBtn.get().setBgColorNormal(ModColors.modeSwitchButtonBgNormal);
                    sumModeBtn.get().setOutlineColor(ModColors.modeSwitchButtonOutlineNormal);
                }

                if(pagesStackPanel != null) pagesStackPanel.setActiveIndex(1);
                if(mainFloatingPanel != null) mainFloatingPanel.layoutElements();
                return true;
            }
        });
        conversionModeBtn.get().setPadding(2, 2);
        conversionModeBtn.get().setBgColorNormal(ModColors.modeSwitchButtonBgNormal);
        conversionModeBtn.get().setBgColorHover(ModColors.modeSwitchButtonBgHovered);
        conversionModeBtn.get().setOutlineColor(ModColors.modeSwitchButtonOutlineSelected);
        conversionModeBtn.get().setImagePosition(UIButton.ImagePosition.IMAGE_RIGHT_KINDA);
        conversionModeBtn.get().setIcon(SingletonInstances.MOD_RESOURCES.getResourceLocation(IModResources.Type.WEIGHING_MACHINE_ICON), 12, 12);
        conversionModeBtn.get().setOutlineWidth(1);
        conversionModeBtn.get().setOutlineColor(ModColors.modeSwitchButtonOutlineNormal);
        modesPanel.get().addElement(conversionModeBtn.get());

//        mainFloatingPanel.addElement(modeSwitchBtn);
        modesAndStackPanel = new UIVerticalLayout() {
            @Override
            public void layoutElements() {
                super.layoutElements();
                if(modesPanel.get() != null) {
//                    modesPanel.get().setMinWidth((int) (getMaxChildSize(false) - getPadding() * 2));
//                    modesPanel.get().setBounds(modesPanel.get().getX(), modesPanel.get().getY(), modesAndStackPanel.getWidth(), modesPanel.get().getHeight());
//                    modesPanel.get().setMinWidth(Math.min((int) (getMaxChildSize(false) - getPadding() * 2), 100)); // auto width max 100 df
                    modesPanel.get().layoutElements();
                }
            }
        };
        modesAndStackPanel.addElement(modesPanel.get());
        modesAndStackPanel.addElement(pagesStackPanel);
//        tempPanel.setPadding(0);
        mainFloatingPanel.addElement(modesAndStackPanel);

        page1VLayout = new UIVerticalLayout();
        page1VLayout.setId("Page 1");
        page1VLayout.setSpacing(8);
        page1VLayout.addElement(new UIText(SingletonInstances.COMPONENTS.empty(), font, fontScaleText, ModColors.uiPrimaryText) {
            private boolean updatedInternalValues = false;
            @Override
            public void updateInternalValues() {
                super.updateInternalValues();
                if(!updatedInternalValues || UIUpdateRequests.updateTotalCoinsValue) {
                    setText(SingletonInstances.COMPONENTS.translatable("gui.numismaticscalculator.overlay.sumpage.total_available", UiState.inventorySnapshotTotalCoins)); // Value
                    UIUpdateRequests.updateTotalCoinsValue = false;
                }
                updatedInternalValues = true;
            }
        });
//        page1VLayout.addElement(new UiSpace(0, 5));
        page1VLayout.addElement(new UIText(SingletonInstances.COMPONENTS.empty(), font, fontScaleText, ModColors.uiPrimaryText) {
            private boolean updatedInternalValues = false;
            @Override
            public void updateInternalValues() {
                super.updateInternalValues();
                if(!updatedInternalValues || UIUpdateRequests.updateSelectedCoinsValue) {
                    setText(SingletonInstances.COMPONENTS.translatable("gui.numismaticscalculator.overlay.sumpage.selected", UiState.selectedCoinsValue));
                    UIUpdateRequests.updateSelectedCoinsValue = false;
                }
                updatedInternalValues = true;
            }
        });
        selectSwitchBtn = new UIButton(SingletonInstances.COMPONENTS.translatable("gui.numismaticscalculator.overlay.sumpage.select_btn"), font, fontScaleButton, () -> {
//            System.out.println("Selecting...");
            UiState.selectionModeActive = !UiState.selectionModeActive;
            if(!UiState.selectionModeActive) {
                clearAllSelectionData();
            }
//            System.out.println("selectionModeActive after click: " + UiState.selectionModeActive);
        }) {
            @Override
            public boolean onClick(double mouseX, double mouseY) {
                boolean result = super.onClick(mouseX, mouseY);
//                if(UiState.selectionModeActive) label = "Selecting...";
//                else label = "Select";
                if(UiState.selectionModeActive) {
//                    setIcon(ModResources.SELECTION_ACTIVE, 16, 16);
                    setOutlineWidth(1);
                }
                else {
//                    setIcon(ModResources.SELECTION_DEFAULT, 16, 16);
                    setOutlineWidth(0);
                }
                mainFloatingPanel.layoutElements();
                return result;
            }
        };
        selectSwitchBtn.setIcon(SingletonInstances.MOD_RESOURCES.getResourceLocation(IModResources.Type.SELECTION_DEFAULT), 16, 16);
        selectSwitchBtn.setPadding(2, 2);
        selectSwitchBtn.setImagePosition(UIButton.ImagePosition.IMAGE_LEFT);
        selectSwitchBtn.setOutlineColor(ModColors.uiSelected);

        page1VLayout.addElement(selectSwitchBtn);
        pagesStackPanel.addElement(page1VLayout);

        page2VLayout = new UIVerticalLayout();
        page2VLayout.setId("Page 2");
        page2VLayout.setSpacing(8);
        page2VLayout.addElement(new UIText(SingletonInstances.COMPONENTS.translatable("gui.numismaticscalculator.overlay.comvertpage.convert_title"), font, fontScaleTitle, ModColors.uiPrimaryText));

        conversionInput = new UIEditBox(font, 80, 20).allowOnlyNumeric();
//        event.addListener(conversionInput.getEditBox()); // commented
        conversionInput.setOnValueChange(this::onConversionTextUpdate);
        page2VLayout.addElement(conversionInput);

        UiCheckBox useAvailable = new UiCheckBox(SingletonInstances.COMPONENTS.translatable("gui.numismaticscalculator.overlay.comvertpage.only_available_checkbox"), font, 1.0f, () -> {}) {
            @Override
            public boolean onClick(double mouseX, double mouseY) {
                boolean result = super.onClick(mouseX, mouseY);
                UiState.conversionModeUseAvailable = selected;
                onConversionTextUpdate(conversionInput.getEditBox().getValue());
                return result;
            }
        };
        page2VLayout.addElement(useAvailable);

        conversionOutputMain.addElement(new UIText(SingletonInstances.COMPONENTS.translatable("gui.numismaticscalculator.overlay.comvertpage.value_in_coins_header"), font, fontScaleTitle, ModColors.uiPrimaryText));

        conversionOutputMain.addElement(createConversionLine("sun", SingletonInstances.COMPONENTS.translatable("item.numismaticscalculator.coin.sun"), () -> UiState.conversionSunMain, font));
        conversionOutputMain.addElement(createConversionLine("crown", SingletonInstances.COMPONENTS.translatable("item.numismaticscalculator.coin.crown"), () -> UiState.conversionCrownMain, font));
        conversionOutputMain.addElement(createConversionLine("cog", SingletonInstances.COMPONENTS.translatable("item.numismaticscalculator.coin.cog"), () -> UiState.conversionCogMain, font));
        conversionOutputMain.addElement(createConversionLine("sprocket", SingletonInstances.COMPONENTS.translatable("item.numismaticscalculator.coin.sprocket"), () -> UiState.conversionSprocketMain, font));
        conversionOutputMain.addElement(createConversionLine("bevel", SingletonInstances.COMPONENTS.translatable("item.numismaticscalculator.coin.bevel"), () -> UiState.conversionBevelMain, font));
        conversionOutputMain.addElement(createConversionLine("spur", SingletonInstances.COMPONENTS.translatable("item.numismaticscalculator.coin.spur"), () -> UiState.conversionSpurMain, font));

        conversionOutputMain.addElement(new UiSpace(0, 1));
        conversionOutputMain.addElement(new UIText(SingletonInstances.COMPONENTS.empty(), font, fontScaleTitle, ModColors.uiPrimaryText) {
            private boolean updatedInternalValues = false;
            @Override
            public void updateInternalValues() {
                super.updateInternalValues();
                if(!updatedInternalValues || UIUpdateRequests.updateConversionValuesMain || UIUpdateRequests.updateConversionReturns) {
                    if(UiState.conversionSummedOverpay >= 0) {
                        if(UiState.conversionModeUseAvailable && UiState.conversionSummedOverpay != 0) {
                            setEnabled(true);
                            setColor(ModColors.uiWarningText);
                            setText(SingletonInstances.COMPONENTS.translatable("gui.numismaticscalculator.overlay.comvertpage.overpaying_warning", UiState.conversionSummedOverpay));
                        } else {
                            setEnabled(false);
                        }
//                        setColor(ModColors.uiPrimaryText);
//                        setText("Expected in return: " + UiState.conversionSummedOverpay);
                    } else {
                        setEnabled(true);
                        setColor(ModColors.uiErrorText);
                        setText(SingletonInstances.COMPONENTS.translatable("gui.numismaticscalculator.overlay.comvertpage.missing_warning",  -UiState.conversionSummedOverpay));
                    }
                }
                updatedInternalValues = true;
            }
        });

        conversionOutputReturns.addElement(createConversionLine("sun", SingletonInstances.COMPONENTS.translatable("item.numismaticscalculator.coin.sun"), () -> UiState.conversionSunOverpay, font));
        conversionOutputReturns.addElement(createConversionLine("crown", SingletonInstances.COMPONENTS.translatable("item.numismaticscalculator.coin.crown"), () -> UiState.conversionCrownOverpay, font));
        conversionOutputReturns.addElement(createConversionLine("cog", SingletonInstances.COMPONENTS.translatable("item.numismaticscalculator.coin.cog"), () -> UiState.conversionCogOverpay, font));
        conversionOutputReturns.addElement(createConversionLine("sprocket", SingletonInstances.COMPONENTS.translatable("item.numismaticscalculator.coin.sprocket"), () -> UiState.conversionSprocketOverpay, font));
        conversionOutputReturns.addElement(createConversionLine("bevel", SingletonInstances.COMPONENTS.translatable("item.numismaticscalculator.coin.bevel"), () -> UiState.conversionBevelOverpay, font));
        conversionOutputReturns.addElement(createConversionLine("spur", SingletonInstances.COMPONENTS.translatable("item.numismaticscalculator.coin.spur"), () -> UiState.conversionSpurOverpay, font));

        page2VLayout.addElement(conversionOutputMain);
//        page2VLayout.addElement(new UiSpace(0, 2));
//        page2VLayout.addElement(conversionOutputReturns);

        pagesStackPanel.addElement(page2VLayout);

        // The panel always lives in its own design space at (0, 0); the viewport is what actually
        // places and scales it on the screen.
        mainFloatingPanel.setPosition(0, 0);
        mainFloatingPanel.layoutElements();
        mainFloatingPanel.updateInternalValues();

        lastOverlayPosition = new Quartet<>(0, 0, mainFloatingPanel.getWidth(), mainFloatingPanel.getHeight());
    }

    public void disableSelection() {
        if(selectSwitchBtn != null) selectSwitchBtn.setOutlineWidth(0);
        if(selectSwitchBtn != null) mainFloatingPanel.layoutElements();
        if(UiState.selectionModeActive) {
            clearAllSelectionData();
        }
        UiState.selectionModeActive = false;
    }

    /**
     * Called when a container screen is closed. The selection mode itself stays enabled so the
     * player can keep using it in the next inventory; only the transient drag state is dropped.
     */
    public void onScreenClosed() {
        clearAllSelectionData();
        UiState.selectionRendered = false;
    }

    public void updateOverlayPosition(IScreen screen) {
        if(screen.isAbstractContainerScreen()) {
            if(mainFloatingPanel != null) {
                mainFloatingPanel.setPosition(0, 0);
                mainFloatingPanel.layoutElements();

                // Keep lastOverlayPosition in screen coordinates even while the overlay itself is
                // hidden: the GUI manager buttons are placed relative to it and would otherwise
                // use the stale design-space bounds from init() until the overlay is shown once.
                OverlayViewport target = computeTargetViewport(screen.getAsAbstractContainerScreen());
                lastOverlayPosition = new Quartet<>(target.getX(), target.getY(), target.getScreenWidth(), target.getScreenHeight());
                if(!UiState.coinCalculatorOverlayActive || !viewportInitialized) {
                    viewportY = target.getY();
                    animatedDesignHeight = target.getDesignHeight();
                    viewportInitialized = true;
                }
            }
        }
    }

    private static @NotNull UIVerticalLayout createConversionReturnsLayout() {
        UIVerticalLayout conversionOutputReturns = new UIVerticalLayout() {
            private boolean updatedInternalValues = false;
            @Override
            public void updateInternalValues() {
                if(!updatedInternalValues || UIUpdateRequests.updateConversionReturns) {
                    super.updateInternalValues();
                    UIUpdateRequests.updateConversionReturns = false;
                } else super.updateInternalValues();
                updatedInternalValues = true;
            }
        };
        conversionOutputReturns.setPadding(0);
        return conversionOutputReturns;
    }

    private static @NotNull UIVerticalLayout createConversionMainLayout() {
        UIVerticalLayout conversionOutputMain = new UIVerticalLayout() {
            private boolean updatedInternalValues = false;
            @Override
            public void updateInternalValues() {
                if(!updatedInternalValues || UIUpdateRequests.updateConversionValuesMain) {
                    super.updateInternalValues();
                    UIUpdateRequests.updateConversionValuesMain = false;
                } else super.updateInternalValues();
                updatedInternalValues = true;
            }
        };
        conversionOutputMain.setPadding(0);
        return conversionOutputMain;
    }

    private void setConversionValues(CoinChangeLimited.Result res) {
        SingletonInstances.COIN_VALUES.resetAllMainCoins();
        SingletonInstances.COIN_VALUES.resetAllReturnCoins();

        for(Map.Entry<Integer, Integer> entry : res.getComposition().entrySet()) {
            ICoinValues.CoinTypes type = SingletonInstances.COIN_VALUES.getCoinTypeByValue(entry.getKey());
            if(type == null) continue;
            Consumer<Integer> consumerSetMain = SingletonInstances.COIN_VALUES.getMainCoinSetter(type);
            Consumer<Integer> consumerSetReturn = SingletonInstances.COIN_VALUES.getReturnCoinSetter(type);
            if(consumerSetMain != null) consumerSetMain.accept(entry.getValue());
//            System.out.println("Set " + entry.getValue() + " to " + type);
//            if(consumerSetReturn != null) consumerSetReturn.accept(entry.getValue());
        }

        UiState.conversionSummedOverpay = res.getOverpay();
//        System.out.println("conversionSummedOverpay " + UiState.conversionSummedOverpay);
        Objects.requireNonNull(SingletonInstances.COIN_VALUES.getReturnCoinSetter(ICoinValues.CoinTypes.SPUR)).accept(res.getOverpay());
    }

    protected abstract boolean isSlotValidForSelection(IAbstractContainerScreen<?> screen, ISlot slot);

    private void clearAllSelectionData() {
        UiState.selectionStartPointX = -1;
        UiState.selectionStartPointY = -1;

        UiState.selectionEndPointX = -1;
        UiState.selectionEndPointY = -1;

        UiState.selectionStartPointSlotIndex = -1;
        UiState.selectionEndPointSlotIndex = -1;

        UiState.selectionContainerClass = null;
    }

    private void updateSelectedValue(IAbstractContainerScreen<?> screen) {
        if(screen.countSlots() == 0) return;
//        System.out.println("updateSelectedValue" + IScreen.getClass().getSimpleName());
        UiState.selectionSlotValuesCoins.clear();
        List<Integer> slots = getSlotIndexesInSelection(screen, UiState.selectionStartPointSlotIndex, UiState.selectionEndPointSlotIndex, UiState.selectionContainerClass);
//        System.out.println(slots);
        for(Integer slotIndex : slots) {
            ISlot slot = getRealInventorySlot(screen, slotIndex); // IScreen.getMenu().getSlot(slotIndex);
            if(slot == null) continue;

            Integer value = SingletonInstances.COIN_VALUES.getCoinValueByItem(slot.getItemActual());
            if(value != null) UiState.selectionSlotValuesCoins.put(slotIndex, value * slot.getItemStack().getCount());
            else UiState.selectionSlotValuesCoins.put(slotIndex, null);
        }
    }

    private void displaySelectedValue() {
        int totalValue = 0;
        for(Integer slotIndex : UiState.selectionSlotValuesCoins.keySet()) {
            Integer value = UiState.selectionSlotValuesCoins.get(slotIndex);
            if(value != null) totalValue += value;
        }
        UiState.selectedCoinsValue = totalValue;
        UIUpdateRequests.updateSelectedCoinsValue = true;
    }

    @Deprecated
    public abstract List<ISlot> getPlayerInventorySlots(IAbstractContainerScreen<?> screen);

    public abstract int getRealSlotIndex(IAbstractContainerScreen<?> screen, ISlot slot, Class<?> overwriteTargetClass);

    public abstract ISlot getRealInventorySlot(IAbstractContainerScreen<?> screen, int slotIndex);

    public void onScreenChange(IScreen screen) {
        onScreenClosed();
    }

//    public void onScreenClose() {
//        clearAllSelectionCoords();
//        if(!(screen instanceof IAbstractContainerScreen<?>)) UiState.selectionModeActive = false;
//    }

    public List<Integer> getSlotIndexesInSelection(IAbstractContainerScreen<?> screen, int startIndex, int endIndex, Class<?> containerClass) {
        IAbstractContainerMenu menu = screen.getMenu();
        List<ISlot> slots = menu.getSlots();

        if (startIndex < 0 || endIndex < 0 || startIndex >= slots.size() || endIndex >= slots.size()) {
            return List.of();
        }

        ISlot start = getRealInventorySlot(screen, startIndex); // slots.get(startIndex);
        ISlot end   = getRealInventorySlot(screen, endIndex); // slots.get(endIndex);

        if(start == null || end == null) return List.of();

//        System.out.println("Start-End Slots: " + startIndex + " " + endIndex + " (" + getRealSlotIndex(screen, start, null) + " " + getRealSlotIndex(screen, end, null) + ")");
//        System.out.println("Start-End Containers: " + start.getContainerClass().getSimpleName() + " " + end.getContainerClass().getSimpleName());

        int startX;
        int startY;
        int endX;
        int endY;

        startX = getXApproximated(start);
        startY = getYApproximated(start);
        endX = getXApproximated(end);
        endY = getYApproximated(end);

        int x1 = Math.min(startX, endX);
        int y1 = Math.min(startY, endY);
        int x2 = Math.max(startX, endX);
        int y2 = Math.max(startY, endY);

        List<Integer> result = new ArrayList<>();
        for (ISlot slot : slots) {
            // Only slots of the container the drag started in are part of the selection.
            if (containerClass != null && !containerClass.equals(slot.getContainerClass())) continue;
            // Armor, offhand, crafting, result and other non-storage slots never take part in it,
            // even if the rectangle geometrically covers them.
            if (!isSlotValidForSelection(screen, slot)) continue;

            int localX = getXApproximated(slot);
            int localY = getYApproximated(slot);

            if (localX >= x1 && localX <= x2 && localY >= y1 && localY <= y2) {
                result.add(getRealSlotIndex(screen, slot, null));  //slots.indexOf(slot)); // slot.getContainerSlot()
            }
        }
        return result;
    }

    private static int getXApproximated(ISlot slot) {
        return slot.x();
    }

    private static int getYApproximated(ISlot slot) {
        return slot.y();
    }

    protected static final ExecutorService backgroundProcessor = Executors.newSingleThreadExecutor();

    public abstract void requestInventorySnapshot(); // SingletonInstances.MINECRAFT_UTILS.execute(() -> backgroundProcessor.submit(() -> getInstance().processInventory(SingletonInstances.MINECRAFT_UTILS.getInventoryItems())));

    // Executed in a thread pool
    protected void processInventory(List<IItemStack> snapshot) {
        int totalValue = 0;
        final Map<Integer, Integer> tempMap = new HashMap<>();
        for (IItemStack stack : snapshot) {
            Integer value = SingletonInstances.COIN_VALUES.getCoinValueByItem(stack.getItem());
            if (value != null) {
                totalValue += value * stack.getCount();
                if(!tempMap.containsKey(value)) tempMap.put(value, stack.getCount());
                else tempMap.put(value, tempMap.get(value) + stack.getCount());
            }
        }

        final int totalValueCopy = totalValue;
        SingletonInstances.MINECRAFT_UTILS.execute(() -> {
            UiState.inventorySnapshotCoinsAmounts.clear();
            UiState.inventorySnapshotCoinsAmounts.putAll(tempMap);
            UiState.inventorySnapshotTotalCoins = totalValueCopy;
//            System.out.println(UiState.inventorySnapshotTotalCoins);

            if(conversionInput != null) onConversionTextUpdate(conversionInput.getEditBox().getValue());
            UIUpdateRequests.updateTotalCoinsValue = true;
        });
    }

    public boolean shouldBlockClicks(IScreen screenOrig, int mouseX, int mouseY) {
        boolean result = false;
        if (shouldRenderOnScreen(screenOrig)) {
            IAbstractContainerScreen<?> screen = screenOrig.getAsAbstractContainerScreen();
            ISlot slot = screen.getSlotUnderMouse();
            if (isSlotValidForSelection(screen, slot) && pagesStackPanel.getActiveIndex() == 0 && UiState.coinCalculatorOverlayActive) {
                if (UiState.selectionModeActive) {
                    result = true;
                }
            }
        }

//        boolean result = UiState.selectionRendered;
//        System.out.println("shouldBlockClicks " + result);
        return result;
    }

    @Override
    public boolean onMouseClick(double mouseX, double mouseY, int button, IScreen screenOrig) {
        boolean result = false;
        if (shouldRenderOnScreen(screenOrig)) {
            IAbstractContainerScreen<?> screen = screenOrig.getAsAbstractContainerScreen();
            if(mainFloatingPanel != null) {
                // The panel is drawn through the viewport transform, so screen coordinates have to
                // be converted back to design space before hit testing.
                if(viewport.containsScreenPoint(mouseX, mouseY)) {
                    mainFloatingPanel.onClick(viewport.toDesignX(mouseX), viewport.toDesignY(mouseY));
                }
            }
            ISlot slot = screen.getSlotUnderMouse();
            if(isSlotValidForSelection(screen, slot) && pagesStackPanel.getActiveIndex() == 0 && UiState.coinCalculatorOverlayActive) { // may change, dangerous a bit
                if(UiState.selectionModeActive) {
//                    event.setCanceled(true);
                    UiState.selectionRendered = true;
                    result = true;
                }
                UiState.selectionStartPointX = mouseX;
                UiState.selectionStartPointY = mouseY;
                ISlot slotUnderMouse = screen.getSlotUnderMouse();
                int realSlotIndexUnderMouse = getRealSlotIndex(screen, slotUnderMouse, slotUnderMouse.getContainerClass());
//                System.out.println(slotUnderMouse.getContainerClass().getSimpleName() + " start index: " + realSlotIndexUnderMouse);
                UiState.selectionStartPointSlotIndex = realSlotIndexUnderMouse; // was .getContainerSlot() before
                UiState.selectionContainerClass = screen.getSlotUnderMouse().getContainerClass();

                UiState.selectionSlotValuesCoins.clear();
            }
//            System.out.println(IScreen.getSlotUnderMouse());
        }
        return result; // true if cancel
    }

    private boolean isSelectionSlotTheSameType(ISlot slot) {
        if(slot == null || UiState.selectionContainerClass == null) return false;
        return UiState.selectionContainerClass.equals(slot.getContainerClass());
    }

    @Override
    public boolean onMouseDrag(double mouseX, double mouseY, int button, IScreen screenOrig) {
        if (shouldRenderOnScreen(screenOrig)) {
            IAbstractContainerScreen<?> screen = screenOrig.getAsAbstractContainerScreen();
            if(UiState.selectionModeActive) {
                ISlot slot = screen.getSlotUnderMouse();
//                if(slot != null) System.out.println(slot.getContainerSlot() + " " + slot.container.getClass().getSimpleName());
                if(isSlotValidForSelection(screen, slot) && isSelectionSlotTheSameType(slot)) {
//                    event.setCanceled(true);
                    UiState.selectionEndPointX = mouseX;
                    UiState.selectionEndPointY = mouseY;

                    ISlot slotUnderMouse = screen.getSlotUnderMouse();
                    int realSlotIndexUnderMouse = getRealSlotIndex(screen, slotUnderMouse, null);
//                    System.out.println(slotUnderMouse.getContainerClass().getSimpleName() + " drag end index: " + realSlotIndexUnderMouse);
                    UiState.selectionEndPointSlotIndex = realSlotIndexUnderMouse;
                    UiState.selectionContainerClass = screen.getSlotUnderMouse().getContainerClass();
//                    System.out.println(IScreen.getSlotUnderMouse().container.getClass().getSimpleName());

                    updateSelectedValue(screen);
                    return true;
                }
            }
        }
        return false; // don't cancel
    }

    @Override
    public void onMouseRelease(double mouseX, double mouseY, int button, IScreen screenOrig) {
        if (shouldRenderOnScreen(screenOrig)) {
            IAbstractContainerScreen<?> screen = screenOrig.getAsAbstractContainerScreen();
            if(UiState.selectionModeActive) {
                UiState.selectionRendered = false;
                ISlot slot = screen.getSlotUnderMouse();
                if(!isSlotValidForSelection(screen, slot) || !isSelectionSlotTheSameType(slot)) {
                    if (UiState.selectionEndPointSlotIndex < 0) {
                        // Released outside the grid without dragging: still count the clicked slot.
                        UiState.selectionEndPointSlotIndex = UiState.selectionStartPointSlotIndex;
                    }
                    updateSelectedValue(screen);
                    displaySelectedValue();
                    clearAllSelectionData();
                    return;
                }

                UiState.selectionEndPointX = mouseX;
                UiState.selectionEndPointY = mouseY;

                ISlot slotUnderMouse = screen.getSlotUnderMouse();
                int realSlotIndexUnderMouse = getRealSlotIndex(screen, slotUnderMouse, null);
//                System.out.println(slotUnderMouse.getContainerClass().getSimpleName() + " end index: " + realSlotIndexUnderMouse);
                UiState.selectionEndPointSlotIndex = realSlotIndexUnderMouse;
//                UiState.selectionModeActive = false;

//                IScreen.getMenu().getGridWidth()
                updateSelectedValue(screen);
                displaySelectedValue();

                clearAllSelectionData();
            }
        }
    }

    public void onCharTyped(char codePoint, int modifiers) {
//        if(conversionInput != null) conversionInput.getEditBox().charTyped(codePoint, modifiers);
    }

    @Override
    public void onKeyPressed(IKeyPressEvent event) {
        if(mainFloatingPanel != null) mainFloatingPanel.keyPressed(event);
    }

//    public void onMouseScroll(double mouseX, double mouseY, double delta) {
////        if(conversionInput != null) conversionInput.getEditBox().mouseScrolled(mouseX, mouseY, delta);
//    }

    public void relinkListeners(IRegisterListenersEvent event) {
        if(event.isAbstractContainerScreen()) {
            if (mainFloatingPanel == null) init(event.getAsAbstractContainerScreen());
        }
        if(mainFloatingPanel != null) mainFloatingPanel.relinkListeners(event);
    }
}