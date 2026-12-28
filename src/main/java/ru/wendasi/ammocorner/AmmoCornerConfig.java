package ru.wendasi.ammocorner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AmmoCornerConfig {
    private static final Gson GSON =
        new GsonBuilder().setPrettyPrinting().create();

    private static final Logger LOGGER =
        LoggerFactory.getLogger("AmmoCorner/Config");

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath()
            .resolve("config")
            .resolve("ammo_corner.json");
    }

    // Положение и размер — прежние параметры сохраняются.
    public static int offsetX = 8;
    public static int offsetY = 16;
    public static int textScale = 100;

// Размеры визуального редактора HUD.
public static int hudWidth = 120;
public static int hudHeight = 62;
public static int hudScale = 100;

    // Цвета панели в формате ARGB.
    public static int backgroundColor = 0xB8000000;
    public static int panelBorderColor = 0xFF777777;
    public static int textColor = 0xFFFFFFFF;
    public static int zeroColor = 0xFFFF4545;

    // Оформление значков оружия и боеприпасов.
    public static int outlineColor = 0xFFD8B4FE;
    public static int outlineAlpha = 100;
    public static int outlineThickness = 1;

    // Поведение HUD.
    public static boolean compactMode = false;
    public static boolean showCrossbowFireworks = true;
    public static boolean highlightPrimaryAmmo = true;

    private AmmoCornerConfig() {
    }

    public static void load() {
        Path file = file();
        if (!Files.exists(file)) {
            save();
            return;
        }

        try {
            String json = Files.readString(file);
            Data data = GSON.fromJson(json, Data.class);

            if (data == null) {
                return;
            }

            // Старые параметры.
            offsetX = clamp(data.offsetX, -2000, 2000);
            offsetY = clamp(data.offsetY, -2000, 2000);
            textScale = clamp(data.textScale, 50, 200);
	    hudWidth = clamp(data.hudWidth, 60, 500);
      	    hudHeight = clamp(data.hudHeight, 30, 300);
	    hudScale = clamp(data.hudScale, 50, 200);

            // Новые параметры. Если их нет в старом JSON,
            // используются значения по умолчанию из Data.
            backgroundColor = data.backgroundColor;
            panelBorderColor = data.panelBorderColor;
            textColor = data.textColor;
            zeroColor = data.zeroColor;

            outlineColor = data.outlineColor;
            outlineAlpha = clamp(data.outlineAlpha, 0, 100);
            outlineThickness = clamp(data.outlineThickness, 1, 3);

            compactMode = data.compactMode;
            showCrossbowFireworks = data.showCrossbowFireworks;
            highlightPrimaryAmmo = data.highlightPrimaryAmmo;

        } catch (Exception exception) {
            // Повреждённый конфиг не должен приводить к вылету игры.
            // Сохраняем оригинал для диагностики и создаём чистый конфиг.
            try {
                Path backup = file.resolveSibling("ammo_corner.json.broken");
                Files.move(file, backup,
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException backupException) {
                LOGGER.warn("Не удалось сохранить повреждённый конфиг Ammo Corner", backupException);
            }
            LOGGER.warn("Конфиг Ammo Corner повреждён. Используются настройки по умолчанию.", exception);
            save();
        }
    }

    public static void save() {
        try {
            Path file = file();
            Files.createDirectories(file.getParent());

            Data data = new Data();

            data.offsetX = offsetX;
            data.offsetY = offsetY;
            data.textScale = textScale;
	    data.hudWidth = hudWidth;
	    data.hudHeight = hudHeight;
	    data.hudScale = hudScale;

            data.backgroundColor = backgroundColor;
            data.panelBorderColor = panelBorderColor;
            data.textColor = textColor;
            data.zeroColor = zeroColor;

            data.outlineColor = outlineColor;
            data.outlineAlpha = outlineAlpha;
            data.outlineThickness = outlineThickness;

            data.compactMode = compactMode;
            data.showCrossbowFireworks = showCrossbowFireworks;
            data.highlightPrimaryAmmo = highlightPrimaryAmmo;

            Path temporary = file.resolveSibling("ammo_corner.json.tmp");
            Files.writeString(temporary, GSON.toJson(data));
            try {
                Files.move(temporary, file,
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException exception) {
                Files.move(temporary, file,
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }

        } catch (IOException exception) {
            // Ошибка сохранения настроек не должна закрывать Minecraft.
            LOGGER.warn("Не удалось сохранить настройки Ammo Corner", exception);
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static final class Data {
        int offsetX = 8;
        int offsetY = 16;
        int textScale = 100;
	int hudWidth = 120;
	int hudHeight = 62;
	int hudScale = 100;

        int backgroundColor = 0xB8000000;
        int panelBorderColor = 0xFF777777;
        int textColor = 0xFFFFFFFF;
        int zeroColor = 0xFFFF4545;

        int outlineColor = 0xFFD8B4FE;
        int outlineAlpha = 100;
        int outlineThickness = 1;

        boolean compactMode = false;
        boolean showCrossbowFireworks = true;
        boolean highlightPrimaryAmmo = true;
    }
}