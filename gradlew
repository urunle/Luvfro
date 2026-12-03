#!/usr/bin/env bash
# Small Gradle bootstrapper. It downloads the pinned Gradle distribution on first run.
set -euo pipefail

GRADLE_VERSION="9.9.1"
GRADLE_USER_HOME="${GRADLE_USER_HOME:-$HOME/.gradle}"
INSTALL_DIR="$GRADLE_USER_HOME/dayflow-distributions/gradle-$GRADLE_VERSION"
GRADLE_BIN="$INSTALL_DIR/bin/gradle"

if [[ ! -x "$GRADLE_BIN" ]]; then
  mkdir -p "$GRADLE_USER_HOME/dayflow-distributions"
  ARCHIVE="$GRADLE_USER_HOME/dayflow-distributions/gradle-$GRADLE_VERSION-bin.zip"
  TEMP_DIR="$GRADLE_USER_HOME/dayflow-distributions/unpack-$GRADLE_VERSION"
  echo "Downloading Gradle $GRADLE_VERSION..."
  curl --fail --location --retry 3 --silent --show-error \
    "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip" \
    --output "$ARCHIVE"
  rm -rf "$TEMP_DIR"
  mkdir -p "$TEMP_DIR"
  unzip -q "$ARCHIVE" -d "$TEMP_DIR"
  rm -rf "$INSTALL_DIR"
  mv "$TEMP_DIR/gradle-$GRADLE_VERSION" "$INSTALL_DIR"
  rm -rf "$TEMP_DIR" "$ARCHIVE"
fi

exec "$GRADLE_BIN" "$@"
