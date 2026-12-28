package ru.wendasi.ammocorner;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.network.chat.Component;

public final class AmmoCornerModMenu implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> {
            AmmoCornerConfig.load();

            ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.literal("Уголок боеприпасов"));

            ConfigEntryBuilder entries = builder.entryBuilder();

            // Положение и размер.
            ConfigCategory position = builder.getOrCreateCategory(
                Component.literal("Положение и размер")
            );

            position.addEntry(entries.startIntSlider(
                    Component.literal("Смещение по горизонтали"),
                    AmmoCornerConfig.offsetX, -500, 500)
                .setDefaultValue(8)
                .setSaveConsumer(value -> AmmoCornerConfig.offsetX = value)
                .build());

            position.addEntry(entries.startIntSlider(
                    Component.literal("Смещение по вертикали"),
                    AmmoCornerConfig.offsetY, -500, 500)
                .setDefaultValue(16)
                .setSaveConsumer(value -> AmmoCornerConfig.offsetY = value)
                .build());

            position.addEntry(entries.startIntSlider(
                    Component.literal("Размер текста (%)"),
                    AmmoCornerConfig.textScale, 50, 200)
                .setDefaultValue(100)
                .setSaveConsumer(value -> AmmoCornerConfig.textScale = value)
                .build());

            // Отображение боеприпасов.
            ConfigCategory display = builder.getOrCreateCategory(
                Component.literal("Отображение")
            );

            display.addEntry(entries.startBooleanToggle(
                    Component.literal("Компактный режим"),
                    AmmoCornerConfig.compactMode)
                .setDefaultValue(false)
                .setSaveConsumer(value -> AmmoCornerConfig.compactMode = value)
                .build());

            display.addEntry(entries.startBooleanToggle(
                    Component.literal("Показывать фейерверки у арбалета"),
                    AmmoCornerConfig.showCrossbowFireworks)
                .setDefaultValue(true)
                .setSaveConsumer(value ->
                    AmmoCornerConfig.showCrossbowFireworks = value)
                .build());

            display.addEntry(entries.startBooleanToggle(
                    Component.literal("Фиолетовая подсветка основного боеприпаса"),
                    AmmoCornerConfig.highlightPrimaryAmmo)
                .setDefaultValue(true)
                .setSaveConsumer(value ->
                    AmmoCornerConfig.highlightPrimaryAmmo = value)
                .build());

            // Цвета.
            ConfigCategory colors = builder.getOrCreateCategory(
                Component.literal("Цвета")
            );

            colors.addEntry(entries.startIntField(
                    Component.literal("Цвет фона (ARGB, десятичное число)"),
                    AmmoCornerConfig.backgroundColor)
                .setDefaultValue(0xB8000000)
                .setSaveConsumer(value ->
                    AmmoCornerConfig.backgroundColor = value)
                .build());

            colors.addEntry(entries.startIntField(
                    Component.literal("Цвет рамки панели (ARGB, десятичное число)"),
                    AmmoCornerConfig.panelBorderColor)
                .setDefaultValue(0xFF777777)
                .setSaveConsumer(value ->
                    AmmoCornerConfig.panelBorderColor = value)
                .build());

            colors.addEntry(entries.startIntField(
                    Component.literal("Цвет текста (ARGB, десятичное число)"),
                    AmmoCornerConfig.textColor)
                .setDefaultValue(0xFFFFFFFF)
                .setSaveConsumer(value ->
                    AmmoCornerConfig.textColor = value)
                .build());

            colors.addEntry(entries.startIntField(
                    Component.literal("Цвет нулевого счётчика (ARGB, десятичное число)"),
                    AmmoCornerConfig.zeroColor)
                .setDefaultValue(0xFFFF4545)
                .setSaveConsumer(value ->
                    AmmoCornerConfig.zeroColor = value)
                .build());

            // Обводка значков.
            ConfigCategory outline = builder.getOrCreateCategory(
                Component.literal("Обводка значков")
            );

            outline.addEntry(entries.startIntField(
                    Component.literal("Цвет обводки (ARGB, десятичное число)"),
                    AmmoCornerConfig.outlineColor)
                .setDefaultValue(0xFFD8B4FE)
                .setSaveConsumer(value ->
                    AmmoCornerConfig.outlineColor = value)
                .build());

            outline.addEntry(entries.startIntSlider(
                    Component.literal("Прозрачность обводки (%)"),
                    AmmoCornerConfig.outlineAlpha, 0, 100)
                .setDefaultValue(100)
                .setSaveConsumer(value ->
                    AmmoCornerConfig.outlineAlpha = value)
                .build());

            outline.addEntry(entries.startIntSlider(
                    Component.literal("Толщина обводки"),
                    AmmoCornerConfig.outlineThickness, 1, 3)
                .setDefaultValue(1)
                .setSaveConsumer(value ->
                    AmmoCornerConfig.outlineThickness = value)
                .build());

            builder.setSavingRunnable(AmmoCornerConfig::save);

            return builder.build();
        };
    }
}