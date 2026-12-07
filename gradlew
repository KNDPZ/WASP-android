#!/bin/sh
# First-use bootstrap downloads Gradle's official, versioned Wrapper JAR.
set -eu
cd "$(dirname "$0")"
WRAPPER="gradle/wrapper/gradle-wrapper.jar"
URL="https://raw.githubusercontent.com/gradle/gradle/v9.6.0/gradle/wrapper/gradle-wrapper.jar"
if [ ! -s "$WRAPPER" ]; then
  echo "Downloading official Gradle 9.6.0 wrapper..."
  if command -v curl >/dev/null 2>&1; then
    curl --fail --location --proto '=https' --tlsv1.2 --retry 2 --output "$WRAPPER.tmp" "$URL"
  elif command -v wget >/dev/null 2>&1; then
    wget -O "$WRAPPER.tmp" "$URL"
  else
    echo "Install curl or wget before running the wrapper." >&2
    exit 1
  fi
  mv "$WRAPPER.tmp" "$WRAPPER"
fi
exec java -cp "$WRAPPER" org.gradle.wrapper.GradleWrapperMain "$@"
