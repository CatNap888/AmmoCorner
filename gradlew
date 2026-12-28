#!/usr/bin/env sh
set -eu
GRADLE_VERSION="9.9"
if command -v gradle >/dev/null 2>&1; then
  INSTALLED="$(gradle --version 2>/dev/null | sed -n 's/^Gradle \([0-9][^ ]*\).*$/\1/p' | head -n 1)"
  if [ "$INSTALLED" = "$GRADLE_VERSION" ]; then exec gradle "$@"; fi
fi
BASE="${GRADLE_USER_HOME:-$HOME/.gradle}/wrapper/dists/ammo-corner/gradle-$GRADLE_VERSION"
GRADLE_HOME="$BASE/gradle-$GRADLE_VERSION"
if [ ! -x "$GRADLE_HOME/bin/gradle" ]; then
  mkdir -p "$BASE"
  ZIP="$BASE/gradle-$GRADLE_VERSION-bin.zip"
  if command -v curl >/dev/null 2>&1; then
    curl -fL "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip" -o "$ZIP"
  elif command -v wget >/dev/null 2>&1; then
    wget -O "$ZIP" "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip"
  else
    echo "Нужен curl или wget для загрузки Gradle $GRADLE_VERSION." >&2; exit 1
  fi
  if command -v unzip >/dev/null 2>&1; then unzip -q -o "$ZIP" -d "$BASE"
  else echo "Нужна утилита unzip для распаковки Gradle." >&2; exit 1; fi
fi
exec "$GRADLE_HOME/bin/gradle" "$@"
