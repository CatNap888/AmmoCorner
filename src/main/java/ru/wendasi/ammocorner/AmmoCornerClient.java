package ru.wendasi.ammocorner;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AmmoCornerClient implements ClientModInitializer {
    private static final KeyMapping EDITOR_KEY =
        KeyMappingHelper.registerKeyMapping(
            new KeyMapping(
                "key.ammo_corner.editor",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_RSHIFT,
                KeyMapping.Category.register(
                    Identifier.fromNamespaceAndPath("ammo_corner", "general")
                )
            )
        );


    private static final int PURPLE = 0xFFD8B4FE;
    private float visibility = 0.0F;
    private long lastFrameNanos = 0L;
    private boolean lastWeaponWasBow = true;

    // Общая анимация натяжения для иконок лука и арбалета.
    private float weaponCharge = 0.0F;
    private float releasePulse = 0.0F;
    private boolean wasChargingWeapon = false;

    // Одноразовая анимация вылета реально использованного боеприпаса.
    private ItemStack flyingAmmo = ItemStack.EMPTY;
    private float flyingAmmoProgress = 1.0F;
    private Map<Item, Integer> previousAmmoCounts = null;
    private boolean crossbowWasCharged = false;
    private ItemStack lastLoadedCrossbowProjectile = ItemStack.EMPTY;

    @Override
    public void onInitializeClient() {
        AmmoCornerConfig.load();

        HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath("ammo_corner", "ammo_hud"),
            this::renderHud
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (EDITOR_KEY.consumeClick()) {
                client.setScreenAndShow(new AmmoCornerEditorScreen());
            }
        });
    }

    private void renderHud(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;

        if (player == null || minecraft.gui.hud.isHidden()) {
            visibility = 0.0F;
            lastFrameNanos = 0L;
            previousAmmoCounts = null;
            crossbowWasCharged = false;
            lastLoadedCrossbowProjectile = ItemStack.EMPTY;
            flyingAmmo = ItemStack.EMPTY;
            flyingAmmoProgress = 1.0F;
            return;
        }

        ItemStack held = player.getMainHandItem();
        boolean bow = held.is(Items.BOW);
        boolean crossbow = held.is(Items.CROSSBOW);
        boolean shouldShow = bow || crossbow;

        // Сохраняем тип последнего оружия на время анимации исчезновения.
        if (bow) {
            lastWeaponWasBow = true;
        } else if (crossbow) {
            lastWeaponWasBow = false;
        }
        boolean displayBow = bow || (!shouldShow && lastWeaponWasBow);
        boolean displayCrossbow = crossbow || (!shouldShow && !lastWeaponWasBow);

        long now = System.nanoTime();
        float delta = lastFrameNanos == 0L
            ? 0.016F
            : (now - lastFrameNanos) / 1_000_000_000.0F;

        lastFrameNanos = now;
        delta = Math.max(0.0F, Math.min(delta, 0.05F));

        boolean usingDisplayedWeapon = player.isUsingItem()
            && player.getUseItem().getItem() == held.getItem()
            && (bow || crossbow);

        if (usingDisplayedWeapon) {
            // Полное натяжение лука: около 1 секунды.
            // Заряжание арбалета: около 1,25 секунды.
            float chargeDuration = bow ? 1.0F : 1.25F;
            weaponCharge = Math.min(1.0F, weaponCharge + delta / chargeDuration);
        } else {
            if (wasChargingWeapon) {
                releasePulse = 1.0F;
            }
            weaponCharge = Math.max(0.0F, weaponCharge - delta * 5.5F);
        }

        wasChargingWeapon = usingDisplayedWeapon;
        releasePulse = Math.max(0.0F, releasePulse - delta * 5.0F);

        float animationStep = delta * 6.5F;
        visibility = shouldShow
            ? Math.min(1.0F, visibility + animationStep)
            : Math.max(0.0F, visibility - animationStep);

        if (visibility <= 0.01F) {
            return;
        }

        Map<Item, Integer> ammunition = collectAmmo(player, displayCrossbow);

        // Лук расходует боеприпас непосредственно при выстреле, поэтому
        // уменьшение инвентаря подходит как подтверждение фактического выстрела.
        // У арбалета боеприпас расходуется при ЗАРЯЖАНИИ, поэтому для него
        // используем отдельный сигнал: переход заряженного арбалета в разряженный.
        if (bow && !player.isUsingItem() && previousAmmoCounts != null) {
            for (Map.Entry<Item, Integer> entry : previousAmmoCounts.entrySet()) {
                int after = ammunition.getOrDefault(entry.getKey(), 0);
                if (after < entry.getValue()) {
                    flyingAmmo = new ItemStack(entry.getKey());
                    flyingAmmoProgress = 0.0F;
                    break;
                }
            }
        }

        boolean crossbowCharged = crossbow && CrossbowItem.isCharged(held);
        if (crossbow && crossbowCharged) {
            ChargedProjectiles loadedProjectiles = held.get(DataComponents.CHARGED_PROJECTILES);
            if (loadedProjectiles != null && !loadedProjectiles.isEmpty()) {
                lastLoadedCrossbowProjectile = loadedProjectiles.itemCopies()
                    .findFirst()
                    .orElse(ItemStack.EMPTY);
            }
        }
        if (crossbow && crossbowWasCharged && !crossbowCharged) {
            if (!lastLoadedCrossbowProjectile.isEmpty()) {
                flyingAmmo = lastLoadedCrossbowProjectile.copy();
                flyingAmmoProgress = 0.0F;
            }
            lastLoadedCrossbowProjectile = ItemStack.EMPTY;
        }
        if (!crossbow) {
            lastLoadedCrossbowProjectile = ItemStack.EMPTY;
        }
        crossbowWasCharged = crossbowCharged;
        previousAmmoCounts = new LinkedHashMap<>(ammunition);

        flyingAmmoProgress = Math.min(1.0F, flyingAmmoProgress + delta / 0.34F);
        if (flyingAmmoProgress >= 1.0F) {
            flyingAmmo = ItemStack.EMPTY;
        }

        if (displayCrossbow && !AmmoCornerConfig.showCrossbowFireworks) {
            ammunition.remove(Items.FIREWORK_ROCKET);
        }

        List<Map.Entry<Item, Integer>> entries =
            new ArrayList<>(ammunition.entrySet());

        int screenWidth = minecraft.getWindow().getGuiScaledWidth();
        int screenHeight = minecraft.getWindow().getGuiScaledHeight();

        int scalePercent = clamp(AmmoCornerConfig.textScale, 50, 200);
        float baseScale = scalePercent / 100.0F;

        int maximumPanelWidth = Math.max(60, screenWidth - 16);
        int headerHeight = Math.max(24, Math.round(26 * baseScale));
        int rowHeight = Math.max(20, Math.round(20 * baseScale));

        int itemWidth = compactItemWidth(minecraft, entries, baseScale);

        // Размеры из редактора являются точными, а не минимальными.
        // Раньше Math.max(panelWidth, naturalWidth) и Math.max(panelHeight,
        // calculatedHeight) не позволяли уменьшить HUD ниже размера содержимого.
        int panelWidth = clamp(AmmoCornerConfig.hudWidth, 60, maximumPanelWidth);
        int panelHeight = clamp(
            AmmoCornerConfig.hudHeight, 30, Math.max(30, screenHeight - 8)
        );

        int columns = 1;
        if (AmmoCornerConfig.compactMode) {
            columns = Math.max(
                1,
                Math.min(
                    entries.isEmpty() ? 1 : entries.size(),
                    Math.max(1, (panelWidth - 16) / Math.max(1, itemWidth))
                )
            );
        }

        int right = screenWidth - 8 - AmmoCornerConfig.offsetX;
        int bottom = screenHeight - 16 - AmmoCornerConfig.offsetY;

        int x = right - panelWidth;
        int y = bottom - panelHeight;

        x = clamp(x, 0, Math.max(0, screenWidth - panelWidth));
        y = clamp(y, 0, Math.max(0, screenHeight - panelHeight));

        int slide = Math.round((1.0F - visibility) * (panelWidth + 10));
        // Не ограничиваем анимированную координату экраном: панель должна
        // начинать движение за правой границей, а не мгновенно появляться.
        x += slide;

        int background = withVisibility(
            AmmoCornerConfig.backgroundColor,
            visibility
        );

        int border = withVisibility(
            AmmoCornerConfig.panelBorderColor,
            visibility
        );

        graphics.fill(
            x, y, x + panelWidth, y + panelHeight, background
        );

        drawPanelBorder(
            graphics,
            x,
            y,
            panelWidth,
            panelHeight,
            border
        );

        // Штатная иконка предмета Minecraft, отрисованная тем же item-renderer,
        // который используется ниже для боеприпасов.
        ItemStack displayWeaponStack = shouldShow
            ? held
            : new ItemStack(displayBow ? Items.BOW : Items.CROSSBOW);

        drawAnimatedWeaponIcon(
            graphics,
            player,
            displayWeaponStack,
            x + 5,
            y + 5
        );

        String weaponName = displayBow ? "ЛУК" : "АРБАЛЕТ";

        drawScaledText(
            graphics,
            minecraft,
            weaponName,
            x + 30,
            y + 10,
            withVisibility(AmmoCornerConfig.textColor, visibility),
            Math.max(0.75F, baseScale * 0.8F)
        );

        // Снаряд вылетает из оружия по диагонали вверх-влево, как при
        // настоящем выстреле из перспективы игрока. Он виден только внутри
        // панели: при пересечении верхней/левой границы scissor обрезает
        // спрайт, поэтому он исчезает ровно на границе рамки, а не летит
        // сквозь весь экран.
        if (!flyingAmmo.isEmpty() && panelWidth >= 48 && panelHeight >= 30) {
            float t = flyingAmmoProgress;
            float eased = t * t * (3.0F - 2.0F * t);

            // Старт у дула/центра иконки оружия, финиш за верхним левым
            // углом панели. Последние кадры уменьшают снаряд, создавая
            // аккуратное затухание перед тем, как его обрежет рамка.
            float startCenterX = x + 13.0F;
            float startCenterY = y + 13.0F;
            float endCenterX = x - 8.0F;
            float endCenterY = y - 8.0F;

            float projectileCenterX =
                startCenterX + (endCenterX - startCenterX) * eased;
            float projectileCenterY =
                startCenterY + (endCenterY - startCenterY) * eased;

            float projectileScale = 1.0F - 0.48F * eased;
            int projectileX = Math.round(
                projectileCenterX - 8.0F * projectileScale
            );
            int projectileY = Math.round(
                projectileCenterY - 8.0F * projectileScale
            );

            graphics.enableScissor(x, y, x + panelWidth, y + panelHeight);
            graphics.pose().pushMatrix();
            graphics.pose().translate(projectileCenterX, projectileCenterY);
            graphics.pose().rotate((float) -Math.PI / 2.0F);
            graphics.pose().scale(projectileScale, projectileScale);
            graphics.item(flyingAmmo, -8, -8);
            graphics.pose().popMatrix();
            graphics.disableScissor();
        }

        int contentY = y + headerHeight + 4;

        // Если панель слишком низкая, оставляем только заголовок.
        // Это не меняет заданную геометрию и не рисует содержимое за рамкой.
        boolean hasRoomForAmmo = contentY + 16 <= y + panelHeight - 2;

        if (entries.isEmpty()) {
            if (hasRoomForAmmo && panelWidth >= 48) {
                drawOutlinedItem(
                    graphics,
                    new ItemStack(Items.ARROW),
                    x + 8,
                    contentY,
                    visibility
                );

                drawAdaptiveText(
                    graphics,
                    minecraft,
                    "0",
                    x + 27,
                    contentY + 4,
                    Math.max(8, panelWidth - 34),
                    baseScale,
                    withVisibility(AmmoCornerConfig.zeroColor, visibility)
                );
            }
            return;
        }

        if (!hasRoomForAmmo) {
            return;
        }

        for (int index = 0; index < entries.size(); index++) {
            int column = index % columns;
            int row = index / columns;

            int itemX;
            int itemY = contentY + row * rowHeight;
            if (itemY + 16 > y + panelHeight - 2) {
                continue;
            }

            if (AmmoCornerConfig.compactMode) {
                itemX = x + 8 + column * itemWidth;
            } else {
                itemX = x + 8;
            }

            Map.Entry<Item, Integer> entry = entries.get(index);

            drawOutlinedItem(
                graphics,
                new ItemStack(entry.getKey()),
                itemX,
                itemY,
                visibility
            );

            int ammoColor = AmmoCornerConfig.highlightPrimaryAmmo
                && index == 0
                    ? PURPLE
                    : AmmoCornerConfig.textColor;

            int availableTextWidth = AmmoCornerConfig.compactMode
                ? Math.max(8, Math.min(itemWidth - 22, panelWidth - 34))
                : Math.max(8, panelWidth - 34);

            drawAdaptiveText(
                graphics,
                minecraft,
                Integer.toString(entry.getValue()),
                itemX + 19,
                itemY + 4,
                availableTextWidth,
                baseScale,
                withVisibility(ammoColor, visibility)
            );
        }
    }

    private static Map<Item, Integer> collectAmmo(
        Player player,
        boolean crossbow
    ) {
        Map<Item, Integer> result = new LinkedHashMap<>();
        Inventory inventory = player.getInventory();

        for (ItemStack stack : inventory.getNonEquipmentItems()) {
            addAmmo(result, stack, crossbow);
        }

        addAmmo(result, player.getOffhandItem(), crossbow);

        return result;
    }

    private static void addAmmo(
        Map<Item, Integer> result,
        ItemStack stack,
        boolean crossbow
    ) {
        if (stack.isEmpty()) {
            return;
        }

        Item item = stack.getItem();

        boolean isArrow = item instanceof ArrowItem;
        boolean isFirework = crossbow && item == Items.FIREWORK_ROCKET;

        if (isArrow || isFirework) {
            result.merge(item, stack.getCount(), Integer::sum);
        }
    }

    private static int compactItemWidth(
        Minecraft minecraft,
        List<Map.Entry<Item, Integer>> entries,
        float scale
    ) {
        int width = 42;

        for (Map.Entry<Item, Integer> entry : entries) {
            String count = Integer.toString(entry.getValue());

            int textWidth = minecraft.font.width(count);
            int required = 22 + Math.round(textWidth * scale);

            width = Math.max(width, required);
        }

        return Math.min(110, width);
    }

    private static void drawAnimatedWeaponIcon(
        GuiGraphicsExtractor graphics,
        Player owner,
        ItemStack weapon,
        int x,
        int y
    ) {
        /*
         * Важно: используем перегрузку с LivingEntity owner.
         * Она передаёт ItemModelResolver реального игрока, поэтому ванильные
         * свойства minecraft:using_item, minecraft:use_duration,
         * minecraft:crossbow/pull и minecraft:charge_type вычисляются игрой.
         *
         * В результате Minecraft сам выбирает оригинальные модели:
         * bow_pulling_0/1/2 и crossbow_pulling_0/1/2, а также
         * варианты арбалета со стрелой/фейерверком.
         * Никаких нарисованных поверх предмета стрел и самодельных форм.
         */
        graphics.item(owner, weapon, x, y, 0);
    }

    private static void drawOutlinedItem(
        GuiGraphicsExtractor graphics,
        ItemStack stack,
        int x,
        int y,
        float visibility
    ) {
        int thickness = clamp(
            AmmoCornerConfig.outlineThickness,
            1,
            3
        );

        float alpha = visibility
            * clamp(AmmoCornerConfig.outlineAlpha, 0, 100) / 100.0F;

        int color = withVisibility(
            AmmoCornerConfig.outlineColor,
            alpha
        );

        graphics.fill(
            x - thickness,
            y - thickness,
            x + 16 + thickness,
            y,
            color
        );

        graphics.fill(
            x - thickness,
            y + 16,
            x + 16 + thickness,
            y + 16 + thickness,
            color
        );

        graphics.fill(
            x - thickness,
            y,
            x,
            y + 16,
            color
        );

        graphics.fill(
            x + 16,
            y,
            x + 16 + thickness,
            y + 16,
            color
        );

        graphics.item(stack, x, y);
    }

    private static void drawPanelBorder(
        GuiGraphicsExtractor graphics,
        int x,
        int y,
        int width,
        int height,
        int color
    ) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y, x + 1, y + height, color);
        graphics.fill(x + width - 1, y, x + width, y + height, color);
    }

    private static void drawAdaptiveText(
        GuiGraphicsExtractor graphics,
        Minecraft minecraft,
        String value,
        int x,
        int y,
        int availableWidth,
        float baseScale,
        int color
    ) {
        int textWidth = minecraft.font.width(value);

        float fittingScale = textWidth <= 0
            ? baseScale
            : Math.min(
                baseScale,
                availableWidth / (float) textWidth
            );

        fittingScale = Math.max(0.45F, fittingScale);

        drawScaledText(
            graphics,
            minecraft,
            value,
            x,
            y,
            color,
            fittingScale
        );
    }

    private static void drawScaledText(
        GuiGraphicsExtractor graphics,
        Minecraft minecraft,
        String value,
        int x,
        int y,
        int color,
        float scale
    ) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        graphics.text(minecraft.font, value, 0, 0, color);
        graphics.pose().popMatrix();
    }

    private static int withVisibility(int argb, float visibility) {
        int oldAlpha = (argb >>> 24) & 0xFF;
        int newAlpha = clamp(
            Math.round(oldAlpha * visibility),
            0,
            255
        );

        return (argb & 0x00FFFFFF) | (newAlpha << 24);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}