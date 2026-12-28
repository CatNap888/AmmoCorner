package ru.wendasi.ammocorner;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class AmmoCornerEditorScreen extends Screen {
    private static final int MIN_WIDTH = 60;
    private static final int MIN_HEIGHT = 30;
    private static final int MAX_WIDTH = 500;
    private static final int MAX_HEIGHT = 300;
    private static final int HANDLE = 7;

    private enum DragMode {
        NONE, MOVE, LEFT, RIGHT, TOP, BOTTOM,
        TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT
    }

    private DragMode dragMode = DragMode.NONE;
    private double lastMouseX;
    private double lastMouseY;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int startOffsetX;
    private int startOffsetY;
    private int startWidth;
    private int startHeight;

    public AmmoCornerEditorScreen() {
        super(Component.literal("Ammo Corner HUD Editor"));
    }

    @Override
    protected void init() {
        panelWidth = clamp(AmmoCornerConfig.hudWidth, MIN_WIDTH, MAX_WIDTH);
        panelHeight = clamp(AmmoCornerConfig.hudHeight, MIN_HEIGHT, MAX_HEIGHT);
        updatePositionFromConfig();
    }

    private void updatePositionFromConfig() {
        panelX = width - 8 - AmmoCornerConfig.offsetX - panelWidth;
        panelY = height - 16 - AmmoCornerConfig.offsetY - panelHeight;
        // Разрешаем HUD доходить до всех четырёх краёв экрана.
        // Нижняя панель кнопок редактора больше не ограничивает положение HUD.
        panelX = clamp(panelX, 0, Math.max(0, width - panelWidth));
        panelY = clamp(panelY, 0, Math.max(0, height - panelHeight));
    }

    private void updateConfigPosition() {
        AmmoCornerConfig.offsetX = clamp(
            width - 8 - panelWidth - panelX, -2000, 2000
        );
        AmmoCornerConfig.offsetY = clamp(
            height - 16 - panelHeight - panelY, -2000, 2000
        );
        AmmoCornerConfig.hudWidth = clamp(panelWidth, MIN_WIDTH, MAX_WIDTH);
        AmmoCornerConfig.hudHeight = clamp(panelHeight, MIN_HEIGHT, MAX_HEIGHT);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);

        graphics.fill(0, 0, width, height, 0xC9101018);
        graphics.text(
            this.font,
            "AMMO CORNER  /  HUD EDITOR",
            14, 14, 0xFFFFFFFF
        );
        graphics.text(
            this.font,
            "ЛКМ по панели: перемещение. Потяни за края или углы: изменение размера.",
            14, 30, 0xFFD8D8E8
        );

        // Preview panel, using the same saved geometry as the in-game HUD.
        graphics.fill(
            panelX, panelY,
            panelX + panelWidth, panelY + panelHeight,
            AmmoCornerConfig.backgroundColor
        );
        drawBorder(
            graphics, panelX, panelY,
            panelWidth, panelHeight,
            AmmoCornerConfig.panelBorderColor
        );

        graphics.item(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOW), panelX + 5, panelY + 5);
        graphics.text(this.font, "ЛУК", panelX + 30, panelY + 10, AmmoCornerConfig.textColor);

        int contentY = panelY + 34;
        graphics.item(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), panelX + 8, contentY);
        graphics.text(this.font, "64", panelX + 31, contentY + 4, AmmoCornerConfig.textColor);

        // Resize handles.
        int handleColor = 0xFFFFD166;
        graphics.fill(panelX - HANDLE / 2, panelY - HANDLE / 2,
            panelX + HANDLE / 2, panelY + HANDLE / 2, handleColor);
        graphics.fill(panelX + panelWidth - HANDLE / 2, panelY - HANDLE / 2,
            panelX + panelWidth + HANDLE / 2, panelY + HANDLE / 2, handleColor);
        graphics.fill(panelX - HANDLE / 2, panelY + panelHeight - HANDLE / 2,
            panelX + HANDLE / 2, panelY + panelHeight + HANDLE / 2, handleColor);
        graphics.fill(panelX + panelWidth - HANDLE / 2, panelY + panelHeight - HANDLE / 2,
            panelX + panelWidth + HANDLE / 2, panelY + panelHeight + HANDLE / 2, handleColor);

        // Bottom controls.
        int buttonY = height - 30;
        drawButton(graphics, 14, buttonY, 104, 20, "СОХРАНИТЬ", 0xFF315D45);
        drawButton(graphics, 124, buttonY, 104, 20, "СБРОСИТЬ", 0xFF70402F);
        drawButton(graphics, 234, buttonY, 104, 20, "ЗАКРЫТЬ", 0xFF45455D);

        graphics.text(
            this.font,
            "Размер: " + panelWidth + " x " + panelHeight,
            14, height - 48, 0xFFE5E5F0
        );
    }

    private void drawButton(
        GuiGraphicsExtractor graphics, int x, int y,
        int w, int h, String label, int color
    ) {
        graphics.fill(x, y, x + w, y + h, color);
        graphics.fill(x, y, x + w, y + 1, 0xFFFFFFFF);
        graphics.fill(x, y + h - 1, x + w, y + h, 0xFF111111);
        int textWidth = this.font.width(label);
        graphics.text(this.font, label, x + (w - textWidth) / 2, y + 6, 0xFFFFFFFF);
    }

    private static void drawBorder(
        GuiGraphicsExtractor graphics, int x, int y,
        int w, int h, int color
    ) {
        graphics.fill(x, y, x + w, y + 1, color);
        graphics.fill(x, y + h - 1, x + w, y + h, color);
        graphics.fill(x, y, x + 1, y + h, color);
        graphics.fill(x + w - 1, y, x + w, y + h, color);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!event.isLeftMouse()) {
            return super.mouseClicked(event, doubleClick);
        }

        double mx = event.x();
        double my = event.y();
        int buttonY = height - 30;

        if (inside(mx, my, 14, buttonY, 104, 20)) {
            updateConfigPosition();
            AmmoCornerConfig.save();
            onClose();
            return true;
        }
        if (inside(mx, my, 124, buttonY, 104, 20)) {
            AmmoCornerConfig.offsetX = 8;
            AmmoCornerConfig.offsetY = 16;
            AmmoCornerConfig.hudWidth = 120;
            AmmoCornerConfig.hudHeight = 62;
            panelWidth = 120;
            panelHeight = 62;
            updatePositionFromConfig();
            return true;
        }
        if (inside(mx, my, 234, buttonY, 104, 20)) {
            onClose();
            return true;
        }

        dragMode = getDragMode(mx, my);
        if (dragMode != DragMode.NONE) {
            lastMouseX = mx;
            lastMouseY = my;
            startOffsetX = AmmoCornerConfig.offsetX;
            startOffsetY = AmmoCornerConfig.offsetY;
            startWidth = panelWidth;
            startHeight = panelHeight;
            return true;
        }

        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (dragMode == DragMode.NONE || !event.isLeftMouse()) {
            return super.mouseDragged(event, deltaX, deltaY);
        }

        int dx = (int) Math.round(event.x() - lastMouseX);
        int dy = (int) Math.round(event.y() - lastMouseY);
        lastMouseX = event.x();
        lastMouseY = event.y();

        switch (dragMode) {
            case MOVE -> {
                panelX += dx;
                panelY += dy;
            }
            case LEFT -> resizeLeft(dx);
            case RIGHT -> panelWidth += dx;
            case TOP -> resizeTop(dy);
            case BOTTOM -> panelHeight += dy;
            case TOP_LEFT -> { resizeLeft(dx); resizeTop(dy); }
            case TOP_RIGHT -> { panelWidth += dx; resizeTop(dy); }
            case BOTTOM_LEFT -> { resizeLeft(dx); panelHeight += dy; }
            case BOTTOM_RIGHT -> { panelWidth += dx; panelHeight += dy; }
            default -> { }
        }

        panelWidth = clamp(panelWidth, MIN_WIDTH, Math.min(MAX_WIDTH, width - 8));
        panelHeight = clamp(panelHeight, MIN_HEIGHT, Math.min(MAX_HEIGHT, height - 52));
        // Разрешаем HUD доходить до всех четырёх краёв экрана.
        // Нижняя панель кнопок редактора больше не ограничивает положение HUD.
        panelX = clamp(panelX, 0, Math.max(0, width - panelWidth));
        panelY = clamp(panelY, 0, Math.max(0, height - panelHeight));
        updateConfigPosition();
        return true;
    }

    private void resizeLeft(int dx) {
        int newWidth = panelWidth - dx;
        if (newWidth >= MIN_WIDTH && newWidth <= MAX_WIDTH) {
            panelX += dx;
            panelWidth = newWidth;
        }
    }

    private void resizeTop(int dy) {
        int newHeight = panelHeight - dy;
        if (newHeight >= MIN_HEIGHT && newHeight <= MAX_HEIGHT) {
            panelY += dy;
            panelHeight = newHeight;
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragMode != DragMode.NONE) {
            dragMode = DragMode.NONE;
            updateConfigPosition();
            return true;
        }
        return super.mouseReleased(event);
    }

    private DragMode getDragMode(double x, double y) {
        boolean nearLeft = Math.abs(x - panelX) <= HANDLE;
        boolean nearRight = Math.abs(x - (panelX + panelWidth)) <= HANDLE;
        boolean nearTop = Math.abs(y - panelY) <= HANDLE;
        boolean nearBottom = Math.abs(y - (panelY + panelHeight)) <= HANDLE;
        boolean withinX = x >= panelX - HANDLE && x <= panelX + panelWidth + HANDLE;
        boolean withinY = y >= panelY - HANDLE && y <= panelY + panelHeight + HANDLE;

        if (nearLeft && nearTop) return DragMode.TOP_LEFT;
        if (nearRight && nearTop) return DragMode.TOP_RIGHT;
        if (nearLeft && nearBottom) return DragMode.BOTTOM_LEFT;
        if (nearRight && nearBottom) return DragMode.BOTTOM_RIGHT;
        if (nearLeft && withinY) return DragMode.LEFT;
        if (nearRight && withinY) return DragMode.RIGHT;
        if (nearTop && withinX) return DragMode.TOP;
        if (nearBottom && withinX) return DragMode.BOTTOM;
        if (inside(x, y, panelX, panelY, panelWidth, panelHeight)) return DragMode.MOVE;
        return DragMode.NONE;
    }

    private static boolean inside(
        double x, double y, int rx, int ry, int rw, int rh
    ) {
        return x >= rx && x <= rx + rw && y >= ry && y <= ry + rh;
    }

    @Override
    public void onClose() {
        super.onClose();
    }

    private static int clamp(int value, int min, int max) {
        if (max < min) return min;
        return Math.max(min, Math.min(max, value));
    }
}
