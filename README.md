# Ammo Corner 0.2.4-dev

Клиентский HUD-мод для Minecraft Java Edition **26.4** на Fabric.

## Целевая среда
- Minecraft: `26.4` (целевая версия игры)
- Java: 25
- Fabric Loader: 0.20.1
- Fabric API: `0.170.1+26.4.1` (совместим с Minecraft 26.4 и 26.4.1)
- Fabric Loom: `1.20.2` (stable)
- Gradle: `9.9`
- Mod Menu: 22.0.0-rc.3 (необязательная интеграция)
- Cloth Config: 26.4.173+fabric (необязательная интеграция)

## Сборка
Требуются JDK 25 и Gradle 9.9. После установки Gradle в каталоге проекта:

```powershell
java -version
.\gradlew.bat build
```

На Linux/macOS:

```bash
java -version
chmod +x ./gradlew
./gradlew build
```

Лаунчер проверяет установленный Gradle 9.9 и при его отсутствии скачивает дистрибутив Gradle 9.9 в пользовательский кэш. Для скачивания требуется интернет.

Готовый JAR после успешной сборки будет в `build/libs/`. Для Minecraft 26.4 используется обычная задача `jar` без `remapJar`, так как игра и моды этой ветки не обфусцированы.

## Функции исходной версии
- HUD для лука и арбалета, плавное появление/исчезновение.
- Подсчёт стрел в инвентаре и второй руке.
- Подсчёт фейерверков для арбалета.
- Настройки положения, размера текста, компактного режима, цветов и обводки.
- Сохранение параметров в `config/ammo_corner.json`.
- Иконка мода `assets/ammo_corner/icon.png`.
- Собственные пиксельные PNG-иконки лука и механического арбалета используются в заголовке HUD.
- Анимация исчезновения сохраняет подпись и иконку последнего выбранного оружия.
- Появление панели начинается за правой границей экрана, поэтому slide-in не схлопывается из-за ограничения координат.
- Повреждённый JSON конфигурации сохраняется как `.broken`, после чего создаётся чистый конфиг с настройками по умолчанию.
- Запись конфигурации выполняется через временный файл с атомарным перемещением, когда файловая система это поддерживает.

## Зависимости настроек
Основной HUD требует Fabric Loader и Fabric API. Экран настроек через Mod Menu требует Mod Menu и Cloth Config. Они указаны как необязательные `suggests`, чтобы отсутствие этих двух модов не блокировало запуск самого HUD.

## Автопроверка проекта

Из корня проекта можно выполнить офлайн-проверку структуры и ресурсов:

```bash
python tools/verify_project.py
```

Проверка не заменяет компиляцию Gradle и запуск Minecraft. При отправке проекта в GitHub workflow `.github/workflows/build.yml` автоматически выполнит сборку на JDK 25 и Gradle 9.9.

## Статус проверки
- Архив исходников распакован и структура проверена.
- `fabric.mod.json` валиден как JSON; Gradle должен заменить `${version}` на `0.2.4-dev` при сборке.
- Добавлена иконка мода 128x128 из предоставленного изображения.
- Добавлены Gradle build-файлы для Minecraft 26.4.
- Компиляция в этой рабочей среде не выполнена: здесь установлен Java 21, а проект требует Java 25; DNS/сетевой доступ к Maven и Gradle отсутствует.
- HUD использует API формы Minecraft 26.4: `HudElementRegistry`, `GuiGraphicsExtractor`, `GuiPipeline.TEXTURED` и `Matrix3x2fStack`.
- Mod Menu и Cloth Config подключаются через `compileOnly` и `runtimeOnly`: их API доступны при компиляции и запуске `runClient`, но они не встраиваются в итоговый JAR. Сам HUD не требует этих библиотек для отображения счётчика.
- Проверка компиляцией на JDK 25 и визуальный тест в Minecraft 26.4 остаются обязательными перед публикацией JAR.

Этот архив содержит исходный проект, а не готовый JAR.


## Изменения 0.2.4-dev
- Обновлена сборочная цепочка до стабильного Fabric Loom 1.20.2 и Gradle 9.9, актуальных для разработки под Minecraft 26.4.
- Сохранена цель Minecraft `26.4`; версия Fabric API `0.170.1+26.4.1` официально совместима с Minecraft 26.4 и 26.4.1.
- Обновлена версия артефакта до `0.2.4-dev`.
- Скрипты `gradlew` и `gradlew.bat` являются bootstrap-скриптами: они загружают Gradle 9.9 при первом запуске, если нужная версия не установлена.


## 0.2.5-dev

- Restored vanilla Minecraft item rendering for the weapon header: bow and crossbow icons are rendered from their actual item stacks.
- Removed the custom weapon texture draw call from the HUD. The PNG files remain in resources as unused optional assets and are not displayed by the current HUD.
- Tightened header alignment for the native 16x16 item icon; preserved the existing compact panel dimensions, ammo rows, counters, animation, and configuration.
- Target remains Minecraft 26.4, Fabric Loader 0.20.1, Java 25.

This source archive is not a prebuilt or game-tested JAR. Build and test it in the target Minecraft instance.
