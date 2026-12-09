#!/usr/bin/env bash
set -euo pipefail

OUT_DIR="build/classes"
mkdir -p "$OUT_DIR"

echo "Compiling MediBridge Java OOP sources..."
find src/main/java src/test/java -name "*.java" > "$OUT_DIR/sources.txt"
javac -encoding UTF-8 -d "$OUT_DIR" @"$OUT_DIR/sources.txt"

MODE="${1:-server}"
case "$MODE" in
  test)
    echo "Running MediBridge Java OOP Test Suite..."
    java -cp "$OUT_DIR" com.medibridge.MediBridgeTestRunner
    ;;
  cli)
    echo "Starting MediBridge Java OOP Console App..."
    java -cp "$OUT_DIR" com.medibridge.MediBridgeApp --cli
    ;;
  both)
    echo "Starting MediBridge Java OOP Server + Console App..."
    java -cp "$OUT_DIR" com.medibridge.MediBridgeApp --both
    ;;
  server|*)
    echo "Starting MediBridge Java OOP HTTP Server..."
    java -cp "$OUT_DIR" com.medibridge.MediBridgeApp --server
    ;;
esac
