#!/bin/bash
# Sourced by both release scripts from the repository root.
BUILD_GRADLE_FILENAME="app/build.gradle.kts"
VERSION_NAME=$(awk -F'"' '/^[[:space:]]*versionName[[:space:]]*=[[:space:]]*"[^"]+"/ { print $2; exit }' "$BUILD_GRADLE_FILENAME")
if [ -z "$VERSION_NAME" ]; then
  echo "Error: Could not find versionName in $BUILD_GRADLE_FILENAME" >&2
  exit 1
fi
