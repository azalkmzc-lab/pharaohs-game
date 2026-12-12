#!/usr/bin/env bash
# Minimal gradle wrapper bootstrap
set -e
GRADLE_VERSION=8.0
GRADLE_ZIP="gradle-${GRADLE_VERSION}-bin.zip"
GRADLE_DIR="$HOME/.gradle/wrapper/dists"
WRAPPER_JAR="$GRADLE_DIR/gradle-${GRADLE_VERSION}/gradle-wrapper.jar"

if [ ! -f "$WRAPPER_JAR" ]; then
    mkdir -p "$GRADLE_DIR"
    echo "Downloading Gradle $GRADLE_VERSION..."
    curl -fsSL -o /tmp/gradle.zip "https://services.gradle.org/distributions/${GRADLE_ZIP}"
    unzip -q -o /tmp/gradle.zip -d "$GRADLE_DIR"
fi

exec java -jar "$WRAPPER_JAR" "$@"